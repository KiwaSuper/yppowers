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
                        "Gold that cheats the grave, worn close to the heart,",
                        "A totem that pulls the soul back from death's door,",
                        "A board of planks and iron to turn the blade,",
                        "A spire of light that calls the faithful home."
                )
        )),
        java.util.Map.entry(PowerId.GOAT, new GauntletCopyRecipe(
                PowerId.GOAT,
                List.of(Items.RABBIT_FOOT, Items.SUGAR, Items.POTION, Items.ELYTRA),
                List.of(
                        "A hare's foot lucky enough to outrun fate,",
                        "Sweet white crystals that burn the blood like fire,",
                        "A draught in glass that carries you on the wind,",
                        "And leather wings for the endless, empty sky."
                )
        )),
        java.util.Map.entry(PowerId.TIME_WARPER, new GauntletCopyRecipe(
                PowerId.TIME_WARPER,
                List.of(Items.CHORUS_FRUIT, Items.END_ROD, Items.GLISTERING_MELON_SLICE, Items.ENDER_EYE),
                List.of(
                        "A fruit that snaps you back to where you stood,",
                        "A rod of end-light that counts the passing hour,",
                        "A melon wrapped in gilded time,",
                        "An eye that peers through the world's thin skin."
                )
        )),
        java.util.Map.entry(PowerId.GAMBIT, new GauntletCopyRecipe(
                PowerId.GAMBIT,
                List.of(Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.OBSIDIAN, Items.END_ROD),
                List.of(
                        "A pearl of the end to step between breaths,",
                        "A fruit that drags you back to where you fell,",
                        "Black glass that binds a hungry portal's maw,",
                        "A rod of end-light to mark the in-between."
                )
        )),
        java.util.Map.entry(PowerId.PUNCH, new GauntletCopyRecipe(
                PowerId.PUNCH,
                List.of(Items.DIAMOND, Items.IRON_BLOCK, Items.ANVIL, Items.NETHERITE_INGOT),
                List.of(
                        "Stone of the deep, cold and unyielding,",
                        "A block of iron drawn from the furnace's breath,",
                        "A block where metal is shaped and broken,",
                        "And scrap of ancient debris, tempered in fire."
                )
        )),
        java.util.Map.entry(PowerId.POSEIDON, new GauntletCopyRecipe(
                PowerId.POSEIDON,
                List.of(Items.PRISMARINE_SHARD, Items.HEART_OF_THE_SEA, Items.NAUTILUS_SHELL, Items.WATER_BUCKET),
                List.of(
                        "Shards of a drowned palace, green and cold,",
                        "A jewel that beats with the ocean's own pulse,",
                        "Shells that whisper a dead sailor's song,",
                        "A pail that carries the tide itself."
                )
        )),
        java.util.Map.entry(PowerId.SHADOW_ARCHER, new GauntletCopyRecipe(
                PowerId.SHADOW_ARCHER,
                List.of(Items.BOW, Items.ARROW, Items.SPECTRAL_ARROW, Items.TIPPED_ARROW),
                List.of(
                        "A bow of shadow that never grows weary,",
                        "A shaft of fletch and flint to find the mark,",
                        "An arrow that glows with ghostly light,",
                        "And poison kissed upon the arrowhead."
                )
        )),
        java.util.Map.entry(PowerId.BOOTS_SKY, new GauntletCopyRecipe(
                PowerId.BOOTS_SKY,
                List.of(Items.ELYTRA, Items.FEATHER, Items.FIREWORK_ROCKET, Items.PHANTOM_MEMBRANE),
                List.of(
                        "Wings torn from the end for the endless glide,",
                        "A feather light as a bird's last breath,",
                        "A rocket to carry you through the clouds,",
                        "And membrane skin that keeps you aloft."
                )
        )),
        java.util.Map.entry(PowerId.DELETION, new GauntletCopyRecipe(
                PowerId.DELETION,
                List.of(Items.STICK, Items.FLINT_AND_STEEL, Items.TNT, Items.ANVIL),
                List.of(
                        "A bare branch, the smallest of weapons,",
                        "A spark to set the whole world ablaze,",
                        "A block of powder that tears the earth apart,",
                        "And an anvil that undoes what was made."
                )
        )),
        java.util.Map.entry(PowerId.FIRE_GOD, new GauntletCopyRecipe(
                PowerId.FIRE_GOD,
                List.of(Items.BLAZE_ROD, Items.MAGMA_CREAM, Items.FIRE_CHARGE, Items.NETHERRACK),
                List.of(
                        "A rod of fire torn from the furnace's heart,",
                        "Cream that burns with the nether's own heat,",
                        "A charge of flame to hurl at your foes,",
                        "And stone that burns forever in the dark."
                )
        )),
        java.util.Map.entry(PowerId.ICE_EMPEROR, new GauntletCopyRecipe(
                PowerId.ICE_EMPEROR,
                List.of(Items.PACKED_ICE, Items.BLUE_ICE, Items.SNOWBALL, Items.ICE),
                List.of(
                        "Ice packed hard as stone and cold as the grave,",
                        "Ice deeper still, blue as the abyss,",
                        "A ball of snow to blind and to chill,",
                        "And ice that cracks beneath the weight."
                )
        )),
        java.util.Map.entry(PowerId.THOR, new GauntletCopyRecipe(
                PowerId.THOR,
                List.of(Items.LIGHTNING_ROD, Items.COPPER_INGOT, Items.ENCHANTED_BOOK, Items.TRIDENT),
                List.of(
                        "A rod of copper to call the storm down,",
                        "An ingot of red-gold drawn from the earth,",
                        "A book that holds the lightning's own voice,",
                        "And a spear that strikes with thunder's wrath."
                )
        )),
        java.util.Map.entry(PowerId.FALLOUT_WARRIOR, new GauntletCopyRecipe(
                PowerId.FALLOUT_WARRIOR,
                List.of(Items.ROTTEN_FLESH, Items.SPIDER_EYE, Items.GUNPOWDER, Items.PHANTOM_MEMBRANE),
                List.of(
                        "Flesh that walks after the soul has fled,",
                        "An eye that spins with poisoned dreams,",
                        "Powder that tears the world apart,",
                        "And membrane that drifts on dead-air winds."
                )
        )),
        java.util.Map.entry(PowerId.SPIDEY, new GauntletCopyRecipe(
                PowerId.SPIDEY,
                List.of(Items.STRING, Items.COBWEB, Items.SPIDER_EYE, Items.FERMENTED_SPIDER_EYE),
                List.of(
                        "Silk spun by eight-legged hunters in the dark,",
                        "A web to snare the unwary prey,",
                        "An eye that gleams with venomous hate,",
                        "And a brew that twists the spider's gift."
                )
        )),
        java.util.Map.entry(PowerId.SPIRIT_CHANNELER, new GauntletCopyRecipe(
                PowerId.SPIRIT_CHANNELER,
                List.of(Items.BONE, Items.TOTEM_OF_UNDYING, Items.SOUL_SAND, Items.GHAST_TEAR),
                List.of(
                        "Bone of the dead to bind the spirit fast,",
                        "A charm that calls the departed back home,",
                        "Sand that holds the souls of the lost,",
                        "And a tear wept from a ghost's own eye."
                )
        )),
        java.util.Map.entry(PowerId.ILLUSIONIST, new GauntletCopyRecipe(
                PowerId.ILLUSIONIST,
                List.of(Items.PURPLE_DYE, Items.END_STONE, Items.CHORUS_FRUIT, Items.INK_SAC),
                List.of(
                        "Purple as a veil drawn over mortal eyes,",
                        "Stone from the end where reality bends,",
                        "A fruit that slips between one place and the next,",
                        "And ink black as a trickster's lie."
                )
        )),
        java.util.Map.entry(PowerId.KITSUNE, new GauntletCopyRecipe(
                PowerId.KITSUNE,
                List.of(Items.SWEET_BERRIES, Items.GLOW_BERRIES, Items.APPLE, Items.RABBIT),
                List.of(
                        "Red berries sweet as a fox's first kiss,",
                        "Berries that glow in the cavern's dark,",
                        "A simple fruit to share with a friend,",
                        "And a hare swift as the fox's dance."
                )
        ))
    );

    public static GauntletCopyRecipe get(PowerId power) {
        return RECIPES.get(power);
    }
}
