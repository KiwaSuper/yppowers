package com.yppowers.system;

import com.yppowers.artifact.ArtifactSpawnSystem;
import com.yppowers.item.ItemMarkerUtil;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;

/** Shared guard for slot types that override {@code canInsert} without calling super. */
public final class SlotStorageGuard {
    private SlotStorageGuard() {}

    public static boolean blocked(ItemStack stack, Inventory inventory, boolean allowInfiniteFuel) {
        if (ArtifactSpawnSystem.isArtifact(stack) && !ArtifactSpawnSystem.isAllowedStorageInventory(inventory)) {
            return true;
        }
        if (SoulboundItemSystem.isSoulbound(stack) && !ArtifactSpawnSystem.isAllowedStorageInventory(inventory)) {
            return !(allowInfiniteFuel && ItemMarkerUtil.hasFlag(stack, "YPInfiniteFuel")
                    && inventory instanceof AbstractFurnaceBlockEntity);
        }
        return false;
    }
}
