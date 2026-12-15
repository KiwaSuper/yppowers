package com.yppowers.mixin;

import com.yppowers.artifact.ArtifactSpawnSystem;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemEntity.class)
public abstract class GrimoireItemEntityMixin {
    @Shadow public abstract ItemStack getStack();
    @Shadow private int itemAge;

    @Inject(method = "tick", at = @At("HEAD"))
    private void yppowers$preventArtifactDespawnAndVoidLoss(CallbackInfo ci) {
        ItemStack stack = this.getStack();
        if (!ArtifactSpawnSystem.isArtifact(stack)) return;
        ItemEntity self = (ItemEntity) (Object) this;
        if (!(self.getEntityWorld() instanceof ServerWorld world)) return;
        if (this.itemAge > 100) this.itemAge = 100;

        if (self.getY() < world.getBottomY() - 16) {
            if (world.getServer() != null && ArtifactSpawnSystem.isCurrentGeneration(world.getServer(), stack)) {
                ArtifactSpawnSystem.scheduleRespawn(world.getServer(), ArtifactSpawnSystem.isGrimoire(stack));
            }
            self.discard();
        }
    }

    @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private void yppowers$protectArtifactItem(ServerWorld world, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (ArtifactSpawnSystem.isArtifact(this.getStack())) {
            cir.setReturnValue(false);
        }
    }
}
