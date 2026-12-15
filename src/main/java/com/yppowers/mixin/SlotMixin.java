package com.yppowers.mixin;

import com.yppowers.item.ItemMarkerUtil;
import com.yppowers.system.SlotStorageGuard;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.FurnaceFuelSlot;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Slot.class)
public abstract class SlotMixin {
    @Shadow @Final public Inventory inventory;

    @Inject(method = "canInsert", at = @At("HEAD"), cancellable = true)
    private void yppowers$blockArtifactStorage(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        boolean isFuelSlot = (Object) this instanceof FurnaceFuelSlot;
        if (SlotStorageGuard.blocked(stack, this.inventory, isFuelSlot)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "setStackNoCallbacks", at = @At("TAIL"))
    private void yppowers$recordPlacedEmber(ItemStack stack, CallbackInfo ci) {
        if (!((Object) this instanceof FurnaceFuelSlot)) return;
        if (!(this.inventory instanceof AbstractFurnaceBlockEntity furnace)) return;
        ItemStack placed = ((Slot) (Object) this).getStack();
        if (!placed.isEmpty() && ItemMarkerUtil.hasFlag(placed, "YPInfiniteFuel")) {
            com.yppowers.power.firegod.FireGodPower.recordFurnaceEmber(placed, furnace);
        }
    }
}
