package com.yppowers.power.firegod;

import com.yppowers.config.YPConfig;
import com.yppowers.system.CombatUtil;
import com.yppowers.system.GraceSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.WitherSkullEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Clean custom Wither Skull projectile fired during Fire God's Wither Ascendance Awakening.
 * Respects alliances, Grace period, and attributed indirectMagic damage without terrain griefing.
 */
public final class WitherAscendanceSkullEntity extends WitherSkullEntity {
    public WitherAscendanceSkullEntity(World world, LivingEntity owner, Vec3d velocity) {
        super(world, owner, velocity);
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        if (!(this.getEntityWorld() instanceof ServerWorld world)) return;
        if (world.getServer() == null || GraceSystem.isActive(world.getServer())) {
            this.discard();
            return;
        }
        Entity owner = this.getOwner();
        if (!(owner instanceof ServerPlayerEntity sp) || !sp.isAlive()) {
            this.discard();
            return;
        }
        Entity hit = entityHitResult.getEntity();
        if (!CombatUtil.canHarm(sp, hit)) {
            this.discard();
            return;
        }
        float damage = (float) YPConfig.get().awakenings.witherSkullDamage;
        if (hit instanceof LivingEntity living) {
            living.damage(world, world.getDamageSources().indirectMagic(this, sp), damage);
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 100, 1));
            living.setOnFireFor(5);
        }
        detonate(world, sp, hit);
    }

    @Override
    protected void onCollision(HitResult hitResult) {
        if (!(this.getEntityWorld() instanceof ServerWorld world)) {
            super.onCollision(hitResult);
            return;
        }
        if (hitResult.getType() == HitResult.Type.ENTITY) {
            onEntityHit((EntityHitResult) hitResult);
            return;
        }
        if (world.getServer() == null || GraceSystem.isActive(world.getServer())
                || !(this.getOwner() instanceof ServerPlayerEntity sp) || !sp.isAlive()) {
            this.discard();
            return;
        }
        detonate(world, sp, null);
    }

    private void detonate(ServerWorld world, ServerPlayerEntity sp, Entity directHit) {
        if (this.isRemoved()) return;
        Vec3d pos = this.getEntityPos();
        float splashDamage = (float) (YPConfig.get().awakenings.witherSkullDamage * 0.65);
        Box area = this.getBoundingBox().expand(3.5);
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            if (target == directHit || !CombatUtil.canHarm(sp, target)) continue;
            if (target.getEntityPos().distanceTo(pos) > 3.5) continue;
            target.damage(world, world.getDamageSources().indirectMagic(this, sp), splashDamage);
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 60, 0));
        }
        VfxSystem.burst(world, ParticleTypes.SOUL_FIRE_FLAME, pos, 16, 0.7, 0.08);
        VfxSystem.burst(world, ParticleTypes.EXPLOSION, pos, 2, 0.3, 0.0);
        VfxSystem.playSound(world, pos, SoundEvents.ENTITY_WITHER_BREAK_BLOCK, SoundCategory.PLAYERS, 0.9f, 1.1f);
        this.discard();
    }
}
