package com.yppowers.mixin;

import com.yppowers.artifact.ArtifactSpawnSystem;
import com.yppowers.item.ItemMarkerUtil;
import com.yppowers.system.SoulboundItemSystem;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Slot.class)
public abstract class SlotMixin {
    @Shadow @Final public Inventory inventory;

    @Inject(method = "canInsert", at = @At("HEAD"), cancellable = true)
    private void yppowers$blockArtifactStorage(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (ArtifactSpawnSystem.isArtifact(stack) && !ArtifactSpawnSystem.isAllowedStorageInventory(this.inventory)) {
            cir.setReturnValue(false);
            return;
        }
        if (SoulboundItemSystem.isSoulbound(stack) && !ArtifactSpawnSystem.isAllowedStorageInventory(this.inventory)) {
            if (ItemMarkerUtil.hasFlag(stack, "YPInfiniteFuel") && this.inventory instanceof AbstractFurnaceBlockEntity furnace) {
                com.yppowers.power.firegod.FireGodPower.recordFurnaceEmber(stack, furnace);
                return;
            }
            cir.setReturnValue(false);
        }
    }
}
