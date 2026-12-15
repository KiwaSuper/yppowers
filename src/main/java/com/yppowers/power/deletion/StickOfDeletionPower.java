package com.yppowers.power.deletion;

import com.yppowers.config.PowerConfigs;
import com.yppowers.config.YPConfig;
import com.yppowers.core.AbilitySlot;
import com.yppowers.core.AbilitySpec;
import com.yppowers.core.Power;
import com.yppowers.core.PowerId;
import com.yppowers.mixin.EntityVelocityAccessor;
import com.yppowers.progression.AwakeningSystem;
import com.yppowers.progression.RitualSystem;
import com.yppowers.system.CombatUtil;
import com.yppowers.system.CooldownSystem;
import com.yppowers.system.GraceSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.item.Items;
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
import java.util.UUID;

/**
 * Stick of Deletion: hitting with a stick launches enemies across the map and punishes wall impacts,
 * plus Position Swap (X) exchanging places with a looked-at target.
 */
public final class StickOfDeletionPower extends Power {
    private static final String CD_LAUNCH = "deletion_launch";
    private static final String CD_SWAP = "deletion_swap";
    private final Map<UUID, Map<UUID, Integer>> launchedTargets = new HashMap<>();

    @Override
    public PowerId id() {
        return PowerId.DELETION;
    }

    @Override
    public boolean hasPassiveAwakening() {
        return true;
    }

    @Override
    public List<AbilitySpec> hudAbilities(ServerPlayerEntity player) {
        return List.of(
                AbilitySpec.active(AbilitySlot.PRIMARY, "Position Swap", CD_SWAP)
        );
    }

    @Override
    public String hudStatusChip(ServerPlayerEntity player) {
        return "Hit with Stick";
    }

    @Override
    public boolean supportsSlot(ServerPlayerEntity player, AbilitySlot slot) {
        return slot == AbilitySlot.PRIMARY;
    }

    @Override
    public boolean canActivate(ServerPlayerEntity player, AbilitySlot slot) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null || slot != AbilitySlot.PRIMARY) return false;
        if (!CooldownSystem.get(server).checkReady(player, CD_SWAP, "Position Swap")) return false;
        if (findSwapTarget(player) == null) {
            player.sendMessage(Text.literal("No valid target in sight to swap with.").formatted(Formatting.YELLOW), true);
            return false;
        }
        return true;
    }

    @Override
    public void activate(ServerPlayerEntity player, AbilitySlot slot) {
        if (slot == AbilitySlot.PRIMARY) {
            performSwap(player);
        }
    }

    private LivingEntity findSwapTarget(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world)) return null;
        Vec3d eye = player.getEyePos();
        Vec3d look = CombatUtil.safeLook(player);
        double range = 32.0;
        Box search = player.getBoundingBox().stretch(look.multiply(range)).expand(1.6);

        LivingEntity best = null;
        double bestDistSq = range * range;
        for (LivingEntity cand : world.getEntitiesByClass(LivingEntity.class, search,
                e -> CombatUtil.canHarm(player, e)
                        && !(e instanceof EnderDragonEntity)
                        && !(e instanceof WitherEntity)
                        && !(e instanceof WardenEntity))) {
            Vec3d delta = cand.getBoundingBox().getCenter().subtract(eye);
            double d = delta.length();
            if (d < 0.5 || d > range || look.dotProduct(delta.normalize()) < 0.90) continue;
            if (!player.canSee(cand)) continue;
            if (d * d < bestDistSq) {
                bestDistSq = d * d;
                best = cand;
            }
        }
        return best;
    }

    private void performSwap(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        LivingEntity best = findSwapTarget(player);
        if (best == null) {
            player.sendMessage(Text.literal("No valid target in sight to swap with.").formatted(Formatting.YELLOW), true);
            return;
        }

        Vec3d pPos = player.getEntityPos();
        Vec3d tPos = best.getEntityPos();
        player.stopRiding();
        best.stopRiding();
        player.fallDistance = 0.0f;
        best.fallDistance = 0.0f;
        player.requestTeleport(tPos.x, tPos.y, tPos.z);
        best.requestTeleport(pPos.x, pPos.y, pPos.z);
        RitualSystem.tagEntityCredit(player, PowerId.DELETION, "deletion_kills", best, 140);

        boolean awakened = AwakeningSystem.isAwakened(world.getServer(), player.getUuid(), PowerId.DELETION);
        CooldownSystem.get(world.getServer()).set(player.getUuid(), CD_SWAP, awakened ? 100 : 160);
        VfxSystem.beam(world, ParticleTypes.PORTAL, pPos.add(0, 1.0, 0), tPos.add(0, 1.0, 0), 22);
        VfxSystem.playSound(world, tPos, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.2f);
        player.sendMessage(Text.literal("Swapped positions with " + best.getName().getString() + "!").formatted(Formatting.RED), true);
    }

    @Override
    public void onAttack(ServerPlayerEntity attacker, Entity target) {
        if (!attacker.getMainHandStack().isOf(Items.STICK)) return;
        if (!(target instanceof LivingEntity) || !CombatUtil.canHarm(attacker, target)) return;
        MinecraftServer server = attacker.getEntityWorld().getServer();
        if (server == null) return;
        if (com.yppowers.system.EnergySystem.get(server).isBleeding(attacker.getUuid())) return;

        CooldownSystem cds = CooldownSystem.get(server);
        if (cds.isOnCooldown(attacker.getUuid(), CD_LAUNCH)) return;

        PowerConfigs.StickOfDeletion cfg = YPConfig.get().powers.stickOfDeletion;
        Vec3d dir = target.getEntityPos().subtract(attacker.getEntityPos());
        dir = dir.lengthSquared() < 1.0e-6 ? CombatUtil.safeLook(attacker) : dir.normalize();

        double strength = Math.max(1.0, cfg.launchVelocity * 2.8);
        Vec3d launch = new Vec3d(dir.x * strength, Math.max(1.5, dir.y * strength), dir.z * strength);
        target.setVelocity(launch);
        ((EntityVelocityAccessor) target).invokeYppowersScheduleVelocityUpdate();
        RitualSystem.tagEntityCredit(attacker, PowerId.DELETION, "deletion_kills", target, 140);

        if (target.getEntityWorld() instanceof ServerWorld world) {
            VfxSystem.playSound(world, target.getEntityPos(), SoundEvents.ENTITY_IRON_GOLEM_ATTACK, SoundCategory.PLAYERS, 1.0f, 1.0f);
            VfxSystem.burst(world, ParticleTypes.EXPLOSION, target.getEntityPos().add(0, 1.0, 0), 5, 0.5, 0.0);
            VfxSystem.beam(world, ParticleTypes.END_ROD, attacker.getEntityPos().add(0, 1.0, 0), target.getEntityPos().add(0, 1.0, 0), 16);
        }

        launchedTargets.computeIfAbsent(attacker.getUuid(), ignored -> new HashMap<>()).put(target.getUuid(), 0);
        boolean awakened = AwakeningSystem.isAwakened(server, attacker.getUuid(), PowerId.DELETION);
        int cd = awakened ? (int) Math.round(cfg.cooldownTicks * 0.7) : cfg.cooldownTicks;
        if (cd > 0) {
            cds.set(attacker.getUuid(), CD_LAUNCH, cd);
            attacker.getItemCooldownManager().set(Items.STICK.getDefaultStack(), cd);
        }
    }

    @Override
    public void onPlayerTick(ServerPlayerEntity player) {
        if (!player.isAlive() || player.isSpectator()) return;
        Map<UUID, Integer> tracked = launchedTargets.get(player.getUuid());
        if (tracked == null || tracked.isEmpty()) return;
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;

        boolean awakened = AwakeningSystem.isAwakened(world.getServer(), player.getUuid(), PowerId.DELETION);
        float impactDmg = (float) (YPConfig.get().powers.stickOfDeletion.wallImpactDamage * (awakened ? 1.35 : 1.0));
        Iterator<Map.Entry<UUID, Integer>> it = tracked.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> entry = it.next();
            Entity target = world.getEntity(entry.getKey());
            if (target == null || target.isRemoved() || !target.isAlive()) {
                it.remove();
                continue;
            }
            if (GraceSystem.isActive(world.getServer()) || !CombatUtil.canHarm(player, target)) {
                it.remove();
                continue;
            }
            int elapsed = entry.getValue();
            if (elapsed >= 2 && target.horizontalCollision) {
                target.damage(world, world.getDamageSources().indirectMagic(player, player), impactDmg);
                VfxSystem.flash(world, target.getEntityPos().add(0, 1.0, 0));
                VfxSystem.playSound(world, target.getEntityPos(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.BLOCKS, 1.0f, 1.0f);
                it.remove();
                continue;
            }
            int next = elapsed + 1;
            if (next > 60) it.remove();
            else entry.setValue(next);
        }
        if (tracked.isEmpty()) launchedTargets.remove(player.getUuid());
    }

    @Override
    public void onDisconnect(ServerPlayerEntity player) {
        launchedTargets.remove(player.getUuid());
    }

    @Override
    public void onDeath(ServerPlayerEntity player) {
        launchedTargets.remove(player.getUuid());
    }

    @Override
    public void onRemove(ServerPlayerEntity player) {
        launchedTargets.remove(player.getUuid());
    }

    @Override
    public void onServerStopped(MinecraftServer server) {
        launchedTargets.clear();
    }
}
