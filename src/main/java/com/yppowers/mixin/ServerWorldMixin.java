package com.yppowers.mixin;

import com.yppowers.core.Power;
import com.yppowers.core.PowerRegistry;
import com.yppowers.system.FreezeSystem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerWorld.class)
public abstract class ServerWorldMixin {
    @Inject(method = "spawnEntity", at = @At("HEAD"), cancellable = true)
    private void yppowers$onSpawnEntity(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof PersistentProjectileEntity arrow) {
            ServerWorld world = (ServerWorld) (Object) this;
            for (Power power : PowerRegistry.all()) {
                if (!power.onArrowSpawned(world, arrow)) {
                    cir.setReturnValue(false);
                    return;
                }
            }
        }
    }

    @Redirect(method = "tickEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;tick()V"))
    private void yppowers$freezeEntityTick(Entity entity) {
        if (!(entity instanceof net.minecraft.server.network.ServerPlayerEntity) && FreezeSystem.isMovementLocked(entity)) {
            if (entity instanceof LivingEntity living && !FreezeSystem.shouldResetHurtInvulnerability(living)) {
                if (living.timeUntilRegen > 0) living.timeUntilRegen--;
                if (living.hurtTime > 0) living.hurtTime--;
            }
            return;
        }
        entity.tick();
    }
}
