# YP Powers (v3.0.2)

A Fabric mod for **Minecraft Java Edition 1.21.11** (built for **Java 21**) adding **17 unique combat powers**, **Rituals & Awakenings**, **World Artifacts** (*Grimoire of Light* & *Gauntlet of Darkness*), a **Compact 3-Key + Sneak** control scheme (5 keybinds), a **Dual-Path VFX Engine** (Minimal & Sodium Extra safe), Energy (`5.0/s` regen) & Bleeding, consent-based alliances, a 30-second anti-combat-log PvP timer, global Grace periods, Pocket & Time Domains, mob morphing, a 3-Tab Power Menu (`U`), and `schemaVersion = 6` structured JSON configuration.

---

## Requirements & Installation

1. **Java 21** (JDK/JRE 21+)
2. **Minecraft 1.21.11** with [Fabric Loader](https://fabricmc.net/use/) **0.18.1+**
3. [Fabric API](https://modrinth.com/mod/fabric-api) **0.141.6+1.21.11+**
4. Place `yppowers-3.0.2.jar` and Fabric API in `.minecraft/mods` (required on **both server and client** for multiplayer).

---

## Getting Started

```text
/yp power assign <player> <power-id>
/yp power list
```

Once assigned, press **`U`** (or run `/yp guide`) to open the **3-Tab Power Menu** (Power Guide, Rituals, HUD Settings). Your HUD displays the **10-spark Energy bar**, **Power Badge**, active **Form/Mode chip**, and **live ability cooldown & toggle pills**.

---

## Controls

Rebind all keys under **Options → Controls → Key Binds → YP Powers**:

| Default Key | Slot / Action |
| --- | --- |
| `G` | Primary Ability |
| `Shift+G` | Primary Alt / Toggle |
| `H` | Secondary Ability |
| `Shift+H` | Secondary Alt / Combo |
| `V` | Ultimate (or Shadow Archer Mob Morph Menu) |
| `Shift+V` | Awakening (also toggles **Grimoire of Light Mode** when carrying/active) |
| `2xSpace` | Double-jump Flight toggle (`Boots of the Sky` & `Grimoire of Light`) |
| `F6` | Destructive Awakening Confirmation |
| `U` | Open 3-Tab Power Menu (Power Guide, Rituals, HUD Settings) |

> **Smart Sneak Fallback:** Holding `Shift` on a power without a Sneak variant for `G`, `H`, or `V` cleanly executes its base ability instead of dropping inputs during combat.

---

## Powers (17 Total)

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
| Illusionist | `illusionist` | 3×3×3 Spatial Erasure (`G`), Grip Distance cycle (`Shift+G`), Psychokinetic Grip (`H`), Throw Grip (`Shift+H` / LMB), Celestial Pull hollow moon (`V`) |
| Kitsune | `kitsune` | Giant Kitsune Awakening (`Shift+V`), Claw Swipe (`G`), Carry / Fox Tunnel (`Shift+G`), Foxfire Burst (`H`), Foxfire Detonation (`Shift+H`), Spirit Pounce (`V`) |

---

## Rituals, Awakenings & World Artifacts

- **Rituals & Awakenings:** Track your power's Ritual progression with `/yp rituals` or the **Rituals** tab in the `U` menu, then trigger your Awakening with **`Shift+V`** (destructive Awakenings confirm with `F6` or UI prompt).
- **Grimoire of Light:** Carry it in your inventory and press **`Shift+V`** to toggle Grimoire of Light Mode (`G` fires the Light Beam, `2xSpace` toggles Grimoire Flight).
- **Gauntlet of Darkness:** Emits a passive darkness aura that marks nearby monsters as Blackened (preventing them from targeting you or allies) and grants a melee damage bonus while held.

---

## Dual-Path VFX Engine

`VfxSystem` pairs per-player forced server particles with geometric client VFX payloads (`SHOCKWAVE`, `TELEGRAPH`, `BEAM`, `HELIX`, `PILLAR`, `DOME`, `VORTEX`, `BURST`) spawning 8 custom `yppowers:*` Minimal-safe sprites (`frost_shard`, `foxfire_wisp`, `rune`, `web_strand`, `soul_wisp`, `spark`, `toxic_bubble`, `dust_ring`), keeping ability visuals visible even under **Minimal** particles or **Sodium Extra** settings.

---

## Commands

### Player Commands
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

### Operator Commands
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

---

## Configuration

Configuration is saved cleanly as structured JSON (`schemaVersion = 6`) at `config/yppowers.json`, organized into `general`, `energy`, `combat`, `hud`, `rituals`, `awakenings`, `artifacts`, and `powers` sections. Edit and run `/yp config reload` in-game to apply changes immediately without restarting.

---

## Building from Source

Requires **JDK 21**:

```bash
./gradlew build
```

On Windows:
```powershell
.\gradlew.bat build
```

Run unit tests with:
```powershell
.\gradlew.bat test
```

The built mod JAR is output to `build/libs/yppowers-3.0.2.jar`.

---

## License

All Rights Reserved. See [LICENSE](LICENSE).
