package com.yppowers.item;

import com.yppowers.YPPowersMod;
import com.yppowers.artifact.GauntletOfDarknessItem;
import com.yppowers.artifact.GrimoireOfLightItem;
import net.minecraft.item.BowItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

/** Custom items and World Artifacts added by YP Powers. */
public final class YPItems {
    public static final Identifier WEB_SLINGERS_ID = Identifier.of(YPPowersMod.MOD_ID, "web_slingers");
    public static final Item WEB_SLINGERS = Registry.register(
            Registries.ITEM,
            WEB_SLINGERS_ID,
            new Item(new Item.Settings()
                    .registryKey(RegistryKey.of(RegistryKeys.ITEM, WEB_SLINGERS_ID))
                    .maxCount(1))
    );

    public static final Identifier GRIMOIRE_OF_LIGHT_ID = Identifier.of(YPPowersMod.MOD_ID, "grimoire_of_light");
    public static final Item GRIMOIRE_OF_LIGHT = Registry.register(
            Registries.ITEM,
            GRIMOIRE_OF_LIGHT_ID,
            new GrimoireOfLightItem(new Item.Settings()
                    .registryKey(RegistryKey.of(RegistryKeys.ITEM, GRIMOIRE_OF_LIGHT_ID))
                    .maxCount(1)
                    .fireproof()
                    .rarity(Rarity.EPIC))
    );

    public static final Identifier GAUNTLET_OF_DARKNESS_ID = Identifier.of(YPPowersMod.MOD_ID, "gauntlet_of_darkness");
    public static final Item GAUNTLET_OF_DARKNESS = Registry.register(
            Registries.ITEM,
            GAUNTLET_OF_DARKNESS_ID,
            new GauntletOfDarknessItem(new Item.Settings()
                    .registryKey(RegistryKey.of(RegistryKeys.ITEM, GAUNTLET_OF_DARKNESS_ID))
                    .maxCount(1)
                    .fireproof()
                    .rarity(Rarity.EPIC))
    );

    public static final Identifier DUSKFALL_BOW_ID = Identifier.of(YPPowersMod.MOD_ID, "duskfall_bow");
    public static final Item DUSKFALL_BOW = Registry.register(
            Registries.ITEM,
            DUSKFALL_BOW_ID,
            new BowItem(new Item.Settings()
                    .registryKey(RegistryKey.of(RegistryKeys.ITEM, DUSKFALL_BOW_ID))
                    .maxCount(1)
                    .fireproof()
                    .rarity(Rarity.RARE))
    );

    private YPItems() {}

    public static void initialize() {
        // Trigger static registration during mod initialization.
    }
}
