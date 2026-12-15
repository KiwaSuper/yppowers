package com.yppowers.mixin;

import com.yppowers.artifact.ArtifactSpawnSystem;
import com.yppowers.item.ItemMarkerUtil;
import com.yppowers.system.SoulboundItemSystem;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HopperBlockEntity.class)
public abstract class HopperBlockEntityMixin {
    @Inject(method = "extract(Lnet/minecraft/inventory/Inventory;Lnet/minecraft/entity/ItemEntity;)Z", at = @At("HEAD"), cancellable = true)
    private static void yppowers$blockHopperExtractEntity(Inventory inventory, ItemEntity itemEntity, CallbackInfoReturnable<Boolean> cir) {
        if (itemEntity != null && (ArtifactSpawnSystem.isArtifact(itemEntity.getStack())
                || SoulboundItemSystem.isSoulbound(itemEntity.getStack())
                || yppowers$isTimeShard(itemEntity.getStack()))) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canInsert", at = @At("HEAD"), cancellable = true)
    private static void yppowers$blockHopperInsert(Inventory inventory, ItemStack stack, int slot, Direction side, CallbackInfoReturnable<Boolean> cir) {
        if (yppowers$isTimeShard(stack)) {
            cir.setReturnValue(false);
            return;
        }
        if ((ArtifactSpawnSystem.isArtifact(stack) || SoulboundItemSystem.isSoulbound(stack))
                && !ArtifactSpawnSystem.isAllowedStorageInventory(inventory)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canExtract", at = @At("HEAD"), cancellable = true)
    private static void yppowers$blockHopperExtractSlot(Inventory hopperInventory, Inventory fromInventory, ItemStack stack, int slot, Direction side,
                                                        CallbackInfoReturnable<Boolean> cir) {
        if (ArtifactSpawnSystem.isArtifact(stack) || SoulboundItemSystem.isSoulbound(stack)
                || yppowers$isTimeShard(stack)) {
            cir.setReturnValue(false);
        }
    }

    private static boolean yppowers$isTimeShard(ItemStack stack) {
        return ItemMarkerUtil.hasFlag(stack, "YPTimeShard") || ItemMarkerUtil.hasFlag(stack, "YPGoldenTimeShard");
    }
}
