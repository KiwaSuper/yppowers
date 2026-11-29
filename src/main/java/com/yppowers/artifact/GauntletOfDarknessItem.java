package com.yppowers.artifact;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Gauntlet of Darkness world artifact item.
 * Cannot be nested inside bundles or shulker boxes.
 */
public final class GauntletOfDarknessItem extends Item {
    public GauntletOfDarknessItem(Settings settings) {
        super(settings);
    }

    @Override
    public boolean canBeNested() {
        return false;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }
}
