package com.yppowers.power.illusionist;

import com.yppowers.artifact.GrimoireSystem;
import com.yppowers.config.PowerConfigs;
import com.yppowers.config.YPConfig;
import com.yppowers.core.AbilitySlot;
import com.yppowers.core.AbilitySpec;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.Power;
import com.yppowers.core.PowerId;
import com.yppowers.mixin.EntityVelocityAccessor;
import com.yppowers.progression.AwakeningSystem;
import com.yppowers.progression.RitualSystem;
import com.yppowers.system.CombatUtil;
import com.yppowers.system.CooldownSystem;
import com.yppowers.system.GraceSystem;
import com.yppowers.system.TempBlockSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Illusionist: 3x3x3 Spatial Erasure (G + right-click block), Psychokinetic Grip (H grab, B/attack throw, R distance),
 * Cloud Flight (V toggle — glide through the air), and passive item/XP pull.
 */
public final class IllusionistPower extends Power {
    private static final String CD_ERASURE = "illusionist_erasure";
    private static final String CD_GRIP = "illusionist_grip";
    private static final String CD_FLIGHT = "illusionist_cloud_flight";

    private static final class CelestialPull {
        final UUID ownerId;
        final ServerWorld world;
        final Vec3d center;
        final Vec3d moonCenter;
        final double moonRadius;
        final double weightlessRadius;
        final double pullRadius;
        final double craterRadius;
        final double damage;
        final List<DisplayEntity.BlockDisplayEntity> moonBlocks = new ArrayList<>();
        final Set<UUID> weightlessEntities = new HashSet<>();
        int ticksRemaining;
        int age;

        CelestialPull(UUID ownerId, ServerWorld world, Vec3d center, Vec3d moonCenter, double moonRadius,
                      double weightlessRadius, double pullRadius, double craterRadius, double damage, int ticksRemaining) {
            this.ownerId = ownerId;
            this.world = world;
            this.center = center;
            this.moonCenter = moonCenter;
            this.moonRadius = moonRadius;
            this.weightlessRadius = weightlessRadius;
            this.pullRadius = pullRadius;
            this.craterRadius = craterRadius;
            this.damage = damage;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private final Set<UUID> erasureArmed = new HashSet<>();
    private final Map<UUID, Entity> heldEntities = new HashMap<>();
    private final Map<UUID, Double> gripDistances = new HashMap<>();
    private final List<CelestialPull> activePulls = new ArrayList<>();
    private final Map<UUID, Boolean> managedNoGravityOriginal = new HashMap<>();
    private final Map<UUID, Integer> noGravityClaims = new HashMap<>();
    private final Set<UUID> cloudFlight = new HashSet<>();

    @Override
    public PowerId id() {
        return PowerId.ILLUSIONIST;
    }

    @Override
    public boolean hasPassiveAwakening() {
        return true;
    }

    @Override
    public void onAwakeningTick(ServerPlayerEntity player) {
        if (!player.isOnGround() && player.fallDistance > 4.0f) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 30, 0, false, false));
        }
    }

    @Override
    public List<AbilitySpec> hudAbilities(ServerPlayerEntity player) {
        return List.of(
                AbilitySpec.active(AbilitySlot.PRIMARY, "Spatial Erase", CD_ERASURE),
                AbilitySpec.utility(AbilitySlot.PRIMARY_ALT, "Grip Dist+"),
                AbilitySpec.active(AbilitySlot.SECONDARY, "Psychic Grip", CD_GRIP),
                AbilitySpec.utility(AbilitySlot.SECONDARY_ALT, "Throw Grip"),
                AbilitySpec.toggle(AbilitySlot.ULTIMATE, "Cloud Flight")
        );
    }

    @Override
    public String hudStatusChip(ServerPlayerEntity player) {
        if (heldEntities.containsKey(player.getUuid())) {
            double dist = gripDistances.getOrDefault(player.getUuid(), YPConfig.get().powers.illusionist.gripDefaultDistance);
            return String.format("Holding (%.0fm)", dist);
        }
        if (cloudFlight.contains(player.getUuid())) {
            return "Cloud Flight ON";
        }
        return erasureArmed.contains(player.getUuid()) ? "Erase Armed" : "";
    }

    @Override
    public boolean supportsSlot(ServerPlayerEntity player, AbilitySlot slot) {
        return slot == AbilitySlot.PRIMARY || slot == AbilitySlot.PRIMARY_ALT
                || slot == AbilitySlot.SECONDARY || slot == AbilitySlot.SECONDARY_ALT
                || slot == AbilitySlot.ULTIMATE;
    }

    @Override
    public boolean isCancelOrDeactivateAction(ServerPlayerEntity player, AbilitySlot slot) {
        if (slot == AbilitySlot.SECONDARY && heldEntities.containsKey(player.getUuid())) {
            return true;
        }
        // Cloud Flight can be toggled off while Bleeding (free deactivate)
        return slot == AbilitySlot.ULTIMATE && cloudFlight.contains(player.getUuid());
    }

    @Override
    public double energyCost(ServerPlayerEntity player, AbilitySlot slot) {
        return switch (slot) {
            case PRIMARY, PRIMARY_ALT, SECONDARY_ALT -> 0.0;
            case SECONDARY -> heldEntities.containsKey(player.getUuid()) ? 0.0 : super.energyCost(player, slot);
            case ULTIMATE -> cloudFlight.contains(player.getUuid())
                    ? 0.0
                    : YPConfig.get().powers.illusionist.cloudFlightEnergyCost;
            default -> super.energyCost(player, slot);
        };
    }

    @Override
    public boolean canActivate(ServerPlayerEntity player, AbilitySlot slot) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        CooldownSystem cds = CooldownSystem.get(server);
        return switch (slot) {
            case PRIMARY -> cds.checkReady(player, CD_ERASURE, "Spatial Erasure");
            case PRIMARY_ALT, SECONDARY_ALT -> true;
            case SECONDARY -> {
                if (heldEntities.containsKey(player.getUuid())) yield true;
                if (!cds.checkReady(player, CD_GRIP, "Psychokinetic Grip")) yield false;
                if (findGripTarget(player) == null) {
                    player.sendMessage(Text.literal("No target in Psychokinetic Grip range.").formatted(Formatting.YELLOW), true);
                    yield false;
                }
                yield true;
            }
            case ULTIMATE -> {
                if (cloudFlight.contains(player.getUuid())) yield true; // toggling off is always allowed
                if (!cds.checkReady(player, CD_FLIGHT, "Cloud Flight")) yield false;
                yield true;
            }
            default -> false;
        };
    }

    @Override
    public void activate(ServerPlayerEntity player, AbilitySlot slot) {
        switch (slot) {
            case PRIMARY -> {
                if (erasureArmed.remove(player.getUuid())) {
                    player.sendMessage(Text.literal("Spatial Erasure cancelled.").formatted(Formatting.GRAY), true);
                } else {
                    erasureArmed.add(player.getUuid());
                    player.sendMessage(Text.literal("Spatial Erasure armed — right-click a block to erase 3x3x3.").formatted(Formatting.LIGHT_PURPLE), true);
                }
            }
            case SECONDARY -> toggleGrip(player);
            case ULTIMATE -> toggleCloudFlight(player);
            case SECONDARY_ALT -> throwGrip(player);
            case PRIMARY_ALT -> adjustGripDistance(player);
            default -> {}
        }
    }

    @Override
    public ActionResult onUseBlock(ServerPlayerEntity player, Hand hand, BlockPos center) {
        if (hand != Hand.MAIN_HAND || !erasureArmed.remove(player.getUuid())) return ActionResult.PASS;
        if (GraceSystem.blockAbility(player)) return ActionResult.SUCCESS;
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return ActionResult.PASS;
        if (com.yppowers.system.EnergySystem.get(world.getServer()).isBleeding(player.getUuid())) {
            player.sendMessage(Text.literal("You are Bleeding. Spatial Erasure cancelled.").formatted(Formatting.RED), true);
            return ActionResult.SUCCESS;
        }

        CooldownSystem cds = CooldownSystem.get(world.getServer());
        if (!cds.checkReady(player, CD_ERASURE, "Spatial Erasure")) return ActionResult.SUCCESS;

        // Validate entire 3x3x3 before erasing
        List<BlockPos> targets = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = center.add(dx, dy, dz);
                    BlockState state = world.getBlockState(p);
                    if (state.isAir()) continue;
                    if (!com.yppowers.power.timewarper.TimeDomainManager.mayModifyBlock(world, p)
                            || TempBlockSystem.isProtectedBlock(world, p, state)) {
                        player.sendMessage(Text.literal("Spatial Erasure cancelled: protected/container block in 3x3x3.").formatted(Formatting.RED), true);
                        return ActionResult.SUCCESS;
                    }
                    targets.add(p.toImmutable());
                }
            }
        }
        if (targets.isEmpty()) {
            player.sendMessage(Text.literal("Spatial Erasure: no erasable blocks.").formatted(Formatting.YELLOW), true);
            return ActionResult.SUCCESS;
        }
        double cost = YPConfig.get().energy.defaultPrimaryCost;
        if (!com.yppowers.system.TestModeSystem.isEnabled(player.getUuid())
                && cost > 0.0
                && !com.yppowers.system.EnergySystem.get(world.getServer()).trySpend(player, cost, "Spatial Erasure")) {
            return ActionResult.SUCCESS;
        }

        PowerConfigs.Illusionist cfg = YPConfig.get().powers.illusionist;
        BlockPos c = center.toImmutable();
        for (int i = 0; i < targets.size(); i++) {
            boolean isCenter = i == 0;
            Runnable onRestore = isCenter ? () -> applyErasureRestoreDamage(world, player.getUuid(), c, cfg) : null;
            TempBlockSystem.setTemporary(world, targets.get(i), Blocks.AIR.getDefaultState(),
                    cfg.spatialErasureDurationTicks, "illusionist_erasure", false, onRestore);
        }

        cds.set(player.getUuid(), CD_ERASURE, cfg.spatialErasureCooldownTicks);
        VfxSystem.burst(world, ParticleTypes.REVERSE_PORTAL, Vec3d.ofCenter(center), 50, 1.5, 0.2);
        VfxSystem.playSound(world, Vec3d.ofCenter(center), SoundEvents.BLOCK_END_PORTAL_SPAWN, SoundCategory.PLAYERS, 0.9f, 0.8f);
        return ActionResult.SUCCESS;
    }

    private static void applyErasureRestoreDamage(ServerWorld world, UUID ownerId, BlockPos center, PowerConfigs.Illusionist cfg) {
        if (world.getServer() == null || GraceSystem.isActive(world.getServer())) return;
        ServerPlayerEntity owner = world.getServer().getPlayerManager().getPlayer(ownerId);
        if (owner == null || !owner.isAlive() || owner.isSpectator()
                || PlayerDataStore.get(world.getServer()).getPowerId(ownerId) != PowerId.ILLUSIONIST
                || GrimoireSystem.isSkillsetActive(owner)) return;
        Box box = new Box(center).expand(2.0);
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, box, LivingEntity::isAlive)) {
            if (!CombatUtil.canHarm(owner, e)) continue;
            e.damage(world, world.getDamageSources().indirectMagic(owner, owner), (float) cfg.spatialErasureDamage);
            if (cfg.spatialErasureSlownessTicks > 0) {
                e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, cfg.spatialErasureSlownessTicks, 2));
            }
        }
    }

    private void toggleGrip(ServerPlayerEntity player) {
        UUID id = player.getUuid();
        Entity current = heldEntities.remove(id);
        MinecraftServer currentServer = player.getEntityWorld().getServer();
        if (current != null) {
            releaseNoGravity(current, currentServer);
            if (currentServer != null) {
                CooldownSystem.get(currentServer).set(id, CD_GRIP, YPConfig.get().powers.illusionist.gripReleaseCooldownTicks);
            }
            player.sendMessage(Text.literal("Released Psychokinetic Grip.").formatted(Formatting.GRAY), true);
            return;
        }
        Entity best = findGripTarget(player);
        if (best == null) {
            player.sendMessage(Text.literal("No target in Psychokinetic Grip range.").formatted(Formatting.YELLOW), true);
            return;
        }
        heldEntities.put(id, best);
        gripDistances.put(id, Math.max(2.0, Math.min(10.0, best.getEntityPos().distanceTo(player.getEyePos()))));
        acquireNoGravity(best);
        player.sendMessage(Text.literal("Gripped " + best.getName().getString() + "! (Shift+H or Attack to throw)").formatted(Formatting.LIGHT_PURPLE), true);
    }

    private Entity findGripTarget(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return null;
        PowerConfigs.Illusionist cfg = YPConfig.get().powers.illusionist;
        double range = cfg.gripRange + (AwakeningSystem.isAwakened(world.getServer(), player.getUuid(), PowerId.ILLUSIONIST) ? 4.0 : 0.0);
        Vec3d eye = player.getEyePos();
        Vec3d look = CombatUtil.safeLook(player);
        Box search = player.getBoundingBox().stretch(look.multiply(range)).expand(1.8);

        Entity best = null;
        double bestDistSq = range * range;
        for (Entity candidate : world.getOtherEntities(player, search,
                e -> e.isAlive()
                        && !(e instanceof EnderDragonEntity || e instanceof WitherEntity || e instanceof WardenEntity)
                        && (e instanceof ItemEntity || CombatUtil.canHarm(player, e)))) {
            Vec3d delta = candidate.getBoundingBox().getCenter().subtract(eye);
            double d = delta.length();
            if (d < 0.2 || d > range || look.dotProduct(delta.normalize()) < 0.90) continue;
            if (!player.canSee(candidate)) continue;
            if (d * d < bestDistSq) {
                bestDistSq = d * d;
                best = candidate;
            }
        }
        return best;
    }

    private boolean throwGrip(ServerPlayerEntity player) {
        Entity held = heldEntities.remove(player.getUuid());
        if (held == null || held.isRemoved()) return false;
        MinecraftServer server = player.getEntityWorld().getServer();
        releaseNoGravity(held, server);
        PowerConfigs.Illusionist cfg = YPConfig.get().powers.illusionist;
        Vec3d vel = CombatUtil.safeLook(player).multiply(cfg.gripThrowMultiplier);
        held.setVelocity(vel);
        ((EntityVelocityAccessor) held).invokeYppowersScheduleVelocityUpdate();
        RitualSystem.tagEntityCredit(player, PowerId.ILLUSIONIST, "illusionist_kills", held, 140);
        if (server != null) CooldownSystem.get(server).set(player.getUuid(), CD_GRIP, cfg.gripReleaseCooldownTicks);
        if (player.getEntityWorld() instanceof ServerWorld world) {
            VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.ENTITY_SHULKER_SHOOT, SoundCategory.PLAYERS, 1.0f, 1.2f);
        }
        return true;
    }

    private void adjustGripDistance(ServerPlayerEntity player) {
        UUID id = player.getUuid();
        if (!heldEntities.containsKey(id)) {
            player.sendMessage(Text.literal("Grab an entity first with H.").formatted(Formatting.GRAY), true);
            return;
        }
        double cur = gripDistances.getOrDefault(id, YPConfig.get().powers.illusionist.gripDefaultDistance);
        double next = cur >= 10.0 ? 2.0 : cur + 1.0;
        gripDistances.put(id, next);
        player.sendMessage(Text.literal("Grip distance: " + (int) next + " blocks").formatted(Formatting.LIGHT_PURPLE), true);
    }

    /* --------------------------------------------------------------- */
    /* Cloud Flight                                                    */
    /* --------------------------------------------------------------- */

    private void toggleCloudFlight(ServerPlayerEntity player) {
        UUID id = player.getUuid();
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return;

        if (cloudFlight.contains(id)) {
            // Deactivate flight — dissolve the cloud
            cloudFlight.remove(id);
            player.getAbilities().allowFlying = false;
            player.getAbilities().flying = false;
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 60, 0, false, false));
            player.sendMessage(Text.literal("The illusion cloud dissolves.").formatted(Formatting.GRAY), true);
            if (player.getEntityWorld() instanceof ServerWorld w) {
                VfxSystem.spawn(w, ParticleTypes.SOUL_FIRE_FLAME,
                        player.getX(), player.getY() + 0.5, player.getZ(), 20,
                        0.4, 0.5, 0.4, 0.15);
                VfxSystem.playSound(w, player.getEntityPos(), SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE, SoundCategory.PLAYERS, 0.6f, 1.4f);
            }
        } else {
            // Activate flight — summon the illusion cloud
            double cost = YPConfig.get().powers.illusionist.cloudFlightEnergyCost;
            if (!com.yppowers.system.TestModeSystem.isEnabled(id)
                    && cost > 0.0
                    && !com.yppowers.system.EnergySystem.get(server).trySpend(player, cost, "Cloud Flight")) {
                return;
            }
            cloudFlight.add(id);
            player.getAbilities().allowFlying = true;
            player.getAbilities().flying = true;
            player.sendMessage(Text.literal("You sit upon a cloud of illusion.").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), true);
            if (player.getEntityWorld() instanceof ServerWorld w) {
                VfxSystem.spawn(w, ParticleTypes.SOUL_FIRE_FLAME,
                        player.getX(), player.getY() + 0.5, player.getZ(), 35,
                        0.6, 0.8, 0.6, 0.2);
                VfxSystem.playSound(w, player.getEntityPos(), SoundEvents.ITEM_ELYTRA_FLYING, SoundCategory.PLAYERS, 0.9f, 1.3f);
            }
        }
    }

    private boolean isCloudFlightActive(ServerPlayerEntity player) {
        return cloudFlight.contains(player.getUuid());
    }

    /* --------------------------------------------------------------- */

    @Override
    public void onPlayerTick(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();
        MinecraftServer srv = player.getEntityWorld().getServer();
        boolean grace = srv != null && GraceSystem.isActive(srv);
        Entity held = heldEntities.get(uuid);

        // Cloud Flight upkeep
        if (cloudFlight.contains(uuid)) {
            if (grace || !player.isAlive() || player.isSpectator()) {
                cloudFlight.remove(uuid);
                player.getAbilities().allowFlying = false;
                player.getAbilities().flying = false;
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 60, 0, false, false));
                if (player.getEntityWorld() instanceof ServerWorld w) {
                    VfxSystem.spawn(w, ParticleTypes.SOUL_FIRE_FLAME,
                            player.getX(), player.getY() + 0.5, player.getZ(), 15,
                            0.3, 0.4, 0.3, 0.1);
                }
            } else if (player.getEntityWorld() instanceof ServerWorld world && world.getServer() != null) {
                PowerConfigs.Illusionist cfg = YPConfig.get().powers.illusionist;
                double upkeepPerSecond = cfg.cloudFlightUpkeepPerSecond;
                if (!com.yppowers.system.TestModeSystem.isEnabled(uuid)
                        && upkeepPerSecond > 0.0
                        && world.getServer().getTicks() % 20 == 0) {
                    if (!com.yppowers.system.EnergySystem.get(world.getServer()).trySpendUpkeep(player, upkeepPerSecond)) {
                        cloudFlight.remove(uuid);
                        player.getAbilities().allowFlying = false;
                        player.getAbilities().flying = false;
                        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 60, 0, false, false));
                        player.sendMessage(Text.literal("Cloud Flight ended — out of Energy.").formatted(Formatting.RED), true);
                        if (world instanceof ServerWorld sw) {
                            VfxSystem.spawn(sw, ParticleTypes.SOUL_FIRE_FLAME,
                                    player.getX(), player.getY() + 0.5, player.getZ(), 15,
                                    0.3, 0.4, 0.3, 0.1);
                        }
                    }
                }
                // Ambient cloud particles around the player while flying
                if (world.getServer().getTicks() % 4 == 0) {
                    VfxSystem.spawn(world, ParticleTypes.SOUL_FIRE_FLAME,
                            player.getX(), player.getY() - 0.2, player.getZ(), 3,
                            0.25, 0.15, 0.25, 0.05);
                }
            }
        }

        if (held != null) {
            boolean invalid = grace || !player.isAlive() || player.isSpectator()
                    || held.isRemoved() || !held.isAlive() || held.getEntityWorld() != player.getEntityWorld();
            if (!invalid && !(held instanceof ItemEntity) && !CombatUtil.canHarm(player, held)) {
                invalid = true;
            }
            if (!invalid) {
                PowerConfigs.Illusionist cfg = YPConfig.get().powers.illusionist;
                double awakenedBonus = srv != null && AwakeningSystem.isAwakened(srv, uuid, PowerId.ILLUSIONIST) ? 4.0 : 0.0;
                double dist = gripDistances.getOrDefault(uuid, cfg.gripDefaultDistance);
                double tether = Math.max(cfg.gripRange + awakenedBonus, dist) + 2.0;
                if (held.getEntityPos().squaredDistanceTo(player.getEntityPos()) > tether * tether) {
                    invalid = true;
                }
            }
            if (invalid) {
                heldEntities.remove(uuid);
                releaseNoGravity(held, srv);
            } else {
                double dist = gripDistances.getOrDefault(uuid, YPConfig.get().powers.illusionist.gripDefaultDistance);
                Vec3d targetPos = player.getEyePos().add(CombatUtil.safeLook(player).multiply(dist));
                Vec3d vel = targetPos.subtract(held.getEntityPos()).multiply(0.5);
                held.setVelocity(vel);
                held.fallDistance = 0.0f;
                ((EntityVelocityAccessor) held).invokeYppowersScheduleVelocityUpdate();
            }
        }

        if (!player.isAlive() || player.isSpectator() || grace) return;

        // Passive item & XP attraction
        int rad = YPConfig.get().powers.illusionist.gripPassiveRadius;
        if (rad > 0 && player.getEntityWorld() instanceof ServerWorld world
                && world.getServer() != null && world.getServer().getTicks() % 5 == 0) {
            Box box = player.getBoundingBox().expand(rad);
            for (Entity e : world.getOtherEntities(player, box, x -> x instanceof ItemEntity || x instanceof ExperienceOrbEntity)) {
                if (e instanceof ItemEntity item && item.cannotPickup()) continue;
                Vec3d pull = player.getEntityPos().add(0, 0.7, 0).subtract(e.getEntityPos());
                if (pull.lengthSquared() > 0.25) {
                    e.addVelocity(pull.normalize().multiply(0.25));
                }
            }
        }
    }

    @Override
    public void onAnyPlayerDisconnect(ServerPlayerEntity player) {
        UUID id = player.getUuid();
        cloudFlight.remove(id);
        if (noGravityClaims.containsKey(id)) {
            Boolean originallyHad = managedNoGravityOriginal.get(id);
            noGravityClaims.remove(id);
            managedNoGravityOriginal.remove(id);
            if (!Boolean.TRUE.equals(originallyHad)) {
                player.setNoGravity(false);
            }
        }
        Iterator<Map.Entry<UUID, Entity>> heldIt = heldEntities.entrySet().iterator();
        while (heldIt.hasNext()) {
            Map.Entry<UUID, Entity> entry = heldIt.next();
            Entity held = entry.getValue();
            if (held == player || (held != null && held.getUuid().equals(id))) {
                heldIt.remove();
                gripDistances.remove(entry.getKey());
            }
        }
        for (CelestialPull pull : activePulls) {
            pull.weightlessEntities.remove(id);
        }
    }

    @Override
    public void onAnyPlayerJoin(ServerPlayerEntity player) {
        if (!noGravityClaims.containsKey(player.getUuid()) && player.hasNoGravity()) {
            player.setNoGravity(false);
        }
    }

    private void releaseHeldFor(ServerPlayerEntity player) {
        Entity held = heldEntities.remove(player.getUuid());
        releaseNoGravity(held, player.getEntityWorld().getServer());
        gripDistances.remove(player.getUuid());
    }

    @Override
    public void onDeath(ServerPlayerEntity player) {
        erasureArmed.remove(player.getUuid());
        cloudFlight.remove(player.getUuid());
        releaseHeldFor(player);
        cancelPullsFor(player);
    }

    @Override
    public void onDisconnect(ServerPlayerEntity player) {
        erasureArmed.remove(player.getUuid());
        cloudFlight.remove(player.getUuid());
        releaseHeldFor(player);
        cancelPullsFor(player);
    }

    @Override
    public void onRemove(ServerPlayerEntity player) {
        erasureArmed.remove(player.getUuid());
        cloudFlight.remove(player.getUuid());
        releaseHeldFor(player);
        cancelPullsFor(player);
    }

    @Override
    public void onServerStopping(MinecraftServer server) {
        for (CelestialPull pull : activePulls) restorePullEntities(server, pull);
        activePulls.clear();
        for (Entity e : new ArrayList<>(heldEntities.values())) releaseNoGravity(e, server);
        heldEntities.clear();
        for (UUID id : cloudFlight) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p != null) {
                p.getAbilities().allowFlying = false;
                p.getAbilities().flying = false;
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 60, 0, false, false));
            }
        }
        cloudFlight.clear();
    }

    @Override
    public void onServerStopped(MinecraftServer server) {
        activePulls.clear();
        heldEntities.clear();
        erasureArmed.clear();
        gripDistances.clear();
        managedNoGravityOriginal.clear();
        noGravityClaims.clear();
        cloudFlight.clear();
    }

    @Override
    public void onGrimoireSuspend(ServerPlayerEntity player) {
        cloudFlight.remove(player.getUuid());
        player.getAbilities().allowFlying = false;
        player.getAbilities().flying = false;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 60, 0, false, false));
    }

    /* --------------------------------------------------------------- */
    /* Legacy Celestial Pull (retained for world-state compatibility)  */
    /* --------------------------------------------------------------- */

    private void startCelestialPull(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        PowerConfigs.Illusionist cfg = YPConfig.get().powers.illusionist;
        HitResult hit = player.raycast(40.0, 0.0f, false);
        Vec3d center = hit.getPos();
        double radius = Math.min(14.0, cfg.celestialMoonRadius * cfg.celestialMoonScale);
        Vec3d moonPos = center.add(0, cfg.celestialMoonHeight, 0);

        CelestialPull pull = new CelestialPull(
                player.getUuid(), world, center, moonPos, radius,
                cfg.celestialWeightlessRadius, cfg.celestialPullRadius,
                cfg.celestialCraterRadius, cfg.celestialCraterDamage, cfg.celestialPullDurationTicks
        );
        spawnHollowMoon(pull, cfg.celestialMoonMaxBlocks);
        activePulls.add(pull);

        CooldownSystem.get(world.getServer()).setPersistent(player.getUuid(), "illusionist_celestial_pull", cfg.celestialPullCooldownTicks);
        VfxSystem.lightPillar(world, ParticleTypes.PORTAL, center, cfg.celestialMoonHeight, 32);
        VfxSystem.playSound(world, center, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.PLAYERS, 1.4f, 0.6f);
        player.sendMessage(Text.literal("CELESTIAL PULL!").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), true);
    }

    private static void spawnHollowMoon(CelestialPull pull, int maxBlocks) {
        int count = Math.min(maxBlocks, 480);
        double goldenAngle = Math.PI * (3.0 - Math.sqrt(5.0));
        BlockState[] palette = {Blocks.END_STONE.getDefaultState(), Blocks.DEEPSLATE.getDefaultState(), Blocks.OBSIDIAN.getDefaultState()};
        for (int i = 0; i < count; i++) {
            double y = 1.0 - (2.0 * i) / Math.max(1, count - 1);
            double r = Math.sqrt(Math.max(0.0, 1.0 - y * y));
            double theta = goldenAngle * i;
            Vec3d offset = new Vec3d(Math.cos(theta) * r, y, Math.sin(theta) * r).multiply(pull.moonRadius);
            Vec3d pos = pull.moonCenter.add(offset);
            BlockPos bp = BlockPos.ofFloored(pos);
            if (!pull.world.getBlockState(bp).isAir()) continue;
            DisplayEntity.BlockDisplayEntity display = new DisplayEntity.BlockDisplayEntity(EntityType.BLOCK_DISPLAY, pull.world);
            display.setBlockState(palette[i % palette.length]);
            display.setNoGravity(true);
            display.setPosition(pos.x, pos.y, pos.z);
            pull.world.spawnEntity(display);
            pull.moonBlocks.add(display);
        }
    }

    private void detonateCelestialPull(MinecraftServer server, CelestialPull pull) {
        restorePullEntities(server, pull);
        ServerPlayerEntity owner = server.getPlayerManager().getPlayer(pull.ownerId);
        if (owner == null || !owner.isAlive() || owner.isSpectator() || GraceSystem.isActive(server)) return;

        VfxSystem.flash(pull.world, pull.center.add(0, 1.0, 0));
        VfxSystem.shockwave(pull.world, ParticleTypes.EXPLOSION, ParticleTypes.FLAME, pull.center.add(0, 0.4, 0), pull.craterRadius, 40);
        VfxSystem.playSound(pull.world, pull.center, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 2.2f, 0.5f);

        Box cBox = Box.of(pull.center, pull.craterRadius * 2.0, pull.craterRadius * 2.0, pull.craterRadius * 2.0);
        for (LivingEntity target : pull.world.getEntitiesByClass(LivingEntity.class, cBox,
                e -> CombatUtil.canHarm(owner, e))) {
            if (target.getEntityPos().distanceTo(pull.center) <= pull.craterRadius) {
                target.damage(pull.world, pull.world.getDamageSources().indirectMagic(owner, owner), (float) pull.damage);
                target.setVelocity(0, -1.6, 0);
                ((EntityVelocityAccessor) target).invokeYppowersScheduleVelocityUpdate();
            }
        }
    }

    private static boolean supportsNoGravityTracking(Entity entity) {
        return entity instanceof LivingEntity || entity instanceof ItemEntity;
    }

    private void acquireNoGravity(Entity entity) {
        if (entity == null || !supportsNoGravityTracking(entity)) return;
        UUID id = entity.getUuid();
        int claims = noGravityClaims.getOrDefault(id, 0);
        if (claims == 0) {
            managedNoGravityOriginal.put(id, entity.hasNoGravity());
            if (!entity.hasNoGravity()) entity.setNoGravity(true);
        }
        noGravityClaims.put(id, claims + 1);
    }

    private void releaseNoGravity(Entity entity, MinecraftServer server) {
        if (entity == null) return;
        MinecraftServer srv = server != null ? server : entity.getEntityWorld().getServer();
        releaseNoGravity(entity.getUuid(), srv);
    }

    private void releaseNoGravity(UUID id, MinecraftServer server) {
        if (id == null) return;
        int claims = noGravityClaims.getOrDefault(id, 0);
        if (claims <= 0) return;
        if (claims > 1) {
            noGravityClaims.put(id, claims - 1);
            return;
        }
        noGravityClaims.remove(id);
        Boolean originallyHad = managedNoGravityOriginal.remove(id);
        if (Boolean.TRUE.equals(originallyHad)) return;
        Entity target = findEntity(server, id);
        if (target != null) target.setNoGravity(false);
    }

    private static Entity findEntity(MinecraftServer server, UUID id) {
        if (server == null || id == null) return null;
        ServerPlayerEntity online = server.getPlayerManager().getPlayer(id);
        if (online != null) return online;
        for (ServerWorld world : server.getWorlds()) {
            Entity found = world.getEntity(id);
            if (found != null) return found;
        }
        return null;
    }

    private void restorePullEntities(MinecraftServer server, CelestialPull pull) {
        for (DisplayEntity.BlockDisplayEntity display : pull.moonBlocks) {
            if (!display.isRemoved()) display.discard();
        }
        pull.moonBlocks.clear();
        for (UUID id : pull.weightlessEntities) {
            releaseNoGravity(id, server);
        }
        pull.weightlessEntities.clear();
    }

    private void cancelPullsFor(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        Iterator<CelestialPull> it = activePulls.iterator();
        while (it.hasNext()) {
            CelestialPull pull = it.next();
            if (pull.ownerId.equals(player.getUuid())) {
                restorePullEntities(server, pull);
                it.remove();
            }
        }
    }
}
