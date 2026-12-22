# YP Powers v3.1.2 — Gauntlet of Darkness Power Copy

**Released:** 2026-12-22  
**Minecraft:** 1.21.11  
**Fabric Loader:** 0.18.1+  
**Fabric API:** 0.141.6+1.21.11+  
**Java:** 21  

---

## What's New

### Gauntlet of Darkness — Power Copy Ritual

The Gauntlet of Darkness can now steal another player's power through a four-step ritual.

**How it works:**
1. **Right-click** the Gauntlet while looking at a powered player within range (default `32` blocks).
2. The Gauntlet **whispers a cryptic four-line poem** hinting at the four ritual items required for that power. The poem never names the items directly.
3. **Collect all four items** and keep them in your inventory. Progress (`0/4` → `4/4`) is tracked per bearer and per target and persists across server restarts.
4. **Slay the target while carrying all four items.** Projectile kills credit the shooter.
5. Once the ritual is complete, **right-click the Gauntlet again** to copy the power. If you are not looking at the target, the Gauntlet copies the nearest unlocked power from a nearby bearer.

All 17 powers have their own unique four-item recipe and poem.

**Restrictions & feedback:**
- Requires a current-generation Gauntlet in your inventory.
- Dormant during the Grace period.
- Target must be an alive, non-spectator, non-creative player with a power.
- Copying costs **40 Energy** (configurable) and has a **300-second cooldown** (configurable).
- Completed hunts reset after a successful copy, so each steal must be re-earned.
- Chat messages show ritual progress, cooldown remaining, and completion; a totem-particle helix and Enderman teleport sound play on success.

**Anti-spoiler hardening:** the ritual item ids and poem lines are sealed in `GauntletCopyRecipes` with a runtime XOR/Base64 cipher, so the item lists do not appear as plaintext in the source tree or sources JAR.

---

## Config Changes

Added to `artifacts` in `config/yppowers.json`:

| Key | Default | Range |
|-----|---------|-------|
| `gauntletCopyEnabled` | `true` | — |
| `gauntletCopyRange` | `32.0` | `4.0 – 256.0` |
| `gauntletCopyCooldownSeconds` | `300` | `0 – 86400` |
| `gauntletCopyEnergyCost` | `40.0` | `0 – 10000` |

---

## Files

- **Added:** `GauntletCopyRecipe.java`, `GauntletCopyRecipes.java`, `GauntletCopyStore.java`
- **Updated:** `GauntletSystem.java`, `YPPowersMod.java`, `ArtifactConfig.java`
- **Version bump:** `gradle.properties` → `3.1.2`

---

## Build

```bash
./gradlew build
```

Output: `build/libs/yppowers-3.1.2.jar`

Place `yppowers-3.1.2.jar` and Fabric API in `.minecraft/mods` (required on both client and server for multiplayer).
