package com.yppowers.artifact;

import com.yppowers.core.PowerId;
import net.minecraft.item.Items;
import net.minecraft.item.Item;
import java.util.List;
import java.util.Map;

/**
 * Registry of Gauntlet of Darkness power-copy rituals. Each power demands four
 * thematic ritual items; the bearer must find them all, then slay the target
 * while carrying them, before the Gauntlet will let them copy that power.
 * <p>
 * The poems are deliberately obscure -- the Gauntlet whispers hints without
 * naming anything plainly. The bearer must piece the ritual together, or never
 * steal the power at all.
 */
public final class GauntletCopyRecipes {
    private GauntletCopyRecipes() {}

    public static final Map<PowerId, GauntletCopyRecipe> RECIPES = java.util.Map.ofEntries(
        java.util.Map.entry(PowerId.DIVINITY, new GauntletCopyRecipe(
                PowerId.DIVINITY,
                List.of(Items.GOLDEN_APPLE, Items.TOTEM_OF_UNDYING, Items.SHIELD, Items.BEACON),
                List.of(
                        "A fruit gilded in deceit that holds back the end,",
                        "An effigy that breathes when the body fails,",
                        "Wood bound in iron to turn the killer's edge,",
                        "A column of radiance that gathers the faithful."
                )
        )),
        java.util.Map.entry(PowerId.GOAT, new GauntletCopyRecipe(
                PowerId.GOAT,
                List.of(Items.RABBIT_FOOT, Items.SUGAR, Items.POTION, Items.ELYTRA),
                List.of(
                        "A lucky limb shed by a creature that flees all pursuers,",
                        "White crystals that set the veins alight,",
                        "Glass that carries a fleeting gale upon the tongue,",
                        "And leather stretched over the bones of the sky."
                )
        )),
        java.util.Map.entry(PowerId.TIME_WARPER, new GauntletCopyRecipe(
                PowerId.TIME_WARPER,
                List.of(Items.CHORUS_FRUIT, Items.END_ROD, Items.GLISTERING_MELON_SLICE, Items.ENDER_EYE),
                List.of(
                        "Flesh that snaps you back to the moment you left,",
                        "A rod of distant light that marks the turning hour,",
                        "A melon wrapped in gilded time's own sheen,",
                        "An eye that stares through the world's fragile skin."
                )
        )),
        java.util.Map.entry(PowerId.GAMBIT, new GauntletCopyRecipe(
                PowerId.GAMBIT,
                List.of(Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.OBSIDIAN, Items.END_ROD),
                List.of(
                        "A pearl of the end to step between breaths,",
                        "Flesh that drags you back to where you fell,",
                        "Black glass that swallows gateways whole,",
                        "A rod of distant light to mark the in-between."
                )
        )),
        java.util.Map.entry(PowerId.PUNCH, new GauntletCopyRecipe(
                PowerId.PUNCH,
                List.of(Items.DIAMOND, Items.IRON_BLOCK, Items.ANVIL, Items.NETHERITE_INGOT),
                List.of(
                        "Stone of the deep, cold as a forgotten grave,",
                        "A block of iron drawn from the furnace's last breath,",
                        "A block where metal is shaped and then undone,",
                        "And scrap of ancient ore, tempered in hellfire."
                )
        )),
        java.util.Map.entry(PowerId.POSEIDON, new GauntletCopyRecipe(
                PowerId.POSEIDON,
                List.of(Items.PRISMARINE_SHARD, Items.HEART_OF_THE_SEA, Items.NAUTILUS_SHELL, Items.WATER_BUCKET),
                List.of(
                        "Shards of a palace drowned beneath the waves,",
                        "A jewel that beats with a pulse not its own,",
                        "A spiral shell that sings a drowned sailor's song,",
                        "A pail that holds the ocean's own breath."
                )
        )),
        java.util.Map.entry(PowerId.SHADOW_ARCHER, new GauntletCopyRecipe(
                PowerId.SHADOW_ARCHER,
                List.of(Items.BOW, Items.ARROW, Items.SPECTRAL_ARROW, Items.TIPPED_ARROW),
                List.of(
                        "A bow of night that never tires its string,",
                        "A shaft of feather and flint that seeks the heart,",
                        "An arrow wreathed in cold, dead light,",
                        "And venom kissed upon the arrowhead."
                )
        )),
        java.util.Map.entry(PowerId.BOOTS_SKY, new GauntletCopyRecipe(
                PowerId.BOOTS_SKY,
                List.of(Items.ELYTRA, Items.FEATHER, Items.FIREWORK_ROCKET, Items.PHANTOM_MEMBRANE),
                List.of(
                        "Membrane torn from the end for the endless glide,",
                        "A down soft as a bird's final breath,",
                        "A paper tube that carries you through the clouds,",
                        "And skin from a thing that haunts the waking dark."
                )
        )),
        java.util.Map.entry(PowerId.DELETION, new GauntletCopyRecipe(
                PowerId.DELETION,
                List.of(Items.STICK, Items.FLINT_AND_STEEL, Items.TNT, Items.ANVIL),
                List.of(
                        "A bare branch, the smallest of grudges,",
                        "A spark that sets the whole world to flame,",
                        "A block of hunger that devours the earth,",
                        "And an anvil that unravels what was forged."
                )
        )),
        java.util.Map.entry(PowerId.FIRE_GOD, new GauntletCopyRecipe(
                PowerId.FIRE_GOD,
                List.of(Items.BLAZE_ROD, Items.MAGMA_CREAM, Items.FIRE_CHARGE, Items.NETHERRACK),
                List.of(
                        "A rod of flame torn from the furnace's heart,",
                        "Cream that burns with the heat of a buried sun,",
                        "A flask of fire to hurl at your enemies,",
                        "And stone that burns without ever ash."
                )
        )),
        java.util.Map.entry(PowerId.ICE_EMPEROR, new GauntletCopyRecipe(
                PowerId.ICE_EMPEROR,
                List.of(Items.PACKED_ICE, Items.BLUE_ICE, Items.SNOWBALL, Items.ICE),
                List.of(
                        "Ice pressed hard as stone, colder than a tomb,",
                        "Ice deeper still, blue as the lightless deep,",
                        "A ball of winter to blind and to numb,",
                        "And frozen water that cracks beneath a footstep."
                )
        )),
        java.util.Map.entry(PowerId.THOR, new GauntletCopyRecipe(
                PowerId.THOR,
                List.of(Items.LIGHTNING_ROD, Items.COPPER_INGOT, Items.ENCHANTED_BOOK, Items.TRIDENT),
                List.of(
                        "A rod of red-gold that invites the storm's wrath,",
                        "An ingot drawn from the earth's own veins,",
                        "Pages that whisper the voice of lightning,",
                        "And a forked spear that drowns the world in thunder."
                )
        )),
        java.util.Map.entry(PowerId.FALLOUT_WARRIOR, new GauntletCopyRecipe(
                PowerId.FALLOUT_WARRIOR,
                List.of(Items.ROTTEN_FLESH, Items.SPIDER_EYE, Items.GUNPOWDER, Items.PHANTOM_MEMBRANE),
                List.of(
                        "Meat that walks after the soul has departed,",
                        "An eye that spins with toxin and malice,",
                        "Grey dust that tears the world asunder,",
                        "And membrane that drifts on the winds of the dead."
                )
        )),
        java.util.Map.entry(PowerId.SPIDEY, new GauntletCopyRecipe(
                PowerId.SPIDEY,
                List.of(Items.STRING, Items.COBWEB, Items.SPIDER_EYE, Items.FERMENTED_SPIDER_EYE),
                List.of(
                        "Silk spun by eight-legged hunters in the dark,",
                        "A gossamer net to snare the unwary,",
                        "An eye that gleams with ancient venom,",
                        "And a draught that perverts the spider's own gift."
                )
        )),
        java.util.Map.entry(PowerId.SPIRIT_CHANNELER, new GauntletCopyRecipe(
                PowerId.SPIRIT_CHANNELER,
                List.of(Items.BONE, Items.TOTEM_OF_UNDYING, Items.SOUL_SAND, Items.GHAST_TEAR),
                List.of(
                        "Bone of the departed to bind a spirit fast,",
                        "An effigy that calls the dead back home,",
                        "Dust that holds the breaths of the lost,",
                        "And a droplet wept from a wailing eye."
                )
        )),
        java.util.Map.entry(PowerId.ILLUSIONIST, new GauntletCopyRecipe(
                PowerId.ILLUSIONIST,
                List.of(Items.PURPLE_DYE, Items.END_STONE, Items.CHORUS_FRUIT, Items.INK_SAC),
                List.of(
                        "Violet dye drawn from a creature of the depths,",
                        "Stone from where reality frays at the edges,",
                        "Flesh that slips between one place and another,",
                        "And ink as black as a deceiver's tongue."
                )
        )),
        java.util.Map.entry(PowerId.KITSUNE, new GauntletCopyRecipe(
                PowerId.KITSUNE,
                List.of(Items.SWEET_BERRIES, Items.GLOW_BERRIES, Items.APPLE, Items.RABBIT),
                List.of(
                        "Red fruit sweet as a trickster's first promise,",
                        "Berries that burn with a cold inner light,",
                        "A simple fruit offered in false friendship,",
                        "And a hare swift as the fox's own dance."
                )
        ))
    );

    public static GauntletCopyRecipe get(PowerId power) {
        return RECIPES.get(power);
    }
}
