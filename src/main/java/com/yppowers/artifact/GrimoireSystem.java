package com.yppowers.artifact;

import com.yppowers.config.ArtifactConfig;
import com.yppowers.config.YPConfig;
import com.yppowers.system.CombatUtil;
import com.yppowers.system.EnergySystem;
import com.yppowers.system.FlightSystem;
import com.yppowers.system.GraceSystem;
import com.yppowers.system.TempBlockSystem;
import com.yppowers.system.TestModeSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Clean Grimoire of Light gameplay subsystem:
 * - Skillset toggle (J): locks normal power moves and enables Grimoire Flight + Light Beam.
 * - Flight coordinated safely through {@link FlightSystem.Source#GRIMOIRE_OF_LIGHT}.
 * - Light Beam (Primary G while Grimoire skillset active) with Grace/Bleeding/protection checks.
 */
public final class GrimoireSystem {
    private static final Set<UUID> BEAM_ACTIVE = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Integer> BEAM_CLOCK = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> FLIGHT_UPKEEP_CLOCK = new ConcurrentHashMap<>();

    private GrimoireSystem() {}

    public static boolean hasGrimoire(ServerPlayerEntity player) {
        if (player == null) return false;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (ArtifactSpawnSystem.isGrimoire(stack) && ArtifactSpawnSystem.isCurrentGeneration(server, stack)) return true;
        }
        if (player.currentScreenHandler != null) {
            ItemStack cursor = player.currentScreenHandler.getCursorStack();
            return ArtifactSpawnSystem.isGrimoire(cursor) && ArtifactSpawnSystem.isCurrentGeneration(server, cursor);
        }
        return false;
    }

    /** Whether Grimoire Mode should pause natural Energy regeneration (active flight or beam). */
    public static boolean pausesEnergyRegen(ServerPlayerEntity player) {
        if (player == null || !isSkillsetActive(player)) return false;
        return player.getAbilities().flying || isBeamActive(player.getUuid());
    }

    private static double beamPulseEnergyCost(ArtifactConfig cfg) {
        int pulseTicks = Math.max(2, cfg.grimoireBeamPulseTicks);
        return Math.max(0.0, cfg.grimoireBeamEnergyPerSecond) * pulseTicks / 20.0;
    }

    public static boolean isSkillsetActive(ServerPlayerEntity player) {
        if (player == null || player.getEntityWorld().getServer() == null) return false;
        if (!hasGrimoire(player)) return false;
        return ArtifactStore.get(player.getEntityWorld().getServer()).isGrimoireSkillsetEnabled(player.getUuid());
    }

    public static boolean toggleSkillset(ServerPlayerEntity player) {
        if (player == null || player.getEntityWorld().getServer() == null) return false;
        if (!hasGrimoire(player)) {
            player.sendMessage(Text.literal("You must carry the Grimoire of Light to toggle its skillset.").formatted(Formatting.YELLOW), true);
            return false;
        }
        ArtifactStore store = ArtifactStore.get(player.getEntityWorld().getServer());
        boolean next = !store.isGrimoireSkillsetEnabled(player.getUuid());
        store.setGrimoireSkillsetEnabled(player.getUuid(), next);
        var server = player.getEntityWorld().getServer();
        var power = com.yppowers.core.PlayerDataStore.get(server).getPower(player);
        if (next) {
            // Cleanly suspend active power forms/modifiers/flight without stripping soulbound items
            if (power != null) power.onGrimoireSuspend(player);
            FlightSystem.revokeAll(player);
        } else {
            stopBeam(player);
            FlightSystem.revoke(player, FlightSystem.Source.GRIMOIRE_OF_LIGHT);
            if (power != null) power.onGrimoireResume(player);
        }
        player.sendMessage(Text.literal("Grimoire of Light Mode: " + (next ? "ACTIVE (G = Beam, 2xSpace = Flight, Shift+V = Exit)" : "OFF"))
                .formatted(next ? Formatting.YELLOW : Formatting.GRAY), true);
        return true;
    }

    public static void toggleBeam(ServerPlayerEntity player) {
        if (player == null || player.getEntityWorld().getServer() == null) return;
        if (GraceSystem.blockAbility(player)) return;
        if (!isSkillsetActive(player)) return;
        if (BEAM_ACTIVE.remove(player.getUuid())) {
            BEAM_CLOCK.remove(player.getUuid());
            player.sendMessage(Text.literal("Light Beam: OFF").formatted(Formatting.GRAY), true);
            return;
        }
        MinecraftServer server = player.getEntityWorld().getServer();
        if (EnergySystem.get(server).isBleeding(player.getUuid())) {
            player.sendMessage(Text.literal("You are Bleeding. Light Beam is disabled.").formatted(Formatting.RED), true);
            return;
        }
        ArtifactConfig cfg = YPConfig.get().artifacts;
        if (!TestModeSystem.isEnabled(player.getUuid())) {
            double pulseCost = beamPulseEnergyCost(cfg);
            if (pulseCost > 0.0 && EnergySystem.get(server).getEnergy(player.getUuid()) + 1.0e-6 < pulseCost) {
                player.sendMessage(Text.literal("Not enough Energy for Light Beam.").formatted(Formatting.RED), true);
                return;
            }
        }
        BEAM_ACTIVE.add(player.getUuid());
        BEAM_CLOCK.put(player.getUuid(), 0);
        if (player.getEntityWorld() instanceof ServerWorld world) {
            VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 1.0f, 1.4f);
        }
        player.sendMessage(Text.literal("LIGHT BEAM: ON").formatted(Formatting.YELLOW, Formatting.BOLD), true);
    }

    public static void stopBeam(ServerPlayerEntity player) {
        if (player == null) return;
        BEAM_ACTIVE.remove(player.getUuid());
        BEAM_CLOCK.remove(player.getUuid());
    }

    public static boolean isBeamActive(UUID playerId) {
        return playerId != null && BEAM_ACTIVE.contains(playerId);
    }

    public static void serverTick(MinecraftServer server) {
        if (server == null) return;
        ArtifactConfig cfg = YPConfig.get().artifacts;
        ArtifactStore store = ArtifactStore.get(server);
        boolean grace = GraceSystem.isActive(server);
        EnergySystem energy = EnergySystem.get(server);

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            UUID id = player.getUuid();
            boolean hasItem = hasGrimoire(player);
            boolean skillset = hasItem && store.isGrimoireSkillsetEnabled(id);

            if (!hasItem && store.isGrimoireSkillsetEnabled(id)) {
                store.setGrimoireSkillsetEnabled(id, false);
                var power = com.yppowers.core.PlayerDataStore.get(server).getPower(player);
                if (power != null && player.isAlive()) power.onGrimoireResume(player);
            }

            // Ambient light aura for Grimoire carrier
            if (hasItem && server.getTicks() % 8 == 0 && player.getEntityWorld() instanceof ServerWorld world) {
                VfxSystem.burst(world, ParticleTypes.END_ROD, player.getEntityPos().add(0, 1.1, 0), 2, 0.45, 0.02);
            }

            // Coordinated Grimoire Flight (verify energy before granting to prevent 0-energy re-grant loop)
            boolean hasFlightEnergy = player.isCreative() || TestModeSystem.isEnabled(id)
                    || cfg.grimoireFlightEnergyPerSecond <= 0.0
                    || energy.getEnergy(id) + 1.0e-6 >= cfg.grimoireFlightEnergyPerSecond;
            if (skillset && !grace && player.isAlive() && !player.isSpectator() && !energy.isBleeding(id) && hasFlightEnergy) {
                FlightSystem.grant(player, FlightSystem.Source.GRIMOIRE_OF_LIGHT);
                if (player.getAbilities().flying && !player.isCreative() && !TestModeSystem.isEnabled(id)
                        && cfg.grimoireFlightEnergyPerSecond > 0.0) {
                    int clock = FLIGHT_UPKEEP_CLOCK.merge(id, 1, Integer::sum);
                    if (clock >= 20) {
                        FLIGHT_UPKEEP_CLOCK.put(id, 0);
                        if (!energy.trySpendUpkeep(player, cfg.grimoireFlightEnergyPerSecond)) {
                            FlightSystem.revoke(player, FlightSystem.Source.GRIMOIRE_OF_LIGHT);
                            player.sendMessage(Text.literal("Grimoire Flight paused (Energy empty).").formatted(Formatting.YELLOW), true);
                        }
                    }
                }
            } else {
                FLIGHT_UPKEEP_CLOCK.remove(id);
                FlightSystem.revoke(player, FlightSystem.Source.GRIMOIRE_OF_LIGHT);
            }

            // Active Light Beam
            if (BEAM_ACTIVE.contains(id)) {
                if (!skillset || grace || !player.isAlive() || player.isSpectator() || energy.isBleeding(id)) {
                    stopBeam(player);
                    continue;
                }
                int clock = BEAM_CLOCK.merge(id, 1, Integer::sum);
                int pulseTicks = Math.max(2, cfg.grimoireBeamPulseTicks);
                if (clock % pulseTicks == 0) {
                    double pulseCost = beamPulseEnergyCost(cfg);
                    if (!TestModeSystem.isEnabled(id) && pulseCost > 0.0
                            && !energy.trySpendUpkeep(player, pulseCost)) {
                        stopBeam(player);
                        player.sendMessage(Text.literal("Light Beam ended (Energy depleted).").formatted(Formatting.YELLOW), true);
                        continue;
                    }
                    pulseBeam(player, cfg);
                }
            }
        }
    }

    private static void pulseBeam(ServerPlayerEntity player, ArtifactConfig cfg) {
        if (!(player.getEntityWorld() instanceof ServerWorld world)) return;
        Vec3d start = player.getEyePos();
        Vec3d dir = CombatUtil.safeLook(player);
        HitResult hit = player.raycast(cfg.grimoireBeamRange, 0.0f, false);
        Vec3d end = hit.getType() == HitResult.Type.MISS ? start.add(dir.multiply(cfg.grimoireBeamRange)) : hit.getPos();

        VfxSystem.beam(world, "spark", ParticleTypes.END_ROD, start.add(dir.multiply(0.8)), end, 24);
        VfxSystem.burst(world, "spark", ParticleTypes.ELECTRIC_SPARK, end, 6, 0.35, 0.06);

        double len = start.distanceTo(end);
        Box box = player.getBoundingBox().stretch(dir.multiply(len)).expand(1.2);
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, box, e -> CombatUtil.canHarm(player, e))) {
            Vec3d toTarget = target.getBoundingBox().getCenter().subtract(start);
            double proj = toTarget.dotProduct(dir);
            if (proj < 0.0 || proj > len + 0.5) continue;
            Vec3d closest = start.add(dir.multiply(proj));
            if (closest.squaredDistanceTo(target.getBoundingBox().getCenter()) <= 2.25) {
                target.damage(world, world.getDamageSources().indirectMagic(player, player), (float) cfg.grimoireBeamDamagePerPulse);
                target.setOnFireFor(2);
            }
        }

        if (cfg.grimoireBeamBreaksBlocks && hit instanceof net.minecraft.util.hit.BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos bp = bhr.getBlockPos();
            if (com.yppowers.power.timewarper.TimeDomainManager.mayModifyBlock(world, bp)
                    && !TempBlockSystem.isPlayerBreakBlocked(world, bp)
                    && !TempBlockSystem.isProtectedBlock(world, bp, world.getBlockState(bp))) {
                world.setBlockState(bp, Blocks.AIR.getDefaultState(), net.minecraft.block.Block.NOTIFY_ALL);
            }
        }
    }

    public static void onDisconnect(ServerPlayerEntity player) {
        if (player == null) return;
        stopBeam(player);
        FLIGHT_UPKEEP_CLOCK.remove(player.getUuid());
        FlightSystem.revoke(player, FlightSystem.Source.GRIMOIRE_OF_LIGHT);
    }

    public static void clearRuntimeState() {
        BEAM_ACTIVE.clear();
        BEAM_CLOCK.clear();
        FLIGHT_UPKEEP_CLOCK.clear();
    }
}
