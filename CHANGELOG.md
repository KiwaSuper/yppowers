# Changelog

## 3.1.2 (Java 21)

### Gauntlet of Darkness — Power Copy Ritual
- Right-clicking the Gauntlet of Darkness now starts a power-copy ritual against the powered player you are looking at (range `gauntletCopyRange`, default `32` blocks):
  - The Gauntlet whispers a cryptic four-line poem hinting at four thematic ritual items.
  - Collect all four items; progress is tracked per bearer and per target and persists across restarts (`GauntletCopyStore`).
  - Slay the target while carrying all four items (projectile kills credit the shooter). The ritual completes and unlocks that power for copying.
  - Right-click again to copy the unlocked power (or, without a target in view, copy the nearest unlocked power from a nearby bearer).
- Added unique recipes and poems for all 17 powers (`GauntletCopyRecipes`).
- Copying costs Energy (`gauntletCopyEnergyCost`, default `40`) and has a cooldown (`gauntletCopyCooldownSeconds`, default `300`). The ritual is dormant during Grace and requires a current-generation Gauntlet.
- Completed hunts reset after a successful copy, so each steal must be re-earned.
- Added `gauntletCopyEnabled`, `gauntletCopyRange`, `gauntletCopyCooldownSeconds`, and `gauntletCopyEnergyCost` to the `artifacts` config section.
- **Anti-spoiler hardening**: ritual item ids and poem lines are stored sealed with a runtime XOR/Base64 cipher in `GauntletCopyRecipes`, so the item lists are not readable as plaintext in the source tree or sources JAR.

## 3.1.1 (Java 21)

### Illusionist (`IllusionistPower`)
- Replaced Celestial Pull (`V`) with Cloud Flight (`V` toggle):
  - Costs `cloudFlightEnergyCost` Energy (default 40) to turn on, then drains `cloudFlightUpkeepPerSecond` Energy per second (default 2). Uses `allowFlying` / `flying`.
  - Turns off automatically on Energy depletion, Grace, death, disconnect, power removal, or Grimoire Mode, and gives Slow Falling for 60 ticks.
  - Turning Cloud Flight off manually is free (no cooldown, no cost).
  - Status chip shows "Cloud Flight ON" while active, and the HUD lists it as a toggle ability.
- Kept Spatial Erasure (3x3x3 block erase, `G`), Psychokinetic Grip (`H` grab, `B` throw, `R` distance adjust), passive item/XP pull, and Awakening Slow Falling.
- Kept legacy `CelestialPull` hollow-moon code internally (not exposed as an ability) so existing `CelestialPull` server state still cleans up on shutdown or disconnect.
- Added `cloudFlightEnergyCost` (default 40), `cloudFlightUpkeepPerSecond` (default 2), and `cloudFlightCooldownTicks` (default 100) under `powers.illusionist`, and kept legacy `celestialPull*` config fields for migration.

## 3.1.0 (Java 21)

### Progression, self-help, and awakenings
- Added `/yp self-help enable|disable|status`, `/yp self-help <power>` (one-time per player, blocked during Grimoire Mode, updates the HUD right away), and `/yp self-help reset <player>`.
- Awakenings for all 17 powers can now be permanently unlocked either by finishing the ritual or by carrying the Grimoire of Light and pressing `Shift+V` (works for passive and `Shift+V`-bound powers too, and runs before the Grimoire hand-toggle). Ritual tracking stops once an awakening is unlocked.

### Power updates
- Shadow Archer: Rebuilt `duskfall_bow` as an unbreakable `BowItem` with custom shadow-violet bow and 3 pulling textures/models plus a lang entry. Capped passive Mob Dominion at 16 non-boss, non-tamed mobs with `shouldMobIgnore` and cleanup on Grace, death, disconnect, and Grimoire Mode. Limited active Mob Riding (`Shift+V`) to valid non-boss `MobEntity` targets. Tightened Arrow Swap ceiling and bounding-box checks, made morph Invisibility refresh on a finite timer, and swept orphaned disguises.
- Poseidon: Fixed all-4-quadrant chunk bounds (`computeChunkBounds`) and surface max-Y scanning across loaded chunks. Wired Ocean Sink directly to `AwakeningConfig.poseidonSinkRadius` (`8..128`, default `64`), used `NOTIFY_ALL` for fluid/block updates, added `TimeDomainManager` and world-border checks, cleaned up on Grace/death/disconnect, switched `hasNearbyWater` to an expanding shell that avoids forced chunk loads, and checked for in-flight thrown Tridents before giving a new one.
- The GOAT: Kept `+2.4` Step Height and gap-sprint leaping (with a 6-tick leap debounce). Added passive High-Speed Ram awakening (entity ramming, `yummy_kebab` advancement credit, and hardness-gated block breaking). Fixed Overdrive debt repayment across i-frames and kept health values across Grimoire toggles.
- Fallout Warrior: Moved Toxic Bomb cooldown, Energy, and Test Mode handling to `AwakeningSystem`, wired `falloutMinionHealthMultiplier` and `falloutMinionDamageMultiplier` into `summonSquad`, and cleaned up toxic pools along with dead/spectator ticks.
- Spidey and Boots of the Sky: Kept Spidey passive Regeneration II, sprint wall-climbing (with an elytra guard and `fallDistance` reset), unbreakable Auto-MLG cobwebs, and Spider Dive fall protection. Kept Boots of the Sky `FLY_INTO_WALL` immunity while gliding without wiping player-applied boot enchantments.

### Security, lifecycle, and client fixes
- Stopped server shutdown from punishing combat-tagged players (`CombatTagSystem.markServerStopping()`).
- Added `ShulkerBoxSlotMixin`, `FurnaceFuelSlotMixin`, and `SlotStorageGuard` to keep artifacts and soulbound items out of containers and limit Ember fuel to furnace fuel slots.
- Blocked hopper extraction of Time Shards and Golden Time Shards (`HopperBlockEntityMixin`).
- Moved `ProjectileEntityMixin` interception to `hitOrDeflect` so subclass `onCollision` handlers can't bypass Grace, alliances, or Divinity Shield.
- Preserved natural health regen in `HungerManagerMixin`.
- Fixed frozen passenger ticking and hurt i-frame decay in `ServerWorldMixin`, Brain memory aggro clearing in `MobEntityMixin`, landed-hit tracking for `onAttack` in `CombatUtil`, pending-recovery persistence in `SoulboundItemSystem` (`SoulboundPendingAccess`), and `FlightSystem.reconcileOnJoin`.
- Enforced Grimoire Light Beam Energy costs, paused regen during Grimoire Mode, and checked current-generation artifacts.
- Clamped `ArtifactSpawnSystem` spawns inside the WorldBorder and build height.
- Fixed overlap clobbering and multi-block dupes in `TempBlockSystem`, swept orphaned post-restart summons (`SummonSystem`), fixed cross-tier overwrites in `CooldownSystem`, and kept existing config on `YPConfig` reload parse errors.
- Fixed permanent `NoGravity` leaks in `IllusionistPower` and `KitsunePower` on disconnect, replaced Hollow Moon `FallingBlockEntity` with `BlockDisplayEntity`, disabled bed spawn/sleep in `tg_domain_type.json` and `time_domain_type.json`, and fixed edge cases in Pocket/Time Domain traps, `PortableChunkSystem`, `TimeCloneHandler` Golden Time Shards, `BlackHoleHandler`, `ThorPower` lightning immunity, and `DivinityShieldPower` dome/reflect checks.
- Fixed black tint on frozen armor/features (`FrozenPlayerFeatureTintMixin`), point-blank morphed Shadow Archer targeting (`ShadowArcherCrosshairMixin`), async generation locking and `64x32` skin remapping in `TimeCloneSkinManager`, live HUD preview background blur, Guide detail scrolling and `PowerGuideData` text (`YPPowersGuideScreen`), `PoseidonConfirmScreen` `removed()` cancellation, lava fog, FOV punch, and Creative jump-key edge detection.
- Added `BugfixAuditRegressionTest`.

## 3.0.2 (Java 21)

### Pre-rebalance revert and config migration (`schemaVersion = 6`)
- Reverted `EnergyConfig` (`regenPerSecond = 5.0`, `defaultPrimaryCost = 10.0`, `defaultSecondaryCost = 15.0`, `defaultTertiaryCost = 20.0`, `defaultAlternateCost = 5.0`), all 17 `PowerConfigs.*` blocks, and hardcoded values (`GoatPower` `+10.0` Max Health, `SeriousPunchPower` `25.0` radius / `13.0f` dmg / Weakness II / `30t` stun / Strength III, `PoseidonPower` `1.20×` water damage, `DomainManager` `60s` Pocket Domain, `SpecialArrowHandler` Railshot `10` stacks / `5` pierce, `StickOfDeletionPower` `2.8×` launch, `SpideyPower` `1.30×` Rage, `ThorPower` `6.5f`/`5.0f` lightning, `IllusionistPower` `480` Hollow Moon blocks) back to pre-rebalance `v2.1.1` defaults. Ritual, awakening, and artifact defaults from `v3.0.1` stay as they are.
- Added automatic `schemaVersion = 6` migration in `YPConfig` to update untouched `v4`/`v5` defaults in `energy` and all 17 `powers.*` blocks while keeping custom server edits.
- Widened clamps on `AwakeningConfig.gambitStructureCooldownSeconds` (`86400`) and `ArtifactConfig.gauntletInfluenceRadius` (`128.0`).

### Freeze, inventory, and movement fixes
- Added `FreezeNetworkAccess` and `ServerPlayNetworkHandlerMixin` floating-tick clearing, pending-teleport gating (stopping teleport-ID storms and false "Kicked for flying" disconnects), and `onVehicleMove` locking.
- Added a 6-tick knockback grace period for Tsunami and Serious Punch so knockback moves targets before anchoring them.
- Updated frozen anchors on Time Warper Global Rewind (`FreezeSystem.updateAnchor`). Blocked `MorphRequestPayload`, `PoseidonConfirmPayload`, `StructureTeleportPayload`, `ThorMaceHook`, and Fabric interact/attack callbacks while frozen.
- Added `BundleItemMixin` to keep artifacts and soulbound items out of Bundles, and extended `ArtifactSpawnSystem` entity, block, and Shelf guards to cover soulbound items.
- Tracked Fire God's furnace-placed Ember of the Undying Flame (`YPOwnerUuid` + `SlotMixin`) to strip old furnace copies before minting a new one.
- Added a `yppowers$pendingRecovery` queue in `ServerPlayerEntityMixin` that drains on `tick` (and carries over across death) so full-inventory screen-close drops don't delete soulbound items.
- Updated `GoatPower` (High-Speed Ram and sprint wake) and `SpideyPower` (Auto-MLG) to check `player.getMovement()` along with `getVelocity()`, and cleared Spidey `WebCloud`s during Grace.
- Exempted `PotionEntity`, `EnderPearlEntity`, `ExperienceBottleEntity`, and `FishingBobberEntity` from `ProjectileEntityMixin` ally/Grace cancellation, and bounced `TridentEntity` instead of discarding Loyalty III Tridents.
- Sent `SyncMorphViewPayload` for Giant Kitsune (fixing first-person occlusion and crosshair raycasts), added `onGrimoireSuspend`, and gated Fox Tunnel with a `40t` cooldown, a soft non-fluid block check, and pre-spend validation.

### Other fixes
- Called `power.onGrimoireResume(player)` when Grimoire Mode auto-disables on item loss (`GrimoireSystem`), added `TeleportGambitPower.onGrimoireSuspend`, blocked `/yp reset` from re-granting gear during Grimoire Mode, and fixed Ice Emperor and Kitsune passive awakening UI/HUD flags (`hasActiveAwakening()` in `YPNetworking`, `RitualSystem`, and `YPPowersGuideScreen`).
- Blocked Poseidon Ocean Sink in the Nether and `EnvironmentAttributes.WATER_EVAPORATES_GAMEPLAY` dimensions.
- Excluded Creative players in `CombatUtil.canHarm` and exempted Test Mode from Boots of the Sky flight charge/Energy drain.
- Pre-validated Shadow Archer Enderman morph teleports before spending Energy or cooldown, repaired missing arena blocks in `DomainPlatformBuilder`, added server velocity sync for non-default `ThorMaceItemMixin` Riptide strengths, zeroed `HungerManager.exhaustion` during Poseidon water hunger protection, and allowed partial-stack Golden Time Shard pickup in `TimeCloneHandler`.

## 3.0.1 (Java 21)

### Thor revert and schema migration (`schemaVersion = 5`)
- Reverted Thor's soulbound mace back to Density V (`maceDensityLevel = 5`) and Fire Aspect II (`maceFireAspectLevel = 2`) in `PowerConfigs.Thor`. `schemaVersion = 5` updates untouched `schemaVersion = 4` defaults while keeping custom edits, and `/yp config reload` now refreshes online players' soulbound enchantments.
- Fixed Thor `onAttack` lightning damage getting swallowed by vanilla mace melee i-frames (`timeUntilRegen`), added Bleeding and 10-tick lightning hit cooldown checks, and added vanilla ground lift to `ThorMaceItemMixin` Riptide launches without delayed server velocity rubberbanding.

### Flight, VFX, freeze, and item fixes
- Fixed `2xSpace` cancelling Grimoire of Light takeoff/landing (`YPKeybinds` / `YPNetworking`), fixed the active flying pill state, and fixed Boots of the Sky landing not resetting flight state or recharging on the ground.
- Switched `VfxSpriteParticle` to the 5-arg `BillboardParticle` constructor so directional velocities aren't randomized, stopped 360° per-tick rotation flicker, and mapped Fallout Warrior's `RAD_GREEN` VFX to `"toxic"`.
- Replaced `ServerPlayerEntity.tick()` cancellation with `ServerPlayNetworkHandlerMixin.onPlayerMove` anchor locking plus velocity, attack, and ability blocking for Time Stop, Serious Punch, Ice Emperor, and Poseidon Tsunami.
- Blocked dropping (`Q` / cursor throw) and chest/hopper storage of soulbound items (Fire God's ember is still allowed in furnaces).
- Fixed `keepInventory`, armor-slot, and cancelled-death restoration in `ServerPlayerEntityMixin`.
- Fixed Fire God's survival potion ritual trigger (`PotionItemMixin` `@At("HEAD")`), blocked hiding artifacts in powered `ShelfBlock` hotbars, and lowered the artifact void-respawn threshold below bedrock (`bottomY - 16`) with generation checks.
- Fixed Shadow Archer disguise crosshair after `GameRenderer.updateCrosshairTarget` (including non-living interactables), fixed morph camera eye height via `Entity.getStandingEyeHeight`, implemented Bow Mode Punch II and Bleeding checks, and replaced Blaze/Ghast morph fireballs with attributed blasts that don't grief terrain.

### Power, UI, and command fixes
- Divinity Shield: Wired `shouldPreventShieldDisable` so axes can't disable Aegis of Divinity, moved reflect and burst charging to post-mitigation positive hits (`modifyPostMitigationDamage`), matched the Awakened `+2` dome movement barrier radius, and skipped ally projectiles.
- Ice Emperor, Illusionist, Kitsune, Time Warper, and Teleport Gambit: Fixed Ice Form attribute recovery after Grace/lockout and attributed Ice damage to the caster; fixed permanent `NoGravity` on disconnected or dimension-changing targets in Illusionist and Kitsune; added `DISGUISE_TAG`, line-of-sight, and pounce checks to Kitsune; fixed the Time Warper Time Domain exit bypass, unawakened `Shift+H` fallback, Portable Chunk temp-block/partial-swap safety, and `timeShardLifetimeTicks` despawn; gave each active Teleport Gambit Domain session its own platform and cleared dead visitor returns.
- Controls, Energy, Grimoire, and UI: Allowed free cancel/deactivate actions while Bleeding (`isCancelOrDeactivateAction`); validated targets, destinations, and domains before spending Energy; added `onGrimoireSuspend` and `onGrimoireResume` hooks; stopped passive awakenings from misfiring Ultimates on `Shift+V`; fixed narrow-screen Power Menu overlap/wrapping; cleared server confirmation when `PoseidonConfirmScreen` is cancelled.
- Systems and commands: Fixed full-HP respawn when `globalHealthEnabled = true`, unlocked awakenings when `rituals.enabled = false`, exempted Creative mode in `ServerPlayerInteractionManagerMixin`, allowed offline ally removal and rejected self-removal in `/yp alliance remove`, pruned expired invites on decline, and marked `/yp web_slingers give` items as soulbound.

## 3.0.0 (Java 21)

### 3-key controls (19 keys down to 5)
- Replaced 19 separate keybinds with 5 shared bindings:
  - `G` / `Shift+G`: primary ability and utility/toggle
  - `H` / `Shift+H`: secondary ability and combo/utility
  - `V` / `Shift+V`: ultimate and awakening (also toggles Grimoire of Light mode when held or active)
  - `2xSpace`: double-jump flight toggle (`Boots of the Sky` and `Grimoire of Light`)
  - `F6` (confirm destructive awakening) and `U` (3-tab power menu)
- In `YPNetworking`, pressing `Shift` with `G`, `H`, or `V` on a power that has no Sneak variant runs the base ability instead of dropping the input.

### Dual-path VFX engine
- Switched `VfxSystem.spawn` to per-player `ServerWorld.spawnParticles(player, effect, true, false, ...)` (same behavior as vanilla `/particle ... force`), so ability particles show up under Minimal particles and Sodium Extra.
- Updated `VfxEventPayload` and `ClientVfxSystem` to send geometric shapes (`SHOCKWAVE`, `TELEGRAPH`, `BEAM`, `HELIX`, `PILLAR`, `DOME`, `VORTEX`, `BURST`) spawning all 8 custom `yppowers:*` sprites (`frost_shard`, `foxfire_wisp`, `rune`, `web_strand`, `soul_wisp`, `spark`, `toxic_bubble`, `dust_ring`) with scaled camera shake and FOV punch.

### SMP rebalance (`schemaVersion = 4`)
- Retuned cooldowns, Energy costs (`6.0/s` regen), burst/reflect damage caps, sprint/flight speeds, Pocket Domain fight duration (`45s`), and awakening caps across all 17 powers. Existing abilities and the `v2.4.0` anti-dupe, Grace, Bleeding, and lifecycle protections stay in place.

## 2.4.0 (Java 21)

### Rebuild from `v2.1.1` and Java 21 port
- Rebuilt on top of `v2.1.1` using the modular `v2` layout without the old decompiled god-classes, with nested `config/yppowers.json` (`schemaVersion = 3` adding `rituals`, `awakenings`, and `artifacts`) and `yppowers_v2_*` world saves.
- Compiled for JDK 21 (`options.release = 21`, `JAVA_21` Mixin compatibility, bytecode major version `65`, `"java": ">=21"`) so it runs on Minecraft 1.21.11's default Java 21 runtime as well as Java 25.
- Added typed `AbilitySlot` (`0..19` wire IDs), `Power` awakening hooks, `FlightSystem` (coordinating all 5 flight sources), `TestModeSystem` (`/yp test <player> on|off|status`), and split commands (`YPCommands`, `PowerCommands`, `AllianceCommands`, `AdminCommands`).

### Rebuilt 1.19.14 features
- Rituals and 17 power awakenings (`P` + `F6` confirm): `RitualStore`, `RitualSystem`, and `AwakeningSystem` cover custom trials and active/passive awakenings for all 17 powers, including Fire God's Wither Ascendance + `WitherAscendanceSkullEntity` (`I`), Poseidon's Ocean Sink confirm UI, Teleport Gambit's Structure Warp GUI, GOAT's High-Speed Ram, Serious Punch's Omni-Punch, and advancements (`balright_bro`, `yummy_kebab`).
- World artifacts (`ArtifactStore`, `ArtifactSpawnSystem`, `GrimoireSystem`, `GauntletSystem`):
  - Grimoire of Light: unique world spawn, container/slot/hopper/frame/shelf/void hiding protection, flight, light beam, and skillset toggle (`J`).
  - Gauntlet of Darkness: unique vault spawn, Blackened mobs, and Dark Shockwave.
- Time Warper dimension and Portable Chunks (`TimeDomainManager`, `PortableChunkSystem`): `yppowers:time_domain`, block-conserving Capture Chunk (`M`), and Swap Chunk (`Z`) with forbidden-block filtering.
- Extra power moves: Stick of Deletion Position Swap (`X`), Kitsune Carry/Tunnel (`C`), Shadow Archer Special Arrows toggle (`J`), Arrow Swap (`Y`), and in-memory Bow Mode (`O`), Teleport Gambit Random Portal (`V`) and Structure Warp (`P`), and Divinity Stored Damage Reflect Burst.
- Client VFX, HUD, and 3-tab menu (`U` or `/yp guide`): 8 custom Minimal-safe particle types (`VfxParticles`, `VfxSpriteParticle`), `ClientVfxSystem` + `VfxCameraMixin` camera shake/FOV punch, `BOTTOM_RIGHT` HUD default, and tabs for Power & Rituals, Powers Guide, and HUD Settings.

### Bug and exploit fixes
- Mixins and combat: added re-entrant ThreadLocal damage-source stacks in `LivingEntityMixin` and `PlayerEntityMixin`; returned `false` via `cir.setReturnValue(false)` for elemental immunities, allies, friendly minions, and Grace; attributed Lightning channeler kills and combat tags; switched infinite fuel in `AbstractFurnaceBlockEntityMixin` to 16-bit `Short.MAX_VALUE`; added Time Domain and Pocket Domain block protection in `ServerPlayerInteractionManagerMixin`.
- Anti-dupe and world protection: made Portable Chunk capture cut source blocks and skip liquids, multi-part, indestructible, vault, spawner, beacon, and heavy-core blocks; made Shadow Archer Bow Mode in-memory so bows aren't mutated or duped; made temporary Ice Emperor blocks unbreakable; made Ghast Cannon and Wither Skull explosions respect Grace, alliances, and protected domains; kept malformed `YPConfig` files from being overwritten on load.
- PvP, Grace, and lifecycle: cancelled freezes (`FreezeSystem.clearAllWithSync`), flight, domains, beams, pools, Time Stop, Black Holes, Helldive, and minions during Grace; added bidirectional combat-tag checks to alliance commands; blocked infinite-reflect `StackOverflowError` loops on Divinity Shield (`DamageTypes.THORNS` + ThreadLocal); made `SummonSystem` tracking safe across chunk unloads; wired `onDeath`/`onDisconnect`/`onRemove`/`onServerStopped` cleanup across all 17 powers; fixed `YPPowersGuideScreen` button layering and `ShadowArcherMorphScreen` pagination.

## 2.3.0

### Architecture
- Split the `1.19.14` codebase into modular packages while keeping compatibility with flat `config/yppowers_config.json` and existing world saves (`yppowers_data`, `yppowers_alliances`, `yppowers_energy`, Time Domain, Portable Chunks, and Gambit cooldowns):
  - `core/`: `AbilityKey`, `HudPill`, and `PowerRegistry`.
  - `system/`: `CombatTagSystem`, `EpicVfx`, `PowerCombatUtil`, `SummoningVfx`, `SummonTuning`, `TargetingUtil`.
  - `progression/`: `RitualManager` and `AwakeningManager`.
  - `artifact/`: `ArtifactSpawnManager`, `GrimoireOfLight*`, and `GauntletOfDarkness*`.
  - `power/<name>/`: separate sub-packages for all 17 powers (`shadowarcher/`, `timewarper/`, `iceemperor/`, `teleportgambit/`, `firegod/`, etc.) instead of `power/impl/`.
  - `command/`: `YPCommands`, `PowerCommands`, `AllianceCommands`, and `AdminCommands` (including `/yp cooldown clear <player>`).
  - `network/`: `HudSnapshot` and `HudSyncService`.

### HUD and power menu
- `YPHudOverlay` now shows live ability/toggle pills below the framed 10-spark Energy panel, with draining cooldown bars, actual rebound key labels from Minecraft Controls, power accent colors, an awakening cooldown pill, and a red draining combat timer banner (toggle with `energy_hud_show_cooldown_pills` in `config/yppowers_config.json`).
- 3-tab power menu (`U` or `/yp guide`):
  1. Power & Rituals: ritual progress, awakening status/cooldown, Grimoire status, and Ice/Spirit/Shadow Archer selectors.
  2. Powers Guide (17): browse all 17 powers, passives, moves, and awakenings with your live bound key labels.
  3. HUD Settings: toggle the Energy HUD and cooldown pills, pick anchor corners (`BOTTOM_RIGHT` default), and adjust X/Y offsets with live preview.

### Exploits and bug fixes
- Portable Chunk Storage: blocked copying/clearing Bedrock, End Portals, Vaults, Spawners, Heavy Cores, and Command/Structure blocks; stripped container `BlockEntity` contents during `captureReplica` (closing 20x item/chest duplication while keeping Swap chest transfers); added a 5-failure recovery abort cap to stop server-wide journal lockups.
- Teleport Gambit and Time Warper: removed real `Blocks.BEACON` placement from Teleport Gambit Domain (particles only); fixed `EndPortalBlockMixin` to block all entities (mobs, items, pets, players) from entering The End through temporary Gambit gateways; disabled equipment drops on Time Clones and Fallout Warrior minions; blocked putting the Grimoire of Light inside bundles or shulkers; blocked hiding artifacts in Armor Stands, Allays, Decorated Pots, Chiseled Bookshelves, cursor stacks, double chests, and Ender Chests.
- Domains and block protection: blocked cross-domain portal stacking (`time_domain` ↔ `teleport_gambit`), added build-limit, world-border, and `TimeWarperDomainManager.mayModifyBlock` checks to block-modifying powers (Grimoire Beam, Awakening Omni-Punch, Spatial Erasure, Kitsune Tunneling, Spidey Cobwebs, Ice Emperor Trail, Teleport Pads, Shadow Archer TNT), and restored prior Spatial Erasure blocks on re-cast.
- PvP, Grace, and cooldowns: stopped summoned mobs (`yppowers_owner_*` and rogue Frost Guards) from targeting or hurting players during Grace; cancelled active Grimoire Beams, Grimoire Flight, Time Stops, Black Holes, Illusionist Grips/Pulls, Kitsune Transformations/Foxfire DoT, Spidey Web Swings, and awakening passives during Grace; enforced Grace, Grimoire, and Bleeding checks on `keyType == 11, 13` (Swap / Gambit Portal) and `keyType == 19` (Kitsune Carry).
- Switched Thor lightning to cosmetic bolts with attributed damage, attributed AoE/DoT/projectile/minion abilities via `indirectMagic(player, player)`, updated `PowerCombatUtil.canHarm` (skipping Spectators, allies, friendly minions, and morph disguises while letting rogue Frost Guards fight), and made offline-owner alliance checks safe in `MobEntityMixin` and `LivingEntityMixin`.
- Stopped death and disconnect from resetting power cooldowns, rejected dead/removed players in C2S gameplay packets and Energy spends, made `ThorMaceItemMixin` enforce `PowerType.THOR`, Grace, Bleeding, and server-side launch, and fixed overlapping flight bugs across Grimoire Flight, Wither Ascendance, Shadow Archer Morph, Boots of the Sky, and Illusionist Cloud Flight (which now enforces its configured duration).
- Fixed GOAT Overdrive + Sprint negative/zero speed freeze (`GoatPower.computeOverdriveSpeedBonus`) and cleared Overdrive, damage debt, and Bleeding on death or power switch.
- Fixed Poseidon zero-cooldown Tsunami spam and the shield drop check.
- Stopped Spirit Channeler from consuming Bones, Prismarine Shards, or Phantom Membranes for already-unlocked forms, and fixed Fallout Warrior summoning when `fallout_minions_per_cast` > 3.
- Made `ShadowArcherMorphRegistry` thread-safe (`ConcurrentHashMap` + atomic list swap), removed dead `WorldMixin`, fixed Nether ceiling structure arrivals in Teleport Gambit Awakening, excluded bosses from Kitsune Carry and Illusionist Grip, prevented Spidey Web Swing wall-clipping, fixed Kitsune carried-passenger `NoGravity` leaks on disconnect, and wired `SERVER_STOPPING` / `SERVER_STOPPED` cleanup hooks across all powers and subsystems.

## 2.2.1

### Compatibility
- Lowered the compile target, Mixin compatibility level (`JAVA_21`), and `fabric.mod.json` requirement from Java 25 to Java 21 (classfile major version `65`), so the mod runs on both Minecraft 1.21.11's default Java 21 and newer JVMs like Java 25.

## 2.2.0 (Java 25)

### 1.19.14 content and legacy architecture
- Restored the legacy architecture and flat `config/yppowers_config.json` (`PowerManager`, `EnergyManager`, `AllianceManager`, `YPConfig`) compiled for Java 25 (`compatibilityLevel: JAVA_25`, `"java": ">=25"`).
- Rituals and awakenings (`P`): ritual trials (`RitualManager`) and awakening ultimates (`AwakeningManager`) for all 17 powers, including Fire God Wither Ascendance + Skull Volley (`I`), GOAT high-speed ramming, Poseidon Sink confirm UI, Teleport Gambit structure teleport GUI, and destructive-action confirm (`F6`).
- World artifacts (`ArtifactSpawnManager`): Grimoire of Light (visuals, flight, light beam, skillset toggle `J`) and Gauntlet of Darkness (vault spawning, Blackened mobs, custom tint renderer).
- Time Warper private dimension and Portable Chunks: `yppowers:time_domain`, Chunk Duping Domain (`M`), and Portable Chunk Swap (`Z`).
- Extra moves and VFX: Kitsune Carry/Mount/Tunnel (`C`), Stick of Deletion Swap (`X`), Shadow Archer Special Arrows toggle (`J`), Swap With Latest Arrow (`Y`), Bow Enchant Swap (`O`), and first/third-person disguise camera mixins; Teleport Gambit Random Portals; Divinity stored damage/reflect.
- Client VFX engine: 8 custom particle types/textures (`dust_ring`, `foxfire_wisp`, `frost_shard`, `rune`, `soul_wisp`, `spark`, `toxic_bubble`, `web_strand`), client `VfxManager`, camera shake and FOV punch, and custom advancements (`balright bro`, `Yummy Kebab`).
- Power Menu (`U`) and Test Mode (`/yp test`).

### Carried forward from `v2.1.x`
- Anti-combat-log timer (30s default): server-side PvP tagging (`CombatTagManager`), kills combat-loggers (keeping soulbound items), broadcasts in chat, blocks mid-fight alliance edits, clears on death or `/grace`, adds `/yp combat clear <player>`, and shows a draining red HUD banner.
- Consent-based alliance invites: `/yp alliance invite|add|accept|decline|remove|list` with 60s invites, clickable `[Accept]` and `[Decline]` buttons, and cached offline ally names.
- Anchorable HUD: defaults to `BOTTOM_RIGHT` (avoiding Simple Voice Chat), live HUD Settings tab in the `U` menu (`/yp guide`), Power Badge + Grace/Grimoire chip, 10-spark Energy bar, and stays visible under F3.
- Minimal-safe particles: all 301 server particle calls (`force=true, important=true`), client `VfxManager` spawns, and all 8 custom `VfxParticles` show up even on Minimal particles.
- Added `/yp config reload`, `/yp power list`, and `/yp guide`.

## 2.1.1

### VFX
- All power particles (`VfxSystem`, GOAT sprint wake, Serious Punch tunnel blasts) now spawn with `force = true` and `important = true`, so ability effects still show up when Minecraft Video Settings → Particles is set to Minimal or Decreased.

## 2.1.0

### Security and PvP
- Anti-combat-log timer (30s default):
  - Hitting another non-allied player (directly, with projectiles, lightning, or summoned minions) tags both players in combat for 30 seconds (`config/yppowers.json` → `combat`).
  - Logging out while tagged kills the player (keeping soulbound items via normal death handling) and broadcasts a message in chat.
  - Shows a red `COMBAT <time> — DO NOT LOG OUT` banner with a draining bar on the HUD.
  - Blocks alliance invites, accepts, and removals mid-fight (`blockAllianceChangesInCombat`), ignores PvE, allies, Creative, Spectator, and Grace, clears on death or `/grace`, and adds `/yp combat clear <player>` for operators.
- Consent-based alliance invites: fixed the force-ally PvP exploit. `/yp alliance invite <player>` (or `/yp alliance add <player>`) now sends a 60-second invite with clickable `[Accept]` and `[Decline]` buttons (`/yp alliance accept <player>` / `/yp alliance decline <player>`).

### HUD and UI
- HUD ability pills and the Power Guide now show each player's actual rebound keys from Minecraft Controls instead of hardcoded defaults.
- `CooldownSystem` now stores max cooldown durations alongside remaining ticks and draws draining progress fills inside cooling-down HUD pills.
- Added the Power Guide and HUD Settings screen (`P` or `/yp guide`):
  - Powers Guide tab: browse all 17 powers, passives, and abilities with your live bound keys (opens to your current power).
  - HUD Settings tab: toggle the Energy bar and power panel, pick anchor presets (`TOP_LEFT`, `TOP_RIGHT`, `TOP_CENTER`, `BOTTOM_LEFT`, `BOTTOM_RIGHT`), adjust X/Y offsets with live preview, and save straight to `config/yppowers.json`.

## 2.0.0 (Java 25 / Fabric 1.21.11)

### Architecture
- Rebuilt the mod with a thin `YPPowersMod` / `YPPowersClient` entry point instead of power-specific switch cascades.
- Replaced `PowerManager`, `EnergyManager`, the flat 674-line `YPConfig`, and magic integer keybinds (`0..9`) with:
  - Typed `PowerId`, `AbilitySlot`, `AbilitySpec`, `PowerRegistry`, and per-power NBT bags in `PlayerDataStore` (`yppowers_v2_players`).
  - Dedicated subsystems: `EnergySystem`, `CooldownSystem`, `FreezeSystem`, `SummonSystem`, `SoulboundItemSystem`, `TempBlockSystem`, `AllianceSystem`, `GraceSystem`, `GlobalHealthSystem`, `CombatUtil`, and `VfxSystem`.
  - Nested JSON config (`config/yppowers.json`) with `/yp config reload`.
  - Sub-packaged implementations for `timewarper/`, `shadowarcher/`, `iceemperor/`, and `teleportgambit/`, plus modules for all 17 powers.

### UX
- Added a Power and Cooldown HUD above the 10-spark Energy bar with the player's Power Badge, active Form/Mode/Shard/Flight chip, Grace/Lockout indicators, and cooldown/toggle pills.
- Overhauled the Shadow Archer Morph Screen with category tabs (`All`, `Flying`, `Aquatic`, `Nether`, `Overworld`, `Boss`), live search, unlock count, unlocked-first sorting, and one-click Human return.
- Added `/yp power list`, `/yp energy get`, `/yp cooldown clear`, and `/yp config reload`.

### Bug fixes
- Fixed `ThorMaceItemMixin` to enforce `PowerId.THOR` ownership and Grace gating on both client prediction and server execution.
- Removed the old `WorldMixin` heavy-core hooks.
- Fixed offline-owner alliance resolution in friendly-minion combat/AI checks and `/yp alliance list` (shows cached offline names without trailing commas).
- Rolls back temporary blocks on server shutdown via `TempBlockSystem`.
- Added JUnit 5 tests covering Config, Energy, Cooldowns, Alliances, RewindHistory, PowerId/AbilitySlot, and MorphRegistry.
