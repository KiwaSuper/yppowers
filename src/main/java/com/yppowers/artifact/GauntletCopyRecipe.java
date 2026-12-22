package com.yppowers.artifact;

import com.yppowers.core.PowerId;
import net.minecraft.item.Item;
import java.util.List;

/**
 * The four ritual items and the poem hint required to earn the right to copy a
 * given power with the Gauntlet of Darkness. The poem is deliberately oblique --
 * it hints at the items without naming them, so the bearer must piece the
 * ritual together themselves.
 */
public record GauntletCopyRecipe(
        PowerId power,
        List<Item> items,
        List<String> poem
) {
    public int itemCount() {
        return items == null ? 0 : items.size();
    }
}
