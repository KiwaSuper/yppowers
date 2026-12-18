# YP Powers v3.1.1 — Illusionist Cloud Flight

**Released:** 2026-12-18  
**Minecraft:** 1.21.11  
**Fabric Loader:** 0.18.1+  
**Fabric API:** 0.141.6+1.21.11+  
**Java:** 21  
**Build:** Clean offline compile (verified)

---

## What's New

### Illusionist — Cloud Flight (replaces Celestial Pull)

The Illusionist's Ultimate ability (`V`) has been reworked from **Celestial Pull** (hollow-moon gravity well) to **Cloud Flight** — a toggleable personal flight powered by illusion particles.

**How it works:**
- Press **`V`** to summon a cloud of illusion and sit atop it. You gain flight (`allowFlying` / `flying`) with **soul fire flame particles** swirling around you.
- Costs **40 Energy** to activate (configurable).
- Drains **2 Energy per second** while airborne (configurable).
- Press **`V`** again to dismiss the cloud — free, no cooldown, grants **Slow Falling** for 3 seconds.
- Flight ends automatically if you run out of Energy, enter Grace, die, disconnect, change power, or open the Grimoire of Light.

**Visuals:** Activation bursts 35 soul fire particles around you. Every few ticks while flying, ambient cloud particles drift downward beneath your feet, giving the feeling of sitting on a floating cloud.

---

## Config Changes

Added to `powers.illusionist` in `config/yppowers.json`:

| Key | Default | Description |
|-----|---------|-------------|
| `cloudFlightEnergyCost` | 40.0 | Energy to activate Cloud Flight |
| `cloudFlightUpkeepPerSecond` | 2.0 | Energy drained per second while flying |
| `cloudFlightCooldownTicks` | 100 | Cooldown between activations |

Legacy `celestialPull*` config fields are preserved for migration but no longer drive an active ability.

---

## Full Ability List — Illusionist (v3.1.1)

| Slot | Key | Ability |
|------|-----|---------|
| `PRIMARY` | `G` | Spatial Erasure — arm, right-click block to erase 3×3x3 |
| `PRIMARY_ALT` | `Shift+G` | Grip Distance cycle |
| `SECONDARY` | `H` | Psychokinetic Grip — grab entity/item/XP |
| `SECONDARY_ALT` | `Shift+H` | Throw Grip |
| `ULTIMATE` | `V` | **Cloud Flight** — toggleable personal flight (NEW) |
| Passive | — | Item/XP attraction, Slow Falling when airborne (Awakened) |

---

## All 17 Powers (unchanged except Illusionist)

| Power | ID | Slots |
|-------|-----|-------|
| Divinity Shield | `divinity` | G: Dome, Shift+G: Passives |
| The GOAT | `goat` | G: Overdrive, Shift+G: Passives, Shift+V: Ram Awakening |
| Time Warper | `time_warper` | G: Stop/Clone, Shift+G: Form, H: Warp/Elite, V: Black Hole |
| Teleport Gambit | `gambit` | G: Gateway, H: Domain, V: Gambit Gate, Shift+V: Structure Gate |
| Serious Punch | `punch` | G: Shockwave, H: HELLDIVE, Shift+V: Omni-Punch |
| Poseidon | `poseidon` | G: Trident swap, H: Tsunami, V: Swim, Shift+V: Ocean Sink |
| Shadow Archer | `shadow_archer` | G: Arrow/Morph 1, Shift+G: Toggle/Unmorph, H: Swap/Morph 2, V: Morph Menu |
| Boots of the Sky | `boots_sky` | G: Flight, Shift+G: Feather Fall, V: Raigo |
| Stick of Deletion | `deletion` | G: Swap Places, melee: Stick Launch |
| Fire God | `fire_god` | G: Ghast Cannon, H: Ember Guard, Shift+H: Cinder Sentinel |
| Ice Emperor | `ice_emperor` | G: Absolute Zero, H: Ice Meteor, V: Frost Guards, Shift+V: Heat Blast |
| Thor | `thor` | RMB: Riptide, melee: Lightning, Shift+V: Stormbreaker Call |
| Fallout Warrior | `fallout_warrior` | G: Rad Squad, H: Toxic Pool, Shift+G: Rad Aura, Shift+V: Toxic Bomb |
| Spidey | `spidey` | G: Web Sling, Shift+G: Auto-MLG, H: Web Grenade, Shift+H: Dive, V: Rage |
| Spirit Channeler | `spirit_channeler` | G: Summon, Shift+G: Cycle, H: Shadow Step, V: Restless Shadows |
| **Illusionist** | `illusionist` | G: Erasure, Shift+G: Grip Dist, H: Grip, Shift+H: Throw, **V: Cloud Flight** |
| Kitsune | `kitsune` | G: Claw, Shift+G: Carry/Tunnel, H: Burst, Shift+H: Detonation, V: Pounce |

---

## Installation

Place `yppowers-3.1.1.jar` and Fabric API in `.minecraft/mods` (required on both server and client for multiplayer).

Build from source:
```bash
./gradlew build
```

Output: `build/libs/yppowers-3.1.1.jar`

---

## Compatibility

- Savegames from v3.1.0 are compatible (config schema migration handles new Cloud Flight fields).
- Legacy `celestialPull*` config values are ignored for gameplay but retained in the file.
- No client-only changes — server and client must both run v3.1.1.

---

*YP Powers — A Fabric mod for Minecraft 1.21.11. All Rights Reserved.*
