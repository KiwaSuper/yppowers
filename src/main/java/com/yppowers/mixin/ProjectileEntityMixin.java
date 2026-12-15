package com.yppowers.mixin;

import com.yppowers.core.Power;
import com.yppowers.core.PowerRegistry;
import com.yppowers.system.AllianceSystem;
import com.yppowers.system.GraceSystem;
import com.yppowers.system.SummonSystem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ProjectileDeflection;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.entity.projectile.thrown.ExperienceBottleEntity;
import net.minecraft.entity.projectile.thrown.PotionEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(ProjectileEntity.class)
public abstract class ProjectileEntityMixin {
    @Inject(method = "hitOrDeflect", at = @At("HEAD"), cancellable = true)
    private void yppowers$hitOrDeflect(HitResult hitResult, CallbackInfoReturnable<ProjectileDeflection> cir) {
        ProjectileEntity projectile = (ProjectileEntity) (Object) this;
        if (projectile.getEntityWorld().isClient()) return;

        Entity owner = projectile.getOwner();
        Entity target = hitResult.getType() == HitResult.Type.ENTITY ? ((EntityHitResult) hitResult).getEntity() : null;
        MinecraftServer server = projectile.getEntityWorld().getServer();

        if (!yppowers$isUtilityProjectile(projectile)) {
            if (owner instanceof MobEntity shooter && target != null) {
                if (yppowers$isFriendlyMinionShot(server, shooter, target)) {
                    yppowers$cancelProjectileHit(projectile);
                    cir.setReturnValue(ProjectileDeflection.NONE);
                    return;
                }
                if (target instanceof ServerPlayerEntity && server != null
                        && GraceSystem.isActive(server) && SummonSystem.getOwnerUuid(shooter) != null) {
                    yppowers$cancelProjectileHit(projectile);
                    cir.setReturnValue(ProjectileDeflection.NONE);
                    return;
                }
            }

            if (owner instanceof ServerPlayerEntity ownerPlayer && target != null && server != null) {
                if (target instanceof ServerPlayerEntity targetPlayer && ownerPlayer != targetPlayer) {
                    if (GraceSystem.isActive(server)) {
                        GraceSystem.notifyPvpBlocked(ownerPlayer);
                        yppowers$cancelProjectileHit(projectile);
                        cir.setReturnValue(ProjectileDeflection.NONE);
                        return;
                    }
                    if (AllianceSystem.get(server).isAlly(ownerPlayer, targetPlayer)) {
                        yppowers$cancelProjectileHit(projectile);
                        cir.setReturnValue(ProjectileDeflection.NONE);
                        return;
                    }
                } else if (com.yppowers.system.CombatUtil.isFriendlyMinion(ownerPlayer, target)) {
                    yppowers$cancelProjectileHit(projectile);
                    cir.setReturnValue(ProjectileDeflection.NONE);
                    return;
                }
            }
        }

        for (Power power : PowerRegistry.all()) {
            if (power.onProjectileCollision(projectile, hitResult)) {
                cir.setReturnValue(ProjectileDeflection.NONE);
                return;
            }
        }
    }

    @Unique
    private static boolean yppowers$isUtilityProjectile(ProjectileEntity projectile) {
        if (projectile instanceof PotionEntity potion) {
            var contents = potion.getStack().get(net.minecraft.component.DataComponentTypes.POTION_CONTENTS);
            if (contents != null) {
                for (var effect : contents.getEffects()) {
                    if (effect.getEffectType().value().getCategory()
                            == net.minecraft.entity.effect.StatusEffectCategory.HARMFUL) {
                        return false;
                    }
                }
            }
            return true;
        }
        return projectile instanceof EnderPearlEntity
                || projectile instanceof ExperienceBottleEntity
                || projectile instanceof FishingBobberEntity;
    }

    @Unique
    private static void yppowers$cancelProjectileHit(ProjectileEntity projectile) {
        if (projectile instanceof TridentEntity trident) {
            ((TridentEntityAccessor) trident).yppowers$setDealtDamage(true);
            trident.setVelocity(trident.getVelocity().multiply(-0.2, 0.2, -0.2));
            ((EntityVelocityAccessor) trident).invokeYppowersScheduleVelocityUpdate();
            return;
        }
        projectile.discard();
    }

    @Unique
    private static boolean yppowers$isFriendlyMinionShot(MinecraftServer server, MobEntity shooter, Entity target) {
        if (SummonSystem.isRogue(shooter)) return false;
        UUID ownerId = SummonSystem.getOwnerUuid(shooter);
        if (ownerId == null) return false;
        if (target instanceof ServerPlayerEntity player) {
            return server != null ? AllianceSystem.get(server).areAllied(ownerId, player.getUuid())
                    : ownerId.equals(player.getUuid());
        }
        if (target instanceof MobEntity otherMob && !SummonSystem.isRogue(otherMob)) {
            UUID otherOwner = SummonSystem.getOwnerUuid(otherMob);
            if (otherOwner != null) {
                return ownerId.equals(otherOwner)
                        || (server != null && AllianceSystem.get(server).areAllied(ownerId, otherOwner));
            }
        }
        return false;
    }
}
