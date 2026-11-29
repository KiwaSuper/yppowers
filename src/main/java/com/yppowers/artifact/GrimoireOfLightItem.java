package com.yppowers.artifact;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Grimoire of Light world artifact item.
 * Cannot be nested inside bundles or shulker boxes.
 */
public final class GrimoireOfLightItem extends Item {
    public GrimoireOfLightItem(Settings settings) {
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
