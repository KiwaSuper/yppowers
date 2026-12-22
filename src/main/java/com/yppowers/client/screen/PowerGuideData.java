package com.yppowers.client.screen;

import com.yppowers.core.AbilitySlot;
import com.yppowers.core.PowerId;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Structured in-game reference descriptions for all 17 powers under the compact 3-key + Sneak scheme. */
@Environment(EnvType.CLIENT)
public final class PowerGuideData {
    public record AbilityEntry(AbilitySlot slot, String customTrigger, String name, String description) {
        public static AbilityEntry key(AbilitySlot slot, String name, String desc) {
            return new AbilityEntry(slot, "", name, desc);
        }

        public static AbilityEntry trigger(String trigger, String name, String desc) {
            return new AbilityEntry(null, trigger, name, desc);
        }
    }

    public record PowerEntry(PowerId id, String role, List<String> passives, List<AbilityEntry> abilities) {}

    private static final Map<PowerId, PowerEntry> ENTRIES = new EnumMap<>(PowerId.class);

    static {
        put(PowerId.DIVINITY, "Defensive zone control & team support",
                List.of("Reflects 30% damage (40% Awakened); stores dome damage (up to 14-18 HP) for burst.", "Soulbound Unbreakable shield; Awakened dome +2 radius."),
                List.of(AbilityEntry.key(AbilitySlot.PRIMARY, "Barrier Dome", "Repels enemies/projectiles, heals allies, and releases stored damage on end.")));

        put(PowerId.GOAT, "High-speed mobility, burst Overdrive & Ram Awakening",
                List.of("+5 hearts, 3-block Step Height, Jump Boost, gap-sprint leap, fall protection.", "Ramping sprint speed up to 5.0x with yellow wake; -10% melee dmg."),
                List.of(
                        AbilityEntry.key(AbilitySlot.PRIMARY, "Overdrive", "Speed/jump/damage boost; defers mitigated damage into capped Debt."),
                        AbilityEntry.key(AbilitySlot.PRIMARY_ALT, "Toggle Passives", "Free persistent toggle for all GOAT passive traits."),
                        AbilityEntry.key(AbilitySlot.AWAKENING, "High-Speed Ram", "Passive Awakening: hold max speed (or Overdrive) to ram enemies & smash blocks.")));

        put(PowerId.TIME_WARPER, "Battlefield control, rewinds, clones & Time Domain",
                List.of("Collect Time Shards from mob kills; Golden Shards drop from bosses.", "Clones pause lifespan offline and never drop equipment."),
                List.of(
                        AbilityEntry.key(AbilitySlot.PRIMARY, "Time Stop / Time Clone", "TIME: freeze entities/projectiles. REALITY: summon Time Clone (3 Shards)."),
                        AbilityEntry.key(AbilitySlot.PRIMARY_ALT, "Switch Form", "Cycles TIME and REALITY forms."),
                        AbilityEntry.key(AbilitySlot.SECONDARY, "Rewind / Elite Clone", "TIME: 25s Global Rewind. REALITY: summon Elite Clone (1 Golden Shard)."),
                        AbilityEntry.key(AbilitySlot.SECONDARY_ALT, "Capture / Swap Chunk", "Awakened: captures terrain blocks (dupe-safe), then swaps them back in."),
                        AbilityEntry.key(AbilitySlot.ULTIMATE, "Black Hole", "Summons an item/terrain-charged singularity."),
                        AbilityEntry.key(AbilitySlot.AWAKENING, "Time Domain", "Awakening: warp into your private Time Domain dimension.")));

        put(PowerId.GAMBIT, "Portal mobility, Pocket Domain & Structure Warp",
                List.of("Safe return tracking restores players cleanly on domain end, death, or reconnect."),
                List.of(
                        AbilityEntry.key(AbilitySlot.PRIMARY, "Gateway", "Short-lived End Portal launching you 25-50 blocks forward safely."),
                        AbilityEntry.key(AbilitySlot.SECONDARY, "Pocket Domain", "Pulls nearby players into your 60s boosted arena dimension."),
                        AbilityEntry.key(AbilitySlot.ULTIMATE, "Random Portal", "Spawns a particle portal warping entrants to a random safe spot."),
                        AbilityEntry.key(AbilitySlot.AWAKENING, "Structure Warp", "Awakening: opens a menu to warp to major world structures.")));

        put(PowerId.PUNCH, "Destructive melee, shockwaves & Omni-Punch",
                List.of("Bare-fist hits on the same target stack Momentum (+8% melee per stack, up to 8 stacks for +64%)."),
                List.of(
                        AbilityEntry.key(AbilitySlot.PRIMARY, "Serious Punch", "3-way tunneling shockwave fan + stun + Strength III."),
                        AbilityEntry.key(AbilitySlot.SECONDARY, "HELLDIVE", "Aerial crater slam with no fall damage."),
                        AbilityEntry.key(AbilitySlot.AWAKENING, "Omni-Punch", "Awakening (confirm F6): carves a massive corridor ahead with heavy damage.")));

        put(PowerId.POSEIDON, "Water dominance, Tsunami & Ocean Sink",
                List.of("In water: Water Breathing, Dolphin's Grace, Regen, Haste/Res/Str, +20% dmg, no hunger.", "On land: -10% speed and Weakness. Soulbound Unbreakable Trident."),
                List.of(
                        AbilityEntry.key(AbilitySlot.PRIMARY, "Trident Mode", "Switches Trident between Riptide III and Loyalty III + Channeling."),
                        AbilityEntry.key(AbilitySlot.SECONDARY, "Tsunami", "Unleashes an expanding water wave damaging & stunning enemies."),
                        AbilityEntry.key(AbilitySlot.AWAKENING, "Ocean Sink", "Awakening (confirm UI): strips loaded Overworld terrain toward sea level.")));

        put(PowerId.SHADOW_ARCHER, "Duskfall bow, special arrows, mob morphing & Dominion",
                List.of("Soulbound Unbreakable Duskfall bow; unlock special arrows & mob morphs.", "Passive Awakening (Mob Dominion): recruits up to 16 nearby non-boss mobs."),
                List.of(
                        AbilityEntry.key(AbilitySlot.PRIMARY, "Cycle Arrow / Morph Skill 1", "Human: cycles special arrow types. Morphed: Morph active ability."),
                        AbilityEntry.key(AbilitySlot.PRIMARY_ALT, "Spec. Arrows / Unmorph", "Human: toggles special arrows ON/OFF. Morphed: instant return to Human."),
                        AbilityEntry.key(AbilitySlot.SECONDARY, "Arrow Swap / Morph Skill 2", "Human: swaps with latest arrow. Morphed: Morph secondary buff."),
                        AbilityEntry.key(AbilitySlot.SECONDARY_ALT, "Bow Mode / Arrow Swap", "Human: cycles Bow Modes (Power/Punch/Flame). Morphed: Arrow Swap."),
                        AbilityEntry.key(AbilitySlot.ULTIMATE, "Morph Menu", "Opens the searchable, category-filtered mob morph catalog."),
                        AbilityEntry.key(AbilitySlot.AWAKENING, "Mob Riding", "Active Awakening: look at a valid non-boss mob and press Shift+V to ride it.")));

        put(PowerId.BOOTS_SKY, "Survival flight & orbital thunder strikes",
                List.of("Soulbound Unbreakable Netherite Boots; Elytra wall-impact immunity while worn.", "Awakened doubles flight recharge rate; Slow Falling if flight stops mid-air."),
                List.of(
                        AbilityEntry.key(AbilitySlot.PRIMARY, "Flight Toggle", "Toggle survival flight while wearing Boots of the Sky (or 2x Jump)."),
                        AbilityEntry.key(AbilitySlot.PRIMARY_ALT, "Feather Fall Toggle", "Free persistent toggle for Feather Falling IV."),
                        AbilityEntry.key(AbilitySlot.ULTIMATE, "Raigo", "Charges a sky thunder orb at your look target for lightning strikes.")));

        put(PowerId.DELETION, "Extreme knockback, Position Swap & wall punishment",
                List.of("Awakened: +35% wall impact damage and 30% shorter Stick Launch cooldown."),
                List.of(
                        AbilityEntry.trigger("Attack w/ Stick", "Stick Launch", "Launches enemies across the map; wall impacts explode for bonus damage."),
                        AbilityEntry.key(AbilitySlot.PRIMARY, "Position Swap", "Swaps positions with a looked-at target up to 32 blocks away.")));

        put(PowerId.FIRE_GOD, "Fire immunity, summons & Wither Ascendance",
                List.of("Immune to fire/lava + clear lava vision; Nether mobs ignore you.", "Soulbound Ember burns as furnace fuel."),
                List.of(
                        AbilityEntry.key(AbilitySlot.PRIMARY, "Ghast Cannon / Wither Skull", "Fires Ghast fireball (or rapid Wither Skulls during Wither Ascendance!)."),
                        AbilityEntry.key(AbilitySlot.PRIMARY_ALT, "Ghast Cannon (Backup)", "Always fires a Ghast Cannon blast even while in Wither Form."),
                        AbilityEntry.key(AbilitySlot.SECONDARY, "Ember Guard", "Summons an allied Blaze bodyguard."),
                        AbilityEntry.key(AbilitySlot.SECONDARY_ALT, "Cinder Sentinel", "Summons an allied Wither Skeleton bodyguard."),
                        AbilityEntry.key(AbilitySlot.AWAKENING, "Wither Ascendance", "Awakening: grants flight + Resistance + Absorption + Wither Skulls on G!")));

        put(PowerId.ICE_EMPEROR, "Area freeze, stances & frost bodyguards",
                List.of("Glacial Aura freezes still water, chills mobs, leaves ice trail, +20% dmg on ice.", "Awakened: +3 radius Absolute Zero & Resistance I while standing on ice."),
                List.of(
                        AbilityEntry.key(AbilitySlot.PRIMARY, "Absolute Zero", "Frost wave freezing enemies in temporary packed-ice prisons."),
                        AbilityEntry.key(AbilitySlot.PRIMARY_ALT, "Cycle Form", "Switches Armoured, Stealth, and Assassin stances."),
                        AbilityEntry.key(AbilitySlot.SECONDARY, "Frost Guards", "Summons Polar Bear guards."),
                        AbilityEntry.key(AbilitySlot.SECONDARY_ALT, "Glacial Field Toggle", "Free toggle for Glacial Field passives & stances."),
                        AbilityEntry.key(AbilitySlot.ULTIMATE, "Ice Meteor", "Calls down a freezing meteor strike at your look point."),
                        AbilityEntry.key(AbilitySlot.AWAKENING, "Heat Blast", "Dumps all Energy for a fiery blast; locks Ice abilities for 60s.")));

        put(PowerId.THOR, "Storm mobility, lightning melee & Stormbreaker Call",
                List.of("Permanent Speed II and complete lightning immunity (even during Grace).", "Soulbound Unbreakable enchanted Mace."),
                List.of(
                        AbilityEntry.trigger("Hold RMB (Mace)", "Riptide Anywhere", "Hold & release right-click to launch like Riptide III without water."),
                        AbilityEntry.trigger("Melee (Mace)", "Lightning Strike", "Melee hits call down attributed cosmetic lightning."),
                        AbilityEntry.key(AbilitySlot.AWAKENING, "Stormbreaker Call", "Awakening: rains lightning strikes down on nearby enemies.")));

        put(PowerId.FALLOUT_WARRIOR, "Radioactive support aura, empowered squad & Toxic Bomb",
                List.of("All summons and zones respect alliances automatically.", "Passive Awakening: empowers summoned Rad Squad HP and damage."),
                List.of(
                        AbilityEntry.key(AbilitySlot.PRIMARY, "Rad Squad", "Deploys Healer, Defender, and Vindicator Assassin minions."),
                        AbilityEntry.key(AbilitySlot.PRIMARY_ALT, "Rad Aura", "Free toggle: heals nearby allies and poisons enemies."),
                        AbilityEntry.key(AbilitySlot.SECONDARY, "Toxic Pool", "Creates a poison/slow zone."),
                        AbilityEntry.key(AbilitySlot.AWAKENING, "Toxic Bomb", "Active Awakening: detonates a toxic blast dealing damage, Poison & Wither II.")));

        put(PowerId.SPIDEY, "Grappling traversal, rage, dive chains & wall-climb",
                List.of("Soulbound Web Slingers item triggers Web Sling on right-click.", "Passive Awakening: Regeneration II and sprint wall-climbing (no fall damage)."),
                List.of(
                        AbilityEntry.key(AbilitySlot.PRIMARY, "Web Sling", "Free grapple pull toward aimed blocks; resets fall distance."),
                        AbilityEntry.key(AbilitySlot.PRIMARY_ALT, "Auto-MLG Toggle", "Free persistent toggle for automatic falling cobweb saves."),
                        AbilityEntry.key(AbilitySlot.SECONDARY, "Web Grenade", "Deploys a slowing/poisoning web cloud at look target."),
                        AbilityEntry.key(AbilitySlot.SECONDARY_ALT, "Spider Dive", "Aerial lunge rebounding up to a 4-hit combo (H or Shift+H to chain)."),
                        AbilityEntry.key(AbilitySlot.ULTIMATE, "Rage Mode", "Boosts speed, web pull, & melee (+30%); causes Heart Palpitations after.")));

        put(PowerId.SPIRIT_CHANNELER, "Unlockable spirit summons & shadow ultimate",
                List.of("Kill Wolf+Bone, Guardian+Prismarine Shard, or Wither Skeleton+Phantom Membrane to unlock.", "Awakened: max active spirits increased from 3 to 4."),
                List.of(
                        AbilityEntry.key(AbilitySlot.PRIMARY, "Summon Spirit", "Calls your selected unlocked spirit."),
                        AbilityEntry.key(AbilitySlot.PRIMARY_ALT, "Cycle Spirit", "Cycles through unlocked spirit forms."),
                        AbilityEntry.key(AbilitySlot.SECONDARY, "Shadow Step", "Short-range blink teleport along your look line + brief stealth."),
                        AbilityEntry.key(AbilitySlot.ULTIMATE, "Restless Shadows", "Invisible Darkness shadow (low Energy cast is hazardous!).")));

        put(PowerId.ILLUSIONIST, "Spatial erasure, telekinesis & cloud flight",
                List.of("Passively attracts nearby dropped items & XP. Awakened: +4 Grip range & passive Slow Falling."),
                List.of(
                        AbilityEntry.key(AbilitySlot.PRIMARY, "Spatial Erasure", "Temporarily erases a 3x3x3 region (damages on restore)."),
                        AbilityEntry.key(AbilitySlot.PRIMARY_ALT, "Grip Distance", "Cycles telekinetic hold distance."),
                        AbilityEntry.key(AbilitySlot.SECONDARY, "Psychokinetic Grip", "Grabs an entity/item in front of you and holds it mid-air."),
                        AbilityEntry.key(AbilitySlot.SECONDARY_ALT, "Throw Grip", "Launches the gripped target forward (or LMB attack)."),
                        AbilityEntry.key(AbilitySlot.ULTIMATE, "Cloud Flight", "Toggle: spend Energy to ride an illusion cloud and fly; drains Energy while airborne.")));

        put(PowerId.KITSUNE, "Foxfire DoT, Carry/Tunnel & Giant Kitsune",
                List.of("In Giant Fox form: long-range block placement & soul-fire trails. Awakened: +40% duration."),
                List.of(
                        AbilityEntry.key(AbilitySlot.PRIMARY, "Claw Swipe", "Giant Fox: sweeping melee knockback applying Foxfire."),
                        AbilityEntry.key(AbilitySlot.PRIMARY_ALT, "Carry / Tunnel", "Giant Fox: carries aimed target, or burrows a 4-block Fox Tunnel."),
                        AbilityEntry.key(AbilitySlot.SECONDARY, "Foxfire Burst", "Giant Fox: long-range supernatural flame beam."),
                        AbilityEntry.key(AbilitySlot.SECONDARY_ALT, "Foxfire Detonation", "Explodes all targets currently burning with Foxfire."),
                        AbilityEntry.key(AbilitySlot.ULTIMATE, "Spirit Pounce", "Giant Fox: targeted leap strike."),
                        AbilityEntry.key(AbilitySlot.AWAKENING, "Giant Kitsune", "Transforms into a fast giant fox.")));
    }

    private PowerGuideData() {}

    private static void put(PowerId id, String role, List<String> passives, List<AbilityEntry> abilities) {
        ENTRIES.put(id, new PowerEntry(id, role, passives, abilities));
    }

    public static PowerEntry get(PowerId id) {
        return ENTRIES.get(id);
    }
}
