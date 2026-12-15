package com.yppowers.mixin;

import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.FurnaceFuelSlot;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FurnaceFuelSlot.class)
public abstract class FurnaceFuelSlotMixin {
    @Inject(method = "canInsert", at = @At("HEAD"), cancellable = true)
    private void yppowers$blockArtifactStorage(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Inventory inv = ((Slot) (Object) this).inventory;
        if (com.yppowers.system.SlotStorageGuard.blocked(stack, inv, true)) {
            cir.setReturnValue(false);
        }
    }
}
