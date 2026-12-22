# YP Powers (v3.1.2)

Fabric mod for Minecraft Java Edition 1.21.11 (Java 21) with 17 combat powers, rituals, awakenings, and two world artifacts (the Grimoire of Light and the Gauntlet of Darkness).

It uses 5 keybinds built around 3 ability keys plus Shift, has an Energy bar (`5.0/s` regen) and Bleeding, consent-based alliances, a 30-second anti-combat-log timer, global Grace periods, Pocket and Time Domains, mob morphing, a 3-tab power menu (`U`), a dual-path VFX engine that works on Minimal particles and Sodium Extra, and JSON config (`schemaVersion = 6`).

## Requirements and installation

1. Java 21 (JDK or JRE 21+)
2. Minecraft 1.21.11 with [Fabric Loader](https://fabricmc.net/use/) 0.18.1+
3. [Fabric API](https://modrinth.com/mod/fabric-api) 0.141.6+1.21.11+
4. Drop `yppowers-3.1.2.jar` and Fabric API into `.minecraft/mods` (needed on both client and server in multiplayer).

## Getting started

```text
/yp power assign <player> <power-id>
/yp power list
```

After you get a power, press `U` (or run `/yp guide`) to open the 3-tab menu: Power Guide, Rituals, and HUD Settings. The HUD shows a 10-spark Energy bar, your power badge, the current form or mode chip, and cooldown/toggle pills.

## Controls

You can rebind these in Options → Controls → Key Binds → YP Powers:

| Default key | Action |
| --- | --- |
| `G` | Primary ability |
| `Shift+G` | Primary alt / toggle |
| `H` | Secondary ability |
| `Shift+H` | Secondary alt / combo |
| `V` | Ultimate (or Shadow Archer mob morph menu) |
| `Shift+V` | Awakening (also toggles Grimoire of Light mode when carrying or using it) |
| `2xSpace` | Double-jump flight toggle (`Boots of the Sky` and `Grimoire of Light`) |
| `F6` | Confirm destructive awakening |
| `U` | Open 3-tab power menu (Power Guide, Rituals, HUD Settings) |

> If a power doesn't have a Sneak variant for `G`, `H`, or `V`, pressing it with `Shift` runs the normal ability instead of ignoring the key press.

## Powers (17 total)

| Power | ID | Highlights |
| --- | --- | --- |
| Divinity Shield | `divinity` | Barrier Dome (`G`), 25% damage reflect (40% Awakened), soulbound shield |
| The GOAT | `goat` | Super jumps + fall protection, ramping sprint up to 5.0×, Overdrive (`G`), free passive toggle (`Shift+G`), High-Speed Ram Awakening (`Shift+V`, confirm `F6`) |
| Time Warper | `time_warper` | TIME/REALITY form switch (`Shift+G`), Time Stop / Time Clone (`G`), 25s Global Rewind / Elite Clone (`H`), Capture/Swap Chunk (`Shift+H`, Awakened), Black Hole (`V`), Time Domain (`Shift+V`) |
| Teleport Gambit | `gambit` | Forward End Portal Gateway (`G`), 60s Pocket Domain (`H`), Random Portal (`V`), Structure Warp (`Shift+V`) |
| Serious Punch | `punch` | 3-way tunneling Shockwave (`G`), HELLDIVE crater slam (`H`), bare-fist Momentum stacks, Omni-Punch Awakening (`Shift+V`, confirm `F6`) |
| Poseidon | `poseidon` | Water buffs + hunger freeze, soulbound Riptide/Loyalty Trident mode swap (`G`), Tsunami (`H`), Ocean Sink Awakening (`Shift+V`, UI confirm) |
| Shadow Archer | `shadow_archer` | Cycle Special Arrow / Morph Skill 1 (`G`), Toggle Special Arrows / Unmorph (`Shift+G`), Arrow Swap / Morph Skill 2 (`H`), Bow Mode / Arrow Swap (`Shift+H`), Mob Morph Menu (`V`), Shadow Barrage Awakening (`Shift+V`) |
| Boots of the Sky | `boots_sky` | Soulbound flight boots (`G` / `2xSpace`), Feather Falling toggle (`Shift+G`), Raigo lightning orb (`V`) |
| Stick of Deletion | `deletion` | Stick Launch knockback + wall-impact collision damage (attack w/ Stick), Position Swap (`G`) |
| Fire God | `fire_god` | Fire/lava immunity + clear lava vision, Nether mob truce, Soulbound Ember fuel, Ghast Cannon / Wither Skull (`G`, backup `Shift+G`), Ember Guard (`H`), Cinder Sentinel (`Shift+H`), Wither Ascendance Awakening (`Shift+V`) |
| Ice Emperor | `ice_emperor` | Absolute Zero (`G`), Armoured/Stealth/Assassin form switch (`Shift+G`), Frost Guard bears (`H`), Glacial Field toggle (`Shift+H`), Ice Meteor (`V`), Heat Blast (`Shift+V`) |
| Thor | `thor` | Unbreakable soulbound mace with hold-RMB Riptide anywhere, lightning on melee hit, lightning immunity, permanent Speed II, Stormbreaker Call Awakening (`Shift+V`) |
| Fallout Warrior | `fallout_warrior` | 3-role Rad Squad (`G`), Rad Aura toggle (`Shift+G`), Toxic Pool (`H`), Nuclear Legion Awakening (`Shift+V`) |
| Spidey | `spidey` | Web Sling (`G` / Web Slingers item), Auto-MLG toggle (`Shift+G`), Web Grenade (`H`), Spider Dive 4-hit chain (`Shift+H`), Rage Mode (`V`), Web Storm Awakening (`Shift+V`) |
| Spirit Channeler | `spirit_channeler` | Summon Spirit (`G`), Cycle Spirit (`Shift+G`), Shadow Step (`H`), Restless Shadows (`V`) |
| Illusionist | `illusionist` | 3×3×3 Spatial Erasure (`G`), Grip Distance cycle (`Shift+G`), Psychokinetic Grip (`H`), Throw Grip (`Shift+H` / LMB), Cloud Flight toggle (`V`) |
| Kitsune | `kitsune` | Giant Kitsune Awakening (`Shift+V`), Claw Swipe (`G`), Carry / Fox Tunnel (`Shift+G`), Foxfire Burst (`H`), Foxfire Detonation (`Shift+H`), Spirit Pounce (`V`) |

## Rituals, awakenings, and world artifacts

- Track your power's ritual with `/yp rituals` or the Rituals tab in the `U` menu. Trigger an unlocked awakening with `Shift+V` (destructive ones ask you to confirm with `F6` or a prompt).
- Carrying the Grimoire of Light lets you toggle Grimoire of Light mode with `Shift+V`. In that mode, `G` fires a Light Beam and `2xSpace` toggles flight.
- The Gauntlet of Darkness marks nearby mobs as Blackened so they won't target you or your allies, and it adds melee damage while you hold it.

## VFX engine

`VfxSystem` pairs per-player forced server particles with geometric client VFX payloads (`SHOCKWAVE`, `TELEGRAPH`, `BEAM`, `HELIX`, `PILLAR`, `DOME`, `VORTEX`, `BURST`). It spawns 8 custom `yppowers:*` sprites (`frost_shard`, `foxfire_wisp`, `rune`, `web_strand`, `soul_wisp`, `spark`, `toxic_bubble`, `dust_ring`) so ability effects stay visible even with Minimal particles or Sodium Extra.

## Commands

### Player commands
```text
/yp guide
/yp status
/yp rituals
/yp reset
/yp power check
/yp power list
/yp alliance invite <player>   (alias: /yp alliance add <player>)
/yp alliance accept <player>
/yp alliance decline <player>
/yp alliance remove <player>
/yp alliance list
```

### Operator commands
```text
/yp power assign <player> <power-id>
/yp power clear <player>
/yp power check <player>
/yp energy <player> set <amount>
/yp energy <player> get
/yp cooldown clear <player>
/yp combat clear <player>
/yp health enable | disable | status
/yp config reload
/yp test <player> on | off | status
/yp artifact spawn grimoire | gauntlet
/yp artifact give <player> grimoire | gauntlet
/yp artifact status
/yp web_slingers give <player>
/grace <minutes>        (use 0 to end early)
```

## Configuration

Settings live in `config/yppowers.json` (`schemaVersion = 6`), grouped under `general`, `energy`, `combat`, `hud`, `rituals`, `awakenings`, `artifacts`, and `powers`. After editing the file, run `/yp config reload` in-game to apply changes without restarting.

## Building from source

Requires JDK 21:

```bash
./gradlew build
```

On Windows:
```powershell
.\gradlew.bat build
```

Run tests with:
```powershell
.\gradlew.bat test
```

The JAR ends up at `build/libs/yppowers-3.1.2.jar`.

## License

All Rights Reserved. See [LICENSE](LICENSE).
