package com.yppowers.power.timewarper;

import com.yppowers.config.PowerConfigs;
import com.yppowers.config.YPConfig;
import com.yppowers.core.AbilitySlot;
import com.yppowers.core.AbilitySpec;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.Power;
import com.yppowers.core.PowerId;
import com.yppowers.mixin.EntityVelocityAccessor;
import com.yppowers.system.AllianceSystem;
import com.yppowers.system.CooldownSystem;
import com.yppowers.system.FreezeSystem;
import com.yppowers.system.TestModeSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Time Warper: TIME / REALITY form switching (R), Time Stop (TIME G), 25s Global Rewind (H),
 * Black Hole (V), Time Clone (REALITY G), and Elite Clone (B).
 */
public final class TimeWarperPower extends Power {
    private static final String CD_TIME_STOP = "time_warper_stop";
    private static final String CD_REWIND = "time_warper_rewind";
    private static final String CD_FORM_SWITCH = "time_warper_form_switch";
    private static final String NBT_FORM = "Form";

    private final RewindHistory rewindHistory = new RewindHistory();
    private final BlackHoleHandler blackHoleHandler = new BlackHoleHandler();
    private final TimeCloneHandler cloneHandler = new TimeCloneHandler();
    private final Map<UUID, Integer> activeTimeStops = new HashMap<>();

    @Override
    public PowerId id() {
        return PowerId.TIME_WARPER;
    }

    @Override
    public boolean hasActiveAwakening() {
        return true;
    }

    @Override
    public void onAwakeningActivate(ServerPlayerEntity player) {
        TimeDomainManager.toggleDomain(player);
    }

    @Override
    public List<AbilitySpec> hudAbilities(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        boolean awakened = server != null && com.yppowers.progression.AwakeningSystem.isAwakened(server, player.getUuid(), PowerId.TIME_WARPER);
        List<AbilitySpec> list = new java.util.ArrayList<>(6);
        if (isRealityForm(player)) {
            list.add(AbilitySpec.utility(AbilitySlot.PRIMARY, "Time Clone"));
            list.add(AbilitySpec.utility(AbilitySlot.SECONDARY, "Elite Clone"));
        } else {
            list.add(AbilitySpec.active(AbilitySlot.PRIMARY, "Time Stop", CD_TIME_STOP));
            list.add(AbilitySpec.active(AbilitySlot.SECONDARY, "Rewind", CD_REWIND));
        }
        list.add(AbilitySpec.active(AbilitySlot.PRIMARY_ALT, "Form Switch", CD_FORM_SWITCH));
        if (awakened) {
            boolean hasChunk = PortableChunkSystem.get(server).hasReplica(player.getUuid());
            list.add(AbilitySpec.active(AbilitySlot.SECONDARY_ALT,
                    hasChunk ? "Swap Chunk" : "Capture Chunk",
                    hasChunk ? PortableChunkSystem.CD_CHUNK_SWAP : PortableChunkSystem.CD_CHUNK_CAPTURE));
        }
        list.add(AbilitySpec.active(AbilitySlot.ULTIMATE, "Black Hole", BlackHoleHandler.CD_BLACK_HOLE));
        return list;
    }

    @Override
    public String hudStatusChip(ServerPlayerEntity player) {
        String form = isRealityForm(player) ? "REALITY" : "TIME";
        int shards = cloneHandler.getShardCount(player);
        return (TimeDomainManager.isInTimeDomain(player) ? "[DOMAIN] " : "") + form + " • " + shards + " Shards";
    }

    @Override
    public boolean supportsSlot(ServerPlayerEntity player, AbilitySlot slot) {
        if (slot == AbilitySlot.SECONDARY_ALT) {
            MinecraftServer server = player.getEntityWorld().getServer();
            return server != null && com.yppowers.progression.AwakeningSystem.isAwakened(server, player.getUuid(), PowerId.TIME_WARPER);
        }
        return slot == AbilitySlot.PRIMARY || slot == AbilitySlot.PRIMARY_ALT
                || slot == AbilitySlot.SECONDARY
                || slot == AbilitySlot.ULTIMATE;
    }

    @Override
    public double energyCost(ServerPlayerEntity player, AbilitySlot slot) {
        PowerConfigs.TimeWarper cfg = YPConfig.get().powers.timeWarper;
        return switch (slot) {
            case PRIMARY -> isRealityForm(player) ? cfg.cloneEnergyCost : super.energyCost(player, slot);
            case SECONDARY -> isRealityForm(player) ? cfg.eliteCloneEnergyCost : super.energyCost(player, slot);
            case ULTIMATE -> cfg.blackHoleEnergyCost;
            case PRIMARY_ALT -> 0.0;
            case SECONDARY_ALT -> YPConfig.get().energy.defaultQuaternaryCost;
            default -> super.energyCost(player, slot);
        };
    }

    @Override
    public boolean canActivate(ServerPlayerEntity player, AbilitySlot slot) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        CooldownSystem cds = CooldownSystem.get(server);
        return switch (slot) {
            case PRIMARY -> isRealityForm(player)
                    ? cloneHandler.canSummon(player, false)
                    : cds.checkReady(player, CD_TIME_STOP, "Time Stop");
            case SECONDARY -> {
                if (isRealityForm(player)) yield cloneHandler.canSummon(player, true);
                var dim = player.getEntityWorld().getRegistryKey();
                if (dim.equals(com.yppowers.power.teleportgambit.DomainManager.DOMAIN_KEY)
                        || dim.equals(TimeDomainManager.TIME_DOMAIN_KEY)) {
                    player.sendMessage(Text.literal("Time Warp Rewind cannot be used inside a pocket dimension.")
                            .formatted(Formatting.RED), true);
                    yield false;
                }
                yield cds.checkReady(player, CD_REWIND, "Time Warp Rewind");
            }
            case ULTIMATE -> {
                if (blackHoleHandler.isChargingOrActive(player.getUuid())) {
                    player.sendMessage(Text.literal("A Black Hole is already active.").formatted(Formatting.YELLOW), true);
                    yield false;
                }
                if (!TestModeSystem.isEnabled(player.getUuid())
                        && !cds.checkReady(player, BlackHoleHandler.CD_BLACK_HOLE, "Black Hole")) {
                    yield false;
                }
                yield true;
            }
            case PRIMARY_ALT -> cds.checkReady(player, CD_FORM_SWITCH, "Form Switch");
            case SECONDARY_ALT -> {
                if (!com.yppowers.progression.AwakeningSystem.isAwakened(server, player.getUuid(), PowerId.TIME_WARPER)) {
                    player.sendMessage(Text.literal("Portable Chunks require Time Warper Awakening!").formatted(Formatting.YELLOW), true);
                    yield false;
                }
                boolean hasChunk = PortableChunkSystem.get(server).hasReplica(player.getUuid());
                if (!cds.checkReady(player,
                        hasChunk ? PortableChunkSystem.CD_CHUNK_SWAP : PortableChunkSystem.CD_CHUNK_CAPTURE,
                        hasChunk ? "Portable Chunk Swap" : "Chunk Capture")) {
                    yield false;
                }
                yield PortableChunkSystem.canCaptureOrSwap(player);
            }
            default -> false;
        };
    }

    @Override
    public void activate(ServerPlayerEntity player, AbilitySlot slot) {
        MinecraftServer server = player.getEntityWorld().getServer();
        switch (slot) {
            case PRIMARY -> {
                if (isRealityForm(player)) cloneHandler.summonClone(player, false);
                else startTimeStop(player);
            }
            case SECONDARY -> {
                if (isRealityForm(player)) cloneHandler.summonClone(player, true);
                else triggerGlobalRewind(player);
            }
            case ULTIMATE -> blackHoleHandler.start(player);
            case PRIMARY_ALT -> switchForm(player);
            case SECONDARY_ALT -> {
                if (server != null && PortableChunkSystem.get(server).hasReplica(player.getUuid())) {
                    PortableChunkSystem.swapPortableChunk(player);
                } else {
                    PortableChunkSystem.captureChunkReplica(player);
                }
            }
            default -> {}
        }
    }

    private void switchForm(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return;
        boolean nextReality = !isRealityForm(player);
        PlayerDataStore store = PlayerDataStore.get(server);
        store.getPowerNbt(player.getUuid(), PowerId.TIME_WARPER).putString(NBT_FORM, nextReality ? "REALITY" : "TIME");
        store.markDirty();
        CooldownSystem.get(server).setPersistent(player.getUuid(), CD_FORM_SWITCH, YPConfig.get().powers.timeWarper.formSwitchCooldownTicks);
        player.sendMessage(Text.literal("Time Warper Form: " + (nextReality ? "REALITY" : "TIME"))
                .formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), true);
    }

    private void startTimeStop(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        PowerConfigs.TimeWarper cfg = YPConfig.get().powers.timeWarper;
        int dur = cfg.timeStopDurationTicks;
        activeTimeStops.put(player.getUuid(), dur);
        freezeEligibleAround(world.getServer(), player, dur);
        CooldownSystem.get(world.getServer()).set(player.getUuid(), CD_TIME_STOP, cfg.timeStopCooldownTicks);
        VfxSystem.shockwave(world, "rune", ParticleTypes.PORTAL, ParticleTypes.END_ROD, player.getEntityPos().add(0, 1.0, 0), 16.0, 44);
        VfxSystem.dome(world, "rune", player.getEntityPos(), 16.0);
        VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 1.8f, 0.5f);
        player.sendMessage(Text.literal("TIME STOP!").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), true);
    }

    private static void freezeEligibleAround(MinecraftServer server, ServerPlayerEntity caster, int ticks) {
        AllianceSystem alliances = AllianceSystem.get(server);
        for (ServerWorld world : server.getWorlds()) {
            for (Entity entity : world.iterateEntities()) {
                if (entity == caster) continue;
                if (entity.getCommandTags().contains(com.yppowers.power.shadowarcher.ShadowArcherPower.DISGUISE_TAG)) continue;
                if (entity instanceof ServerPlayerEntity sp) {
                    if (sp.isSpectator() || sp.isCreative() || alliances.isAlly(caster, sp)) continue;
                }
                if (com.yppowers.system.CombatUtil.isFriendlyMinion(caster, entity)) continue;
                FreezeSystem.freeze(entity, FreezeSystem.Source.TIME_STOP, ticks);
            }
        }
    }

    private void cancelTimeStop(MinecraftServer server, UUID casterId) {
        if (activeTimeStops.remove(casterId) == null || server == null) return;
        FreezeSystem.clearSource(FreezeSystem.Source.TIME_STOP, server);
        for (Map.Entry<UUID, Integer> entry : activeTimeStops.entrySet()) {
            ServerPlayerEntity caster = server.getPlayerManager().getPlayer(entry.getKey());
            if (caster != null && caster.isAlive()) {
                freezeEligibleAround(server, caster, entry.getValue());
            }
        }
    }

    private void triggerGlobalRewind(ServerPlayerEntity caster) {
        MinecraftServer server = caster.getEntityWorld().getServer();
        if (server == null) return;
        var casterDim = caster.getEntityWorld().getRegistryKey();
        if (casterDim.equals(com.yppowers.power.teleportgambit.DomainManager.DOMAIN_KEY)
                || casterDim.equals(TimeDomainManager.TIME_DOMAIN_KEY)) {
            return;
        }
        AllianceSystem alliances = AllianceSystem.get(server);
        int rewound = 0;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) continue;
            var curDim = p.getEntityWorld().getRegistryKey();
            if (curDim.equals(com.yppowers.power.teleportgambit.DomainManager.DOMAIN_KEY)
                    || curDim.equals(TimeDomainManager.TIME_DOMAIN_KEY)) {
                continue;
            }
            RewindHistory.Snapshot snap = rewindHistory.getRewindTarget(p.getUuid());
            if (snap == null) continue;
            if (snap.dimension().equals(com.yppowers.power.teleportgambit.DomainManager.DOMAIN_KEY)
                    || snap.dimension().equals(TimeDomainManager.TIME_DOMAIN_KEY)) {
                continue;
            }
            ServerWorld dest = server.getWorld(snap.dimension());
            if (dest == null) continue;
            Vec3d arrival = nudgeOutOfSolidBlocks(dest, p, snap.x(), snap.y(), snap.z());
            p.stopRiding();
            p.fallDistance = 0.0f;
            p.setVelocity(Vec3d.ZERO);
            ((EntityVelocityAccessor) p).invokeYppowersScheduleVelocityUpdate();
            p.teleport(dest, arrival.x, arrival.y, arrival.z, Set.of(), snap.yaw(), snap.pitch(), true);
            FreezeSystem.updateAnchor(p);
            p.setHealth(Math.max(1.0f, Math.min(p.getMaxHealth(), snap.health())));
            if (p != caster && !alliances.isAlly(caster, p)) {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 120, 1));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 120, 0));
            }
            VfxSystem.burst(dest, ParticleTypes.REVERSE_PORTAL, p.getEntityPos().add(0, 1.0, 0), 24, 0.6, 0.1);
            rewound++;
        }
        CooldownSystem.get(server).set(caster.getUuid(), CD_REWIND, YPConfig.get().powers.timeWarper.rewindCooldownTicks);
        if (caster.getEntityWorld() instanceof ServerWorld world) {
            VfxSystem.playSound(world, caster.getEntityPos(), SoundEvents.BLOCK_END_PORTAL_SPAWN, SoundCategory.PLAYERS, 1.5f, 1.4f);
        }
        caster.sendMessage(Text.literal("TIME WARP! Rewound " + rewound + " player(s) 25 seconds.").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), true);
    }

    private static Vec3d nudgeOutOfSolidBlocks(ServerWorld world, ServerPlayerEntity player, double x, double y, double z) {
        double half = player.getWidth() / 2.0;
        double height = player.getHeight();
        for (int i = 0; i <= 16; i++) {
            double ny = y + i;
            if (ny > world.getTopYInclusive() + 1) break;
            Box box = new Box(x - half, ny, z - half, x + half, ny + height, z + half);
            if (world.getWorldBorder().contains(box) && world.isBlockSpaceEmpty(player, box)) {
                return new Vec3d(x, ny, z);
            }
        }
        return new Vec3d(x, y, z);
    }

    @Override
    public float modifyOutgoingDamage(ServerPlayerEntity attacker, Entity target, DamageSource source, float amount) {
        return activeTimeStops.containsKey(attacker.getUuid()) ? amount * 0.50f : amount;
    }

    @Override
    public void onServerTick(MinecraftServer server) {
        long tick = server.getTicks();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (!p.isAlive() || p.isSpectator()) continue;
            var dim = p.getEntityWorld().getRegistryKey();
            if (dim.equals(com.yppowers.power.teleportgambit.DomainManager.DOMAIN_KEY)
                    || dim.equals(TimeDomainManager.TIME_DOMAIN_KEY)) {
                continue;
            }
            rewindHistory.record(p.getUuid(), new RewindHistory.Snapshot(
                    dim, p.getX(), p.getY(), p.getZ(), p.getYaw(), p.getPitch(), p.getHealth()), tick);
        }
        if (tick % 20 == 0) rewindHistory.sweepStale(tick, 1200L);

        boolean hadActiveTimeStops = !activeTimeStops.isEmpty();
        if (com.yppowers.system.GraceSystem.isActive(server)) {
            if (!activeTimeStops.isEmpty()) {
                activeTimeStops.clear();
                FreezeSystem.clearSource(FreezeSystem.Source.TIME_STOP, server);
            }
        } else {
            boolean casterEnded = false;
            Iterator<Map.Entry<UUID, Integer>> it = activeTimeStops.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Integer> entry = it.next();
                int next = entry.getValue() - 1;
                if (next <= 0) {
                    it.remove();
                    casterEnded = true;
                } else {
                    entry.setValue(next);
                    if (next % 5 == 0) {
                        ServerPlayerEntity caster = server.getPlayerManager().getPlayer(entry.getKey());
                        if (caster != null && caster.isAlive()) {
                            freezeEligibleAround(server, caster, next);
                        } else {
                            it.remove();
                            casterEnded = true;
                        }
                    }
                }
            }
            if (activeTimeStops.isEmpty()) {
                if (hadActiveTimeStops) {
                    FreezeSystem.clearSource(FreezeSystem.Source.TIME_STOP, server);
                }
            } else if (casterEnded) {
                // Recompute coverage from remaining casters only; clear and refreeze with their remaining durations.
                FreezeSystem.clearSource(FreezeSystem.Source.TIME_STOP, server);
                for (Map.Entry<UUID, Integer> entry : activeTimeStops.entrySet()) {
                    ServerPlayerEntity caster = server.getPlayerManager().getPlayer(entry.getKey());
                    if (caster != null && caster.isAlive()) {
                        freezeEligibleAround(server, caster, entry.getValue());
                    }
                }
            }
        }

        blackHoleHandler.serverTick(server);
        cloneHandler.serverTick(server);
    }

    @Override
    public void onPlayerTick(ServerPlayerEntity player) {
        cloneHandler.collectNearbyShards(player);
    }

    @Override
    public void onAnyMobKilled(ServerWorld world, MobEntity victim, DamageSource source) {
        cloneHandler.dropShardsOnMobKill(world, victim);
    }

    @Override
    public void onJoin(ServerPlayerEntity player) {
        cloneHandler.restoreClones(player);
    }

    @Override
    public void onAnyPlayerJoin(ServerPlayerEntity player) {
        if (!TimeDomainManager.isInTimeDomain(player)) return;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return;
        if (!PlayerDataStore.get(server).hasPower(player, PowerId.TIME_WARPER)) {
            TimeDomainManager.exitDomain(player, server);
        }
    }

    @Override
    public void onGrimoireResume(ServerPlayerEntity player) {
        cloneHandler.restoreClones(player);
    }

    @Override
    public void onAnyPlayerDeath(ServerPlayerEntity player) {
        rewindHistory.clear(player.getUuid());
    }

    @Override
    public void onDeath(ServerPlayerEntity player) {
        cancelTimeStop(player.getEntityWorld().getServer(), player.getUuid());
        blackHoleHandler.cancelForOwner(player.getUuid());
    }

    @Override
    public void onDisconnect(ServerPlayerEntity player) {
        cancelTimeStop(player.getEntityWorld().getServer(), player.getUuid());
        blackHoleHandler.cancelForOwner(player.getUuid());
        cloneHandler.suspendClones(player);
    }

    @Override
    public void onRemove(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        cancelTimeStop(server, player.getUuid());
        blackHoleHandler.cancelForOwner(player.getUuid());
        cloneHandler.discardAllClones(player);
        if (TimeDomainManager.isInTimeDomain(player) && server != null) {
            TimeDomainManager.exitDomain(player, server);
        }
    }

    @Override
    public void onServerStopping(MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            cloneHandler.suspendClones(p);
        }
        cloneHandler.discardRemainingClones(server);
    }

    @Override
    public void onServerStopped(MinecraftServer server) {
        activeTimeStops.clear();
        rewindHistory.clear();
        blackHoleHandler.clearAll();
        cloneHandler.clearTrackedShards();
    }

    private boolean isRealityForm(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        return "REALITY".equalsIgnoreCase(PlayerDataStore.get(server).getPowerNbt(player.getUuid(), PowerId.TIME_WARPER)
                .getString(NBT_FORM, "TIME"));
    }
}
