package com.yppowers.mixin;

import com.yppowers.artifact.ArtifactSpawnSystem;
import com.yppowers.system.SoulboundItemSystem;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Prevents hiding World Artifacts or soulbound power items inside Bundles via all GUI and Builder paths. */
@Mixin(BundleContentsComponent.class)
public abstract class BundleItemMixin {
    @Inject(method = "canBeBundled", at = @At("HEAD"), cancellable = true)
    private static void yppowers$blockForbiddenBundleItems(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack != null && !stack.isEmpty()
                && (ArtifactSpawnSystem.isArtifact(stack) || SoulboundItemSystem.isSoulbound(stack))) {
            cir.setReturnValue(false);
        }
    }
}
