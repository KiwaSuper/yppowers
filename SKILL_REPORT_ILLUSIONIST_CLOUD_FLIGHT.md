# Illusionist Skill Report — Cloud Flight

**Project:** YP Powers  
**Version:** v3.1.1  
**Power:** Illusionist (`illusionist`)  
**Skill:** Cloud Flight (Ultimate, `V`)  
**Date:** 2026-12-18  
**Status:** Implemented & Build-Verified

---

## Overview

Cloud Flight replaces the previous **Celestial Pull** ability on the Illusionist's Ultimate slot (`V`). Instead of summoning a hollow-moon gravity well, the player now summons a personal illusion cloud and sits atop it to fly.

The cloud is visualised with **soul fire flame particles** that swirl around the player while airborne, giving the impression of riding a floating cloud of illusion.

---

## Ability Details

| Property | Value |
|----------|-------|
| **Slot** | Ultimate (`V`) |
| **Type** | Toggle (on/off) |
| **Activation Cost** | `cloudFlightEnergyCost` Energy (default **40**) |
| **Upkeep Cost** | `cloudFlightUpkeepPerSecond` Energy/sec (default **2**, deducted every 20 ticks) |
| **Cooldown** | `cloudFlightCooldownTicks` (default **100**, ~5s) |
| **Keybind** | `V` (Ultimate) — press once to activate, again to deactivate |
| **Config Section** | `powers.illusionist` |

---

## Behavior

### Activation
- Player spends 40 Energy (configurable).
- `allowFlying` and `flying` are set to `true`.
- A burst of **soul fire flame particles** spawns around the player (35 particles, 0.6×0.8×0.6 spread).
- Sound: `ITEM_ELYTRA_FLYING` at 0.9 volume / 1.3 pitch.
- Message: *"You sit upon a cloud of illusion."* (light purple, bold)

### While Flying
- Every 4 ticks: 3 ambient soul fire particles drift downward from the player (0.25×0.15×0.25 spread), creating the visual of a cloud beneath their feet.
- Every 20 ticks (1 second): 2 Energy is deducted as upkeep (configurable).
- If Energy reaches 0, flight ends automatically with Slow Falling and the message *"Cloud Flight ended — out of Energy."*

### Deactivation
- Pressing `V` again ends flight immediately (free, no cooldown).
- `allowFlying` and `flying` are set to `false`.
- Player receives **Slow Falling** for 60 ticks (3 seconds).
- 15 soul fire particles spawn as the cloud dissolves.
- Sound: `ENTITY_GENERIC_EXTINGUISH_FIRE`.
- Message: *"The illusion cloud dissolves."*

### Automatic Termination
Cloud Flight ends automatically when any of the following occur:
- Player enters **Grace** period
- Player dies or becomes a spectator
- Player disconnects / changes dimension
- Power is removed or changed
- Player enters **Grimoire Mode** (see `onGrimoireSuspend`)
- Energy upkeep fails (out of Energy)

---

## Config

Add these fields under `powers.illusionist` in `config/yppowers.json`:

```json
"illusionist": {
  "cloudFlightEnergyCost": 40.0,
  "cloudFlightUpkeepPerSecond": 2.0,
  "cloudFlightCooldownTicks": 100
}
```

All legacy `celestialPull*` config fields are preserved for world-state migration but are no longer used by an active player ability.

---

## HUD

| State | Status Chip |
|-------|-------------|
| Flight OFF | *(none — shows Erase Armed if G is armed)* |
| Flight ON | **Cloud Flight ON** (light purple, bold) |
| Grip active | **Holding (Xm)** |

The Ultimate slot appears in the HUD as a **toggle** ability pill (`AbilitySpec.toggle`).

---

## Code Changes

| File | Change |
|------|--------|
| `src/main/java/com/yppowers/power/illusionist/IllusionistPower.java` | Replaced `Celestial Pull` ability with `Cloud Flight` toggle. Added `cloudFlight` tracking set, `toggleCloudFlight()`, ambient per-tick particle visuals, activation/dissolve particle bursts, Slow Falling on exit, and energy upkeep. Legacy `CelestialPull` class retained internally for server-state cleanup compatibility. |
| `src/main/java/com/yppowers/config/PowerConfigs.java` | Added `cloudFlightEnergyCost`, `cloudFlightUpkeepPerSecond`, `cloudFlightCooldownTicks` to `Illusionist` config block with validation clamps. |
| `src/main/java/com/yppowers/config/YPConfig.java` | Added schema migration entries for the three new Cloud Flight config fields. |

---

## What Was Removed

**Celestial Pull** (the hollow-moon gravity well + crater blast on `V`) is no longer a player-activatable ability. Its implementation class (`CelestialPull`) and helper methods (`startCelestialPull`, `spawnHollowMoon`, `detonateCelestialPull`, `restorePullEntities`, etc.) remain in the file solely for legacy server-state cleanup on shutdown/disconnect. No config-driven gameplay behavior remains.

---

## Testing Checklist

- [ ] `V` activates Cloud Flight, deducts 40 Energy, enables flying
- [ ] Soul fire particles appear on activation
- *`V` again deactivates flight, grants Slow Falling, particle dissolve*
- *Flight drains 2 Energy/sec while airborne*
- *Flight ends automatically at 0 Energy with message*
- *Flight disabled during Grace, on death, disconnect, Grimoire Mode*
- *HUD chip shows "Cloud Flight ON" while active*
- *Config values load and validate correctly*
