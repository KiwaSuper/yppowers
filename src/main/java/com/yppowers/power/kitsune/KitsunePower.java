package com.yppowers.power.kitsune;

import com.yppowers.YPPowersMod;
import com.yppowers.config.PowerConfigs;
import com.yppowers.config.YPConfig;
import com.yppowers.core.AbilitySlot;
import com.yppowers.core.AbilitySpec;
import com.yppowers.core.Power;
import com.yppowers.core.PowerId;
import com.yppowers.mixin.EntityVelocityAccessor;
import com.yppowers.power.timewarper.TimeDomainManager;
import com.yppowers.progression.AwakeningSystem;
import com.yppowers.progression.RitualSystem;
import com.yppowers.system.CombatUtil;
import com.yppowers.system.CooldownSystem;
import com.yppowers.system.GraceSystem;
import com.yppowers.system.TempBlockSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.passive.FoxEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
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
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Kitsune: Giant Kitsune transformation (R) with long-range block placement,
 * Claw Swipe (G), Foxfire Burst (H), Spirit Pounce (V), Foxfire Detonation (B), and blue soul-fire DoT.
 */
public final class KitsunePower extends Power {
    private static final String CD_CLAW = "kitsune_claw";
    private static final String CD_BURST = "kitsune_burst";
    private static final String CD_POUNCE = "kitsune_pounce";
    private static final String CD_DETONATE = "kitsune_detonate";
    private static final String CD_TRANSFORM = "kitsune_transform";
    private static final String CD_TUNNEL = "kitsune_tunnel";
    private static final Identifier MOD_FOX_SPEED = Identifier.of(YPPowersMod.MOD_ID, "kitsune_fox_speed");

    private static final class FoxfireMark {
        final ServerWorld world;
        int ticksRemaining;
        int clock;

        FoxfireMark(ServerWorld world, int ticksRemaining) {
            this.world = world;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private static final class FoxForm {
        final FoxEntity avatar;
        int ticksRemaining;
        UUID pounceTargetId;
        int pounceTicks;

        FoxForm(FoxEntity avatar, int ticksRemaining) {
            this.avatar = avatar;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private final Map<UUID, FoxForm> transformed = new HashMap<>();
    private final Map<UUID, Entity> carriedEntities = new HashMap<>();
    private final Map<UUID, Map<UUID, FoxfireMark>> foxfire = new HashMap<>();

    @Override
    public PowerId id() {
        return PowerId.KITSUNE;
    }

    @Override
    public boolean hasPassiveAwakening() {
        return true;
    }

    @Override
    public List<AbilitySpec> hudAbilities(ServerPlayerEntity player) {
        return List.of(
                AbilitySpec.active(AbilitySlot.PRIMARY, "Claw Swipe", CD_CLAW),
                AbilitySpec.utility(AbilitySlot.PRIMARY_ALT, "Carry/Tunnel"),
                AbilitySpec.active(AbilitySlot.SECONDARY, "Foxfire Burst", CD_BURST),
                AbilitySpec.active(AbilitySlot.SECONDARY_ALT, "Detonate", CD_DETONATE),
                AbilitySpec.active(AbilitySlot.ULTIMATE, "Spirit Pounce", CD_POUNCE),
                AbilitySpec.active(AbilitySlot.AWAKENING, "Giant Fox", CD_TRANSFORM)
        );
    }

    @Override
    public String hudStatusChip(ServerPlayerEntity player) {
        FoxForm form = transformed.get(player.getUuid());
        return form != null ? "GIANT FOX " + CooldownSystem.formatSeconds(form.ticksRemaining) : "Human Form";
    }

    @Override
    public boolean supportsSlot(ServerPlayerEntity player, AbilitySlot slot) {
        return slot == AbilitySlot.PRIMARY || slot == AbilitySlot.PRIMARY_ALT
                || slot == AbilitySlot.SECONDARY || slot == AbilitySlot.SECONDARY_ALT
                || slot == AbilitySlot.ULTIMATE || slot == AbilitySlot.AWAKENING;
    }

    @Override
    public boolean isCancelOrDeactivateAction(ServerPlayerEntity player, AbilitySlot slot) {
        return (slot == AbilitySlot.AWAKENING && transformed.containsKey(player.getUuid()))
                || (slot == AbilitySlot.PRIMARY_ALT && carriedEntities.containsKey(player.getUuid()));
    }

    @Override
    public double energyCost(ServerPlayerEntity player, AbilitySlot slot) {
        PowerConfigs.Kitsune cfg = YPConfig.get().powers.kitsune;
        return switch (slot) {
            case PRIMARY -> cfg.clawEnergyCost;
            case SECONDARY -> cfg.burstEnergyCost;
            case ULTIMATE -> cfg.pounceEnergyCost;
            case SECONDARY_ALT -> cfg.detonationEnergyCost;
            case AWAKENING -> 0.0;
            case PRIMARY_ALT -> carriedEntities.containsKey(player.getUuid()) ? 0.0 : super.energyCost(player, slot);
            default -> super.energyCost(player, slot);
        };
    }

    @Override
    public boolean canActivate(ServerPlayerEntity player, AbilitySlot slot) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        CooldownSystem cds = CooldownSystem.get(server);
        if (slot == AbilitySlot.AWAKENING) {
            return transformed.containsKey(player.getUuid()) || cds.checkReady(player, CD_TRANSFORM, "Giant Kitsune");
        }
        if ((slot == AbilitySlot.PRIMARY || slot == AbilitySlot.SECONDARY
                || slot == AbilitySlot.ULTIMATE || slot == AbilitySlot.PRIMARY_ALT)
                && !transformed.containsKey(player.getUuid())) {
            player.sendMessage(Text.literal("Transform into Giant Kitsune (Shift+V) first!").formatted(Formatting.AQUA), true);
            return false;
        }
        return switch (slot) {
            case PRIMARY -> cds.checkReady(player, CD_CLAW, "Claw Swipe");
            case SECONDARY -> cds.checkReady(player, CD_BURST, "Foxfire Burst");
            case ULTIMATE -> cds.checkReady(player, CD_POUNCE, "Spirit Pounce");
            case SECONDARY_ALT -> {
                Map<UUID, FoxfireMark> marks = foxfire.get(player.getUuid());
                if (marks == null || marks.isEmpty()) {
                    player.sendMessage(Text.literal("No targets afflicted with Foxfire!").formatted(Formatting.YELLOW), true);
                    yield false;
                }
                boolean anyLive = false;
                Iterator<Map.Entry<UUID, FoxfireMark>> markIt = marks.entrySet().iterator();
                while (markIt.hasNext()) {
                    Map.Entry<UUID, FoxfireMark> entry = markIt.next();
                    Entity e = entry.getValue().world.getEntity(entry.getKey());
                    if (e instanceof LivingEntity living && living.isAlive() && CombatUtil.canHarm(player, living)) {
                        anyLive = true;
                    } else {
                        markIt.remove();
                    }
                }
                if (marks.isEmpty()) foxfire.remove(player.getUuid());
                if (!anyLive) {
                    player.sendMessage(Text.literal("No targets afflicted with Foxfire!").formatted(Formatting.YELLOW), true);
                    yield false;
                }
                yield cds.checkReady(player, CD_DETONATE, "Foxfire Detonation");
            }
            case PRIMARY_ALT -> {
                if (carriedEntities.containsKey(player.getUuid())) yield true;
                if (findCarryTarget(player) != null) yield true;
                if (!cds.checkReady(player, CD_TUNNEL, "Fox Tunnel")) yield false;
                if (!hasTunnelableBlock(player)) {
                    player.sendMessage(Text.literal("No target to carry or soft blocks to tunnel.").formatted(Formatting.YELLOW), true);
                    yield false;
                }
                yield true;
            }
            default -> false;
        };
    }

    @Override
    public void activate(ServerPlayerEntity player, AbilitySlot slot) {
        switch (slot) {
            case PRIMARY -> clawSwipe(player);
            case SECONDARY -> foxfireBurst(player);
            case ULTIMATE -> spiritPounce(player);
            case SECONDARY_ALT -> foxfireDetonation(player);
            case AWAKENING -> toggleTransform(player);
            case PRIMARY_ALT -> handleCarryOrTunnel(player);
            default -> {}
        }
    }

    private LivingEntity findCarryTarget(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world)) return null;
        Box search = player.getBoundingBox().expand(4.0);
        LivingEntity best = null;
        double bestDistSq = 16.0;
        for (LivingEntity cand : world.getEntitiesByClass(LivingEntity.class, search,
                e -> e != player && e.isAlive()
                        && !(e instanceof EnderDragonEntity || e instanceof WitherEntity || e instanceof WardenEntity)
                        && CombatUtil.canHarm(player, e))) {
            double dSq = player.squaredDistanceTo(cand);
            if (dSq < bestDistSq) {
                bestDistSq = dSq;
                best = cand;
            }
        }
        return best;
    }

    private static boolean isTunnelable(ServerWorld world, net.minecraft.util.math.BlockPos p) {
        if (!world.getWorldBorder().contains(p)) return false;
        if (TempBlockSystem.isTracked(world, p)) return false;
        if (!TimeDomainManager.mayModifyBlock(world, p)) return false;
        var st = world.getBlockState(p);
        if (st.isAir() || !st.getFluidState().isEmpty() || TempBlockSystem.isProtectedBlock(world, p, st)) return false;
        float hardness = st.getHardness(world, p);
        return hardness >= 0.0f && hardness <= 2.5f;
    }

    private static boolean hasTunnelableBlock(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world)) return false;
        Vec3d look = CombatUtil.safeLook(player);
        for (int step = 1; step <= 4; step++) {
            net.minecraft.util.math.BlockPos base = net.minecraft.util.math.BlockPos.ofFloored(player.getEntityPos().add(look.multiply(step)));
            for (int dy = 0; dy <= 1; dy++) {
                if (isTunnelable(world, base.up(dy))) return true;
            }
        }
        return false;
    }

    private void handleCarryOrTunnel(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world)) return;
        UUID id = player.getUuid();
        Entity current = carriedEntities.remove(id);
        if (current != null) {
            if (!current.isRemoved()) current.setNoGravity(false);
            player.sendMessage(Text.literal("Released carried target.").formatted(Formatting.GRAY), true);
            return;
        }

        LivingEntity best = findCarryTarget(player);
        if (best != null) {
            best.setNoGravity(true);
            carriedEntities.put(id, best);
            player.sendMessage(Text.literal("Carrying " + best.getName().getString() + "! Press Shift+G to release.").formatted(Formatting.AQUA), true);
            return;
        }

        Vec3d look = CombatUtil.safeLook(player);
        int broken = 0;
        for (int step = 1; step <= 4; step++) {
            net.minecraft.util.math.BlockPos base = net.minecraft.util.math.BlockPos.ofFloored(player.getEntityPos().add(look.multiply(step)));
            for (int dy = 0; dy <= 1; dy++) {
                net.minecraft.util.math.BlockPos p = base.up(dy);
                if (isTunnelable(world, p) && world.breakBlock(p, false, player)) {
                    broken++;
                }
            }
        }
        if (broken > 0) {
            if (world.getServer() != null) {
                CooldownSystem.get(world.getServer()).set(id, CD_TUNNEL, 40);
            }
            VfxSystem.burst(world, "foxfire", ParticleTypes.SOUL_FIRE_FLAME, player.getEntityPos().add(look.multiply(2.0)), 14, 0.5, 0.05);
            VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.BLOCK_GRAVEL_BREAK, SoundCategory.PLAYERS, 1.0f, 0.9f);
        } else {
            player.sendMessage(Text.literal("No target to carry or soft blocks to tunnel.").formatted(Formatting.YELLOW), true);
        }
    }

    private void toggleTransform(ServerPlayerEntity player) {
        if (transformed.containsKey(player.getUuid())) {
            endTransform(player, true);
            return;
        }
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        PowerConfigs.Kitsune cfg = YPConfig.get().powers.kitsune;

        FoxEntity fox = EntityType.FOX.create(world, SpawnReason.TRIGGERED);
        if (fox != null) {
            fox.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch());
            fox.setAiDisabled(true);
            fox.setInvulnerable(true);
            fox.setSilent(true);
            fox.setNoGravity(true);
            fox.addCommandTag(com.yppowers.power.shadowarcher.ShadowArcherPower.DISGUISE_TAG);
            var scale = fox.getAttributeInstance(EntityAttributes.SCALE);
            if (scale != null) scale.setBaseValue(2.6);
            world.spawnEntity(fox);
            com.yppowers.network.YPNetworking.sendMorphView(player, true, fox.getId(), 1.62f, 1.85f, "minecraft:fox");
        }

        boolean awakened = AwakeningSystem.isAwakened(world.getServer(), player.getUuid(), PowerId.KITSUNE);
        int dur = awakened ? (int) Math.round(cfg.transformationDurationTicks * 1.4) : cfg.transformationDurationTicks;
        transformed.put(player.getUuid(), new FoxForm(fox, dur));
        CooldownSystem.get(world.getServer()).set(player.getUuid(), CD_TRANSFORM, cfg.transformationCooldownTicks);

        EntityAttributeInstance speed = player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (speed != null) {
            if (speed.getModifier(MOD_FOX_SPEED) != null) speed.removeModifier(MOD_FOX_SPEED);
            speed.addTemporaryModifier(new EntityAttributeModifier(
                    MOD_FOX_SPEED, Math.max(0.0, cfg.transformationSpeedMultiplier - 1.0), EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, dur, 0, false, false));
        VfxSystem.risingHelix(world, ParticleTypes.SOUL_FIRE_FLAME, player.getEntityPos(), 1.4, 2.8, 22);
        VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.ENTITY_FOX_AMBIENT, SoundCategory.PLAYERS, 1.2f, 0.7f);
        player.sendMessage(Text.literal("GIANT KITSUNE TRANSFORMATION!").formatted(Formatting.AQUA, Formatting.BOLD), true);
    }

    private void endTransform(ServerPlayerEntity player, boolean notify) {
        FoxForm form = transformed.remove(player.getUuid());
        if (form == null) return;
        Entity carried = carriedEntities.remove(player.getUuid());
        if (carried != null && !carried.isRemoved()) {
            carried.setNoGravity(false);
        }
        if (form.avatar != null && !form.avatar.isRemoved()) {
            form.avatar.discard();
        }
        com.yppowers.network.YPNetworking.sendMorphView(player, false, -1, 1.62f, 1.8f, "");
        EntityAttributeInstance speed = player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(MOD_FOX_SPEED) != null) speed.removeModifier(MOD_FOX_SPEED);
        StatusEffectInstance invis = player.getStatusEffect(StatusEffects.INVISIBILITY);
        if (invis != null && invis.getAmplifier() == 0
                && !invis.isAmbient() && !invis.shouldShowParticles()
                && invis.getDuration() <= Math.max(0, form.ticksRemaining) + 5) {
            player.removeStatusEffect(StatusEffects.INVISIBILITY);
        }
        if (notify) player.sendMessage(Text.literal("Returned to human form.").formatted(Formatting.GRAY), true);
    }

    private void clawSwipe(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        PowerConfigs.Kitsune cfg = YPConfig.get().powers.kitsune;
        Vec3d look = CombatUtil.safeLook(player);
        Vec3d center = player.getEyePos().add(look.multiply(cfg.clawRange * 0.55));
        Box area = Box.of(center, cfg.clawRange * 2.0, cfg.clawRange * 2.0, cfg.clawRange * 2.0);
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, area, e -> CombatUtil.canHarm(player, e))) {
            Vec3d delta = target.getBoundingBox().getCenter().subtract(player.getEyePos());
            double dist = delta.length();
            if (dist > cfg.clawRange || dist < 0.1 || look.dotProduct(delta.normalize()) < 0.35) continue;
            target.damage(world, world.getDamageSources().playerAttack(player), (float) cfg.clawDamage);
            applyFoxfire(player, target);
            Vec3d push = delta.normalize().multiply(0.9).add(0, 0.28, 0);
            target.addVelocity(push);
            ((EntityVelocityAccessor) target).invokeYppowersScheduleVelocityUpdate();
        }
        VfxSystem.burst(world, ParticleTypes.SWEEP_ATTACK, center, 6, 0.7, 0.0);
        VfxSystem.burst(world, ParticleTypes.SOUL_FIRE_FLAME, center, 18, 0.7, 0.04);
        VfxSystem.playSound(world, center, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.0f, 0.75f);
        CooldownSystem.get(world.getServer()).set(player.getUuid(), CD_CLAW, cfg.clawCooldownTicks);
    }

    private void foxfireBurst(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        PowerConfigs.Kitsune cfg = YPConfig.get().powers.kitsune;
        Vec3d origin = player.getEyePos();
        Vec3d dir = CombatUtil.safeLook(player);
        double maxRange = 16.0 * cfg.burstSpeed;

        VfxSystem.beam(world, ParticleTypes.SOUL_FIRE_FLAME, origin.add(dir), origin.add(dir.multiply(maxRange)), 22);
        Box area = player.getBoundingBox().stretch(dir.multiply(maxRange)).expand(1.4);
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, area, e -> CombatUtil.canHarm(player, e))) {
            Vec3d delta = target.getBoundingBox().getCenter().subtract(origin);
            double dist = delta.length();
            if (dist > maxRange || dist < 0.1 || dir.dotProduct(delta.normalize()) < 0.95) continue;
            if (!player.canSee(target)) continue;
            target.damage(world, world.getDamageSources().indirectMagic(player, player), (float) cfg.burstDamage);
            applyFoxfire(player, target);
        }
        VfxSystem.playSound(world, origin, SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 1.0f, 1.4f);
        CooldownSystem.get(world.getServer()).set(player.getUuid(), CD_BURST, cfg.burstCooldownTicks);
    }

    private void spiritPounce(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        PowerConfigs.Kitsune cfg = YPConfig.get().powers.kitsune;
        Vec3d origin = player.getEyePos();
        Vec3d dir = CombatUtil.safeLook(player);
        Box area = player.getBoundingBox().stretch(dir.multiply(cfg.pounceRange)).expand(1.6);

        LivingEntity best = null;
        double bestDistSq = cfg.pounceRange * cfg.pounceRange;
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, area, x -> CombatUtil.canHarm(player, x))) {
            Vec3d delta = e.getBoundingBox().getCenter().subtract(origin);
            double dist = delta.length();
            if (dist > cfg.pounceRange || dist < 0.1 || dir.dotProduct(delta.normalize()) < 0.90) continue;
            if (!player.canSee(e)) continue;
            if (dist * dist < bestDistSq) {
                bestDistSq = dist * dist;
                best = e;
            }
        }
        if (best != null) {
            Vec3d delta = best.getEntityPos().subtract(player.getEntityPos()).normalize();
            player.setVelocity(delta.multiply(1.5).add(0, 0.35, 0));
            ((EntityVelocityAccessor) player).invokeYppowersScheduleVelocityUpdate();
            if (player.getEntityPos().distanceTo(best.getEntityPos()) <= 4.5) {
                hitPounceTarget(world, player, best, cfg);
            } else {
                FoxForm form = transformed.get(player.getUuid());
                if (form != null) {
                    form.pounceTargetId = best.getUuid();
                    form.pounceTicks = 12;
                }
            }
        } else {
            player.setVelocity(dir.x * 1.1, 0.45, dir.z * 1.1);
            ((EntityVelocityAccessor) player).invokeYppowersScheduleVelocityUpdate();
        }
        CooldownSystem.get(world.getServer()).set(player.getUuid(), CD_POUNCE, cfg.pounceCooldownTicks);
    }

    private void hitPounceTarget(ServerWorld world, ServerPlayerEntity player, LivingEntity best, PowerConfigs.Kitsune cfg) {
        Vec3d delta = best.getEntityPos().subtract(player.getEntityPos());
        Vec3d pushDir = delta.lengthSquared() < 1.0e-4 ? CombatUtil.safeLook(player) : delta.normalize();
        best.damage(world, world.getDamageSources().playerAttack(player), (float) cfg.pounceDamage);
        applyFoxfire(player, best);
        best.addVelocity(pushDir.multiply(cfg.pounceKnockback).add(0, 0.4, 0));
        ((EntityVelocityAccessor) best).invokeYppowersScheduleVelocityUpdate();
    }

    private void foxfireDetonation(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        Map<UUID, FoxfireMark> marks = foxfire.remove(player.getUuid());
        if (marks == null || marks.isEmpty()) {
            player.sendMessage(Text.literal("No targets afflicted with Foxfire!").formatted(Formatting.YELLOW), true);
            return;
        }
        PowerConfigs.Kitsune cfg = YPConfig.get().powers.kitsune;
        int detonated = 0;
        for (Map.Entry<UUID, FoxfireMark> entry : marks.entrySet()) {
            Entity e = entry.getValue().world.getEntity(entry.getKey());
            if (!(e instanceof LivingEntity living) || !living.isAlive()) continue;
            if (!CombatUtil.canHarm(player, living)) continue;
            VfxSystem.shockwave(entry.getValue().world, ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.EXPLOSION, living.getEntityPos().add(0, 0.5, 0), cfg.detonationRadius, 24);
            VfxSystem.playSound(entry.getValue().world, living.getEntityPos(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 1.0f, 1.3f);
            Box splash = living.getBoundingBox().expand(cfg.detonationRadius);
            for (LivingEntity splashTarget : entry.getValue().world.getEntitiesByClass(LivingEntity.class, splash,
                    x -> CombatUtil.canHarm(player, x))) {
                if (splashTarget.getEntityPos().distanceTo(living.getEntityPos()) > cfg.detonationRadius) continue;
                splashTarget.damage(entry.getValue().world, entry.getValue().world.getDamageSources().indirectMagic(player, player), (float) cfg.detonationDamage);
            }
            detonated++;
        }
        if (detonated > 0) {
            CooldownSystem.get(world.getServer()).set(player.getUuid(), CD_DETONATE, cfg.detonationCooldownTicks);
        }
        player.sendMessage(Text.literal("Detonated Foxfire on " + detonated + " target(s)!").formatted(Formatting.AQUA), true);
    }

    @Override
    public ActionResult onUseItem(ServerPlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND || !transformed.containsKey(player.getUuid())) return ActionResult.PASS;
        if (player.isSpectator() || !player.canModifyBlocks()) return ActionResult.PASS;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server != null && GraceSystem.isActive(server)) return ActionResult.PASS;
        ItemStack stack = player.getMainHandStack();
        if (!(stack.getItem() instanceof BlockItem blockItem)) return ActionResult.PASS;
        HitResult hit = player.raycast(YPConfig.get().powers.kitsune.foxPlaceRange, 0.0f, false);
        if (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK
                && player.getEntityWorld() instanceof ServerWorld sw
                && TimeDomainManager.mayModifyBlock(sw, bhr.getBlockPos().offset(bhr.getSide()))) {
            ActionResult res = blockItem.place(new ItemPlacementContext(player, hand, stack, bhr));
            if (res.isAccepted()) return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }

    private void applyFoxfire(ServerPlayerEntity owner, LivingEntity target) {
        if (!(target.getEntityWorld() instanceof ServerWorld world)) return;
        int dur = YPConfig.get().powers.kitsune.foxfireDurationTicks;
        foxfire.computeIfAbsent(owner.getUuid(), ignored -> new HashMap<>())
                .put(target.getUuid(), new FoxfireMark(world, dur));
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, dur, 0, false, false));
        RitualSystem.tagEntityCredit(owner, PowerId.KITSUNE, "kitsune_kills", target, dur + 20);
    }

    @Override
    public void onPlayerTick(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();
        MinecraftServer server = player.getEntityWorld().getServer();
        if (!player.isAlive() || player.isSpectator()) {
            if (transformed.containsKey(uuid)) endTransform(player, false);
            releaseCarried(uuid);
            clearFoxfire(uuid);
            return;
        }
        if (server != null && GraceSystem.isActive(server)) {
            if (transformed.containsKey(uuid)) endTransform(player, true);
            releaseCarried(uuid);
            clearFoxfire(uuid);
            return;
        }
        FoxForm form = transformed.get(uuid);
        if (form != null) {
            form.ticksRemaining--;
            if (form.ticksRemaining <= 0
                    || (form.avatar != null && (form.avatar.getEntityWorld() != player.getEntityWorld()
                            || form.avatar.isRemoved()))) {
                endTransform(player, true);
                return;
            } else if (form.avatar != null) {
                form.avatar.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch());
                form.avatar.setHeadYaw(player.getHeadYaw());
                if (form.ticksRemaining % 4 == 0 && player.getEntityWorld() instanceof ServerWorld world) {
                    VfxSystem.burst(world, ParticleTypes.SOUL_FIRE_FLAME, player.getEntityPos().add(0, 0.3, 0), 3, 0.4, 0.02);
                }
            }
            Entity carried = carriedEntities.get(uuid);
            if (carried != null) {
                boolean invalid = carried.isRemoved() || !carried.isAlive()
                        || carried.getEntityWorld() != player.getEntityWorld()
                        || !(carried instanceof LivingEntity)
                        || !CombatUtil.canHarm(player, carried);
                if (!invalid) {
                    Vec3d holdPos = player.getEntityPos().add(0, 2.2, 0);
                    Box movedBox = carried.getBoundingBox().offset(holdPos.subtract(carried.getEntityPos()));
                    if (!player.getEntityWorld().isSpaceEmpty(carried, movedBox)) {
                        invalid = true;
                    } else {
                        carried.requestTeleport(holdPos.x, holdPos.y, holdPos.z);
                        carried.fallDistance = 0.0f;
                    }
                }
                if (invalid) {
                    carriedEntities.remove(uuid);
                    if (!carried.isRemoved()) carried.setNoGravity(false);
                }
            }
            if (form.pounceTicks > 0 && form.pounceTargetId != null && player.getEntityWorld() instanceof ServerWorld sw) {
                form.pounceTicks--;
                Entity targetEntity = sw.getEntity(form.pounceTargetId);
                if (targetEntity instanceof LivingEntity living && living.isAlive()
                        && CombatUtil.canHarm(player, living)
                        && player.getEntityPos().distanceTo(living.getEntityPos()) <= 3.8) {
                    hitPounceTarget(sw, player, living, YPConfig.get().powers.kitsune);
                    form.pounceTicks = 0;
                    form.pounceTargetId = null;
                } else if (form.pounceTicks <= 0) {
                    form.pounceTargetId = null;
                }
            }
        }

        Map<UUID, FoxfireMark> marks = foxfire.get(uuid);
        if (marks != null && !marks.isEmpty()) {
            float dps = (float) YPConfig.get().powers.kitsune.foxfireDamagePerSecond;
            Iterator<Map.Entry<UUID, FoxfireMark>> it = marks.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, FoxfireMark> entry = it.next();
                FoxfireMark m = entry.getValue();
                Entity e = m.world.getEntity(entry.getKey());
                if (!(e instanceof LivingEntity living) || !living.isAlive() || --m.ticksRemaining <= 0) {
                    it.remove();
                    continue;
                }
                m.clock++;
                if (m.clock % 5 == 0) {
                    VfxSystem.burst(m.world, ParticleTypes.SOUL_FIRE_FLAME, living.getEntityPos().add(0, 1.0, 0), 3, 0.3, 0.02);
                }
                if (m.clock >= 20) {
                    m.clock = 0;
                    if (CombatUtil.canHarm(player, living)) {
                        living.damage(m.world, m.world.getDamageSources().indirectMagic(player, player), dps);
                    }
                }
            }
            if (marks.isEmpty()) foxfire.remove(uuid);
        }
    }

    private void releaseCarried(UUID ownerId) {
        Entity carried = carriedEntities.remove(ownerId);
        if (carried != null && !carried.isRemoved()) {
            carried.setNoGravity(false);
        }
    }

    private void clearFoxfire(UUID ownerId) {
        if (ownerId != null) foxfire.remove(ownerId);
    }

    private void releaseCarriedVictim(ServerPlayerEntity victim) {
        UUID victimId = victim.getUuid();
        Iterator<Map.Entry<UUID, Entity>> it = carriedEntities.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Entity> entry = it.next();
            Entity carried = entry.getValue();
            if (carried == victim || (carried != null && carried.getUuid().equals(victimId))) {
                it.remove();
                victim.setNoGravity(false);
            }
        }
    }

    @Override
    public void onAnyPlayerDisconnect(ServerPlayerEntity player) {
        releaseCarriedVictim(player);
        releaseCarried(player.getUuid());
    }

    @Override
    public void onAnyPlayerJoin(ServerPlayerEntity player) {
        UUID playerId = player.getUuid();
        boolean carried = carriedEntities.containsValue(player);
        if (!carried) {
            for (Entity e : carriedEntities.values()) {
                if (e != null && e.getUuid().equals(playerId)) {
                    carried = true;
                    break;
                }
            }
        }
        if (!carried && player.hasNoGravity()) {
            player.setNoGravity(false);
        }
    }

    @Override
    public void onGrimoireSuspend(ServerPlayerEntity player) {
        endTransform(player, false);
        releaseCarried(player.getUuid());
        clearFoxfire(player.getUuid());
    }

    @Override
    public void onDisconnect(ServerPlayerEntity player) {
        endTransform(player, false);
        releaseCarried(player.getUuid());
        clearFoxfire(player.getUuid());
    }

    @Override
    public void onDeath(ServerPlayerEntity player) {
        endTransform(player, false);
        releaseCarried(player.getUuid());
        clearFoxfire(player.getUuid());
    }

    @Override
    public void onServerStopping(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (transformed.containsKey(p.getUuid())) endTransform(p, false);
        }
        for (FoxForm f : transformed.values()) {
            if (f.avatar != null && !f.avatar.isRemoved()) f.avatar.discard();
        }
        for (Entity e : carriedEntities.values()) {
            if (e != null && !e.isRemoved()) e.setNoGravity(false);
        }
        transformed.clear();
        carriedEntities.clear();
        foxfire.clear();
    }

    @Override
    public void onServerStopped(MinecraftServer server) {
        transformed.clear();
        carriedEntities.clear();
        foxfire.clear();
    }

    @Override
    public void onRemove(ServerPlayerEntity player) {
        endTransform(player, false);
        releaseCarried(player.getUuid());
        clearFoxfire(player.getUuid());
    }
}
