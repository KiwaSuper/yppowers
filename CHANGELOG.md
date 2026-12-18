# Changelog

## 3.1.1 — Illusionist Cloud Flight (Java 21)

### Illusionist (`IllusionistPower`)
- **Replaced Celestial Pull (V)** with **Cloud Flight (V toggle)**:
  - **Cloud Flight**: Toggleable personal flight (`allowFlying` / `flying`). Costs `cloudFlightEnergyCost` Energy (default 40) to activate, then drains `cloudFlightUpkeepPerSecond` Energy per second (default 2). Automatically ends on Energy depletion, Grace, death, disconnect, power removal, or Grimoire Mode entry. Grants Slow Falling for 60 ticks when deactivated.
  - **Energy refund**: Toggling Cloud Flight off is always free (no cooldown, no cost).
  - **HUD**: Status chip shows **"Cloud Flight ON"** while active; HUD entry shows as a toggle ability.
- **Retained**: Spatial Erasure (3x3x3 block erase, G), Psychokinetic Grip (H grab, B throw, R distance adjust), passive item/XP pull, and Awakening Slow Falling.
- **World-state compatibility**: Legacy `CelestialPull` hollow-moon code retained internally (not exposed as a player ability) so existing `CelestialPull` server state can still clean up on shutdown/disconnect.
- **Config**: Added `cloudFlightEnergyCost` (default 40), `cloudFlightUpkeepPerSecond` (default 2), and `cloudFlightCooldownTicks` (default 100) under `powers.illusionist`. Legacy `celestialPull*` config fields preserved for migration.

## 3.1.0 — Clean Remake, Self-Help, Dual Awakening & Full-Codebase Audit Hardening (Java 21)

### Core Progression, Self-Help & Dual Awakening Unlock
- **Self-Help Power Assignment**: Added `/yp self-help enable|disable|status`, `/yp self-help <power>` (one-time per player, blocked while in Grimoire Mode, immediate HUD sync), and `/yp self-help reset <player>`.
- **Dual-Path Awakening Unlock**: Awakenings for all 17 powers can now be permanently unlocked either by completing the power's Ritual **or** by carrying the Grimoire of Light and pressing `Shift+V` (including passive and `Shift+V`-bound powers, resolved cleanly before Grimoire Mode hand-toggle); short-circuited Ritual progress tracking once already unlocked.

### Power Updates & Remakes
- **Shadow Archer (`Duskfall` Bow, Mob Dominion & Mob Riding)**: Remade `duskfall_bow` as a real unbreakable `BowItem` with custom shadow-violet bow + 3 pulling textures/models and lang entry; capped passive Mob Dominion at 16 non-boss/non-tamed mobs with `shouldMobIgnore` and full Grace/death/disconnect/Grimoire cleanup; restricted active Mob Riding (`Shift+V`) to valid non-boss `MobEntity` targets; hardened Arrow Swap ceiling/box safety, finite refreshing morph Invisibility, and orphan disguise sweeping.
- **Poseidon (Ocean Sink Hardening & Trident Anti-Dupe)**: Fixed all-4-quadrant chunk bounds (`computeChunkBounds`), surface max-Y scanning across loaded chunks, direct `AwakeningConfig.poseidonSinkRadius` (`8..128`, default `64`), `NOTIFY_ALL` fluid/block updates, `TimeDomainManager` / world-border checks, Grace/death/disconnect cleanup, expanding-shell `hasNearbyWater` without forced chunk loads, and in-flight thrown Trident detection before re-issuing.
- **The GOAT**: Retained `+2.4` Step Height and gap-sprint leaping (with 6-tick leap debounce), implemented passive **High-Speed Ram** Awakening (entity ramming, `yummy_kebab` advancement credit, and safe hardness-gated block smashing), fixed Overdrive debt repayment across i-frames, and preserved health across Grimoire toggles.
- **Fallout Warrior**: Delegated Toxic Bomb cooldown/Energy/TestMode to `AwakeningSystem`, wired `falloutMinionHealthMultiplier` / `falloutMinionDamageMultiplier` into `summonSquad`, and cleaned up toxic pools and dead/spectator ticks.
- **Spidey & Boots of the Sky**: Retained Spidey passive Regeneration II + sprint wall-climbing (with elytra guard and `fallDistance` reset) plus unbreakable Auto-MLG cobwebs and Spider Dive fall safety; retained Boots of the Sky `FLY_INTO_WALL` immunity while gliding without wiping player-applied boot enchantments.

### Whole-Codebase Security, Lifecycle & Client Audit Pass
- **Core Lifecycle, Mixins & Anti-Dupe**: Prevented server shutdown from punishing combat-tagged players (`CombatTagSystem.markServerStopping()`); added `ShulkerBoxSlotMixin`, `FurnaceFuelSlotMixin`, and `SlotStorageGuard` to block artifact/soulbound container storage and restrict Ember fuel strictly to furnace fuel slots; blocked hopper extraction of Time Shards / Golden Time Shards (`HopperBlockEntityMixin`); moved `ProjectileEntityMixin` interception to `hitOrDeflect` so subclass `onCollision` effects cannot bypass Grace/Alliances/Divinity Shield; preserved natural health regeneration in `HungerManagerMixin`; fixed `ServerWorldMixin` frozen passenger ticking & hurt i-frame decay, `MobEntityMixin` Brain memory aggro clearing, `CombatUtil` landed-hit tracking for `onAttack`, `SoulboundItemSystem` pending-recovery persistence (`SoulboundPendingAccess`), and `FlightSystem.reconcileOnJoin`.
- **Global Systems, Powers & Domains**: Enforced Grimoire Light Beam Energy costs, regen pausing during Grimoire Mode, and current-generation artifact checks; clamped `ArtifactSpawnSystem` inside WorldBorder & build height; hardened `TempBlockSystem` against overlap clobbering and multi-block dupes; swept orphaned post-restart summons (`SummonSystem`); fixed `CooldownSystem` cross-tier overwrites and `YPConfig` reload parse-error preservation; prevented permanent `NoGravity` leaks in `IllusionistPower`/`KitsunePower` on disconnect, replaced Hollow Moon `FallingBlockEntity` with `BlockDisplayEntity`, disabled bed spawn/sleep in `tg_domain_type.json` and `time_domain_type.json`, hardened Pocket/Time Domain traps, `PortableChunkSystem`, `TimeCloneHandler` Golden Time Shards, `BlackHoleHandler`, `ThorPower` lightning immunity, and `DivinityShieldPower` dome/reflect checks.
- **Client Rendering, UI & Regression Tests**: Fixed frozen armor/feature black tint (`FrozenPlayerFeatureTintMixin`), point-blank morphed Shadow Archer targeting (`ShadowArcherCrosshairMixin`), `TimeCloneSkinManager` async generation lock & `64x32` skin remapping, live HUD preview background blur, Guide detail scrolling and `PowerGuideData` accuracy (`YPPowersGuideScreen`), `PoseidonConfirmScreen` `removed()` cancellation, Lava fog/FOV punch/Creative jump-key edge detection, and added `BugfixAuditRegressionTest`.

## 3.0.2 — Pre-Rebalance Numbers Revert & Deep Audit Bug-Fix Pass (Java 21)

### Pre-Rebalance Numbers Revert & Automatic Migration (`schemaVersion = 6`)
- Restored `EnergyConfig` (`regenPerSecond = 5.0`, `defaultPrimaryCost = 10.0`, `defaultSecondaryCost = 15.0`, `defaultTertiaryCost = 20.0`, `defaultAlternateCost = 5.0`), all 17 `PowerConfigs.*` blocks, and hardcoded power constants (`GoatPower` `+10.0` Max Health, `SeriousPunchPower` `25.0` radius / `13.0f` dmg / Weakness II / `30t` stun / Strength III, `PoseidonPower` `1.20×` water damage, `DomainManager` `60s` Pocket Domain, `SpecialArrowHandler` Railshot `10` stacks / `5` pierce, `StickOfDeletionPower` `2.8×` launch, `SpideyPower` `1.30×` Rage, `ThorPower` `6.5f`/`5.0f` lightning, `IllusionistPower` `480` Hollow Moon blocks) back to their pre-rebalance `v2.1.1` defaults while keeping `v3.0.1`'s playable Ritual, Awakening, and Artifact defaults.
- Added `schemaVersion = 6` migration in `YPConfig` to automatically restore untouched `v4`/`v5` default values across `energy` and all 17 `powers.*` blocks while preserving any server-customized overrides, and widened clamps on `AwakeningConfig.gambitStructureCooldownSeconds` (`86400`) and `ArtifactConfig.gauntletInfluenceRadius` (`128.0`).

### High-Severity Security, Stability & Gameplay Fixes
- **FreezeSystem & Network Hardening**: Added `FreezeNetworkAccess` + `ServerPlayNetworkHandlerMixin` floating-tick clearing, pending-teleport gating (stopping teleport-ID storms and false "Kicked for flying" disconnects), and `onVehicleMove` locking; added 6-tick knockback grace for Tsunami & Serious Punch so knockback visibly displaces targets before anchoring; updated frozen anchors on Time Warper Global Rewind (`FreezeSystem.updateAnchor`); gated `MorphRequestPayload`, `PoseidonConfirmPayload`, `StructureTeleportPayload`, `ThorMaceHook`, and Fabric interact/attack callbacks while frozen.
- **Inventory, Bundle & Soulbound Anti-Dupe**: Added `BundleItemMixin` to block storing World Artifacts and soulbound items in Bundles; extended `ArtifactSpawnSystem` entity/block/Shelf guards to protect soulbound items as well; tracked Fire God's furnace-placed Ember of the Undying Flame (`YPOwnerUuid` + `SlotMixin`) to strip old furnace copies before re-minting; added `ServerPlayerEntityMixin` `yppowers$pendingRecovery` queue drained on `tick` (and preserved across death) so full-inventory screen-close drops never delete soulbound items.
- **Server-Side Movement, Projectiles & Kitsune**: Updated `GoatPower` (High-Speed Ram & sprint wake) and `SpideyPower` (Auto-MLG) to check `player.getMovement()` alongside `getVelocity()`, and cleared Spidey `WebCloud`s during Grace; exempted `PotionEntity`, `EnderPearlEntity`, `ExperienceBottleEntity`, and `FishingBobberEntity` from `ProjectileEntityMixin` ally/Grace cancellation and bounced `TridentEntity` instead of discarding Loyalty III Tridents; sent `SyncMorphViewPayload` for Giant Kitsune (fixing first-person occlusion & crosshair raycasts), added `onGrimoireSuspend`, and gated Fox Tunnel with a `40t` cooldown, soft non-fluid block check, and pre-spend validation.

### Medium & Low Audit Fixes
- **Grimoire, Reset & Awakening UI**: Called `power.onGrimoireResume(player)` when Grimoire Mode auto-disables on item loss (`GrimoireSystem`); added `TeleportGambitPower.onGrimoireSuspend`; prevented `/yp reset` from re-granting gear while in Grimoire Mode; fixed Ice Emperor & Kitsune passive Awakening UI/HUD flags (`hasActiveAwakening()` in `YPNetworking`, `RitualSystem`, and `YPPowersGuideScreen`).
- **Powers & Mixins**: Blocked Poseidon `Ocean Sink` in Nether / water-evaporating dimensions (`EnvironmentAttributes.WATER_EVAPORATES_GAMEPLAY`); excluded Creative players in `CombatUtil.canHarm`; exempted Test Mode from Boots of the Sky flight charge/Energy drain; pre-validated Shadow Archer Enderman morph teleport destinations before spending Energy/cooldown; repaired missing arena blocks in `DomainPlatformBuilder`; added server velocity sync for non-default `ThorMaceItemMixin` Riptide strengths; zeroed `HungerManager.exhaustion` while Poseidon water hunger protection is active; allowed partial-stack Golden Time Shard pickup in `TimeCloneHandler`.

## 3.0.1 — Thor Density V Revert & Comprehensive Bug-Fix Pass (Java 21)

### Thor Revert & Schema Migration (`schemaVersion = 5`)
- Reverted Thor's soulbound mace back to **Density V** (`maceDensityLevel = 5`) and **Fire Aspect II** (`maceFireAspectLevel = 2`) in `PowerConfigs.Thor` (`schemaVersion = 5` automatically upgrades `schemaVersion = 4` default values while keeping custom edits intact, and `/yp config reload` now refreshes online players' soulbound enchantments).
- Fixed Thor `onAttack` lightning damage being swallowed by vanilla mace melee i-frames (`timeUntilRegen`), added Bleeding + 10-tick lightning hit cooldown guards, and added vanilla ground lift on `ThorMaceItemMixin` Riptide launch without delayed server velocity rubberbanding.

### Critical Gameplay, Controls, VFX & Mixin Fixes
- **Grimoire & Boots Flight**: Fixed `2xSpace` cancelling Grimoire of Light takeoff/landing (`YPKeybinds` / `YPNetworking`) and accurate active flying pill state; fixed Boots of the Sky landing not resetting active flight state/recharging on the ground.
- **Custom VFX & Particles**: Switched `VfxSpriteParticle` to the 5-arg `BillboardParticle` constructor so directional geometric velocities aren't randomized, stopped 360° per-tick rotation flicker, and mapped Fallout Warrior's `RAD_GREEN` VFX to `"toxic"`.
- **Freeze & Stun Enforcement**: Replaced ineffective `ServerPlayerEntity.tick()` cancellation with `ServerPlayNetworkHandlerMixin.onPlayerMove` anchor locking + velocity/attack/ability blocking across Time Stop, Serious Punch, Ice Emperor, and Poseidon Tsunami.
- **Soulbound Dupe/Loss & Artifact Containment**: Blocked dropping (`Q`/cursor throw) and chest/hopper storage of soulbound items (keeping Fire God's infinite-fuel ember allowed in furnaces), fixed `keepInventory`/armor-slot/cancelled-death restoration in `ServerPlayerEntityMixin`, fixed Fire God's survival potion ritual trigger (`PotionItemMixin` `@At("HEAD")`), blocked powered `ShelfBlock` hotbar artifact hiding, and lowered artifact void-respawn threshold below bedrock (`bottomY - 16`) with generation validation.
- **Shadow Archer Fixes**: Repaired disguise crosshair after `GameRenderer.updateCrosshairTarget` (including non-living interactables), fixed morph camera eye height via `Entity.getStandingEyeHeight`, implemented Bow Mode `Punch II` + Bleeding check, and replaced Blaze/Ghast morph griefing fireballs with safe attributed blasts.

### Power, Progression, UI & Command Fixes
- **Divinity Shield**: Wired `shouldPreventShieldDisable` so axes cannot disable Aegis of Divinity, moved reflect & burst charging into post-mitigation positive-damage hits (`modifyPostMitigationDamage`), matched Awakened `+2` dome movement barrier radius, and skipped ally projectiles.
- **Ice Emperor, Illusionist, Kitsune, Time Warper & Teleport Gambit**: Fixed Ice Form attribute recovery after Grace/lockout and attributed Ice damage to the caster; fixed permanent `NoGravity` on disconnected/dimension-changed targets in Illusionist/Kitsune; added `DISGUISE_TAG` & line-of-sight/pounce checks on Kitsune; fixed Time Warper Time Domain exit bypass + unawakened `Shift+H` fallback + Portable Chunk temp-block/partial-swap safety + `timeShardLifetimeTicks` despawn; allocated isolated Teleport Gambit Domain platforms per active session and cleared dead visitor returns.
- **Controls, Bleeding, Energy, Grimoire & UI**: Allowed free cancel/deactivation actions while Bleeding (`isCancelOrDeactivateAction`); validated targets/destinations/domains before spending Energy; added clean `onGrimoireSuspend`/`onGrimoireResume` hooks; stopped passive awakenings from misfiring Ultimates via `Shift+V`; fixed narrow-screen Power Menu overlap/wrapping; cleared server confirmation on `PoseidonConfirmScreen` cancel.
- **Systems & Commands**: Fixed full-HP respawn with `globalHealthEnabled = true`, unlocked Awakenings when `rituals.enabled = false`, exempted Creative mode in `ServerPlayerInteractionManagerMixin`, supported offline ally removal & rejected self-removal in `/yp alliance remove`, pruned expired invites on decline, and marked `/yp web_slingers give` as soulbound.

## 3.0.0 — Compact 3-Key Controls, Dual-Path VFX Engine & SMP Rebalance (Java 21)

### Compact 3-Key Control Scheme (19 Keys → 5 Keybinds)
- Consolidated 19 separate keybinds down to **5 clean universal bindings**:
  - **`G` / `Shift+G`**: Primary Ability & Primary Utility/Toggle
  - **`H` / `Shift+H`**: Secondary Ability & Secondary Combo/Utility
  - **`V` / `Shift+V`**: Ultimate & Awakening (also toggles **Grimoire of Light Mode** when held or active)
  - **`2xSpace`**: Double-jump Flight toggle (`Boots of the Sky` & `Grimoire of Light`)
  - **`F6`** (Destructive Awakening Confirmation) & **`U`** (3-Tab Power Menu)
- Added **Smart Sneak Fallback** in `YPNetworking`: holding Shift on a power without a Sneak variant cleanly executes its base `G`/`H`/`V` ability instead of dropping inputs during PvP.

### Rebuilt Dual-Path VFX Engine (Fixes Minimal / Sodium Extra Visibility)
- Switched `VfxSystem.spawn` to per-player `ServerWorld.spawnParticles(player, effect, true, false, ...)` matching vanilla `/particle ... force`, resolving invisible ability particles under **Minimal** and **Sodium Extra** settings.
- Upgraded `VfxEventPayload` and `ClientVfxSystem` to broadcast geometric VFX shapes (`SHOCKWAVE`, `TELEGRAPH`, `BEAM`, `HELIX`, `PILLAR`, `DOME`, `VORTEX`, `BURST`) spawning all **8 custom `yppowers:*` sprites** (`frost_shard`, `foxfire_wisp`, `rune`, `web_strand`, `soul_wisp`, `spark`, `toxic_bubble`, `dust_ring`) alongside scaled camera shake & FOV punch.

### Rebalanced Survival + PvP Utility SMP Tuning (`schemaVersion = 4`)
- Rebalanced cooldowns, Energy costs (`6.0/s` regen), capped burst/reflect damage, sprint/flight speeds, Pocket Domain fight duration (`45s`), and Awakening caps across all 17 powers while preserving every original ability and all `v2.4.0` anti-dupe, Grace, Bleeding, and lifecycle protections.

## 2.4.0 — Clean-Slate Rebuild from v2.1.1 (Java 21) + Rebuilt 1.19.14 Content & Full Security Audit

### Clean-Slate Architecture & Java 21 Port
- **Rebuilt cleanly on top of `v2.1.1`** — pure modular `v2` architecture with zero legacy decompiled god-classes, clean nested `config/yppowers.json` (`schemaVersion = 3` with `rituals`, `awakenings`, and `artifacts` blocks), and clean structured `yppowers_v2_*` world saves.
- **Java 21 Target (`>=21`)**: Compiled with JDK 21 (`options.release = 21`, `JAVA_21` Mixin compatibility, bytecode major version `65`) for out-of-the-box compatibility on Minecraft 1.21.11's default Java 21 runtime as well as Java 25.
- **Unified Core & Systems**:
  - Typed `AbilitySlot` (`0..19` wire IDs), `Power` Awakening hooks, `FlightSystem` (coordinated flight across all 5 flight sources), and `TestModeSystem` (`/yp test <player> on|off|status`).
  - Split command tree (`YPCommands`, `PowerCommands`, `AllianceCommands`, `AdminCommands`).

### Rebuilt 1.19.14 Features (Written Cleanly From Scratch)
- **Rituals & 17 Power Awakenings (`P` + `F6` Destructive Confirmation)**: Clean `RitualStore`, `RitualSystem`, and `AwakeningSystem` supporting custom Ritual trials and active/passive Awakenings for all 17 powers, including Fire God's **Wither Ascendance** + `WitherAscendanceSkullEntity` (`I`), Poseidon's **Ocean Sink** confirmation UI, Teleport Gambit's **Structure Warp** GUI, GOAT's **High-Speed Ram**, Serious Punch's **Omni-Punch**, and advancements (`balright_bro`, `yummy_kebab`).
- **World Artifacts (`ArtifactStore`, `ArtifactSpawnSystem`, `GrimoireSystem`, `GauntletSystem`)**:
  - **Grimoire of Light**: World-unique spawning, anti-hiding container/slot/hopper/frame/shelf/void protection, custom flight, light beam, and skillset toggle (`J`).
  - **Gauntlet of Darkness**: World-unique vault spawning, Blackened mob creation, and Dark Shockwave.
- **Time Warper Private Dimension & Portable Chunks (`TimeDomainManager`, `PortableChunkSystem`)**: `yppowers:time_domain`, safe block-conserving **Capture Chunk** (`M`), and **Swap Chunk** (`Z`) with forbidden-block filtering.
- **Expanded Power Moves**: Stick of Deletion **Position Swap** (`X`), Kitsune **Carry/Tunnel** (`C`), Shadow Archer **Special Arrows toggle** (`J`), **Arrow Swap** (`Y`), and in-memory **Bow Mode** (`O`), Teleport Gambit **Random Portal** (`V`) and **Structure Warp** (`P`), and Divinity **Stored Damage Reflect Burst**.
- **Client VFX, HUD & 3-Tab Power Menu (`U` or `/yp guide`)**: 8 custom Minimal-safe particle types (`VfxParticles`, `VfxSpriteParticle`), `ClientVfxSystem` + `VfxCameraMixin` camera shake/FOV punch, `BOTTOM_RIGHT` HUD default, and 3-tab Power Menu (Power & Rituals, Powers Guide, HUD Settings).

### Multi-Pass Bug & Exploit Audit Hardening
- **Mixins & Combat Safety**: Re-entrant ThreadLocal damage-source stack in `LivingEntityMixin` and `PlayerEntityMixin`; `cir.setReturnValue(false)` for elemental immunities, allies, friendly minions, and Grace; Lightning channeler kill/combat-tag attribution; safe 16-bit `Short.MAX_VALUE` infinite fuel in `AbstractFurnaceBlockEntityMixin`; full Time Domain & Pocket Domain block protection in `ServerPlayerInteractionManagerMixin`.
- **Anti-Dupe & World Integrity**: Block-conserving Portable Chunk capture (cuts source blocks, forbids liquids/multi-part/indestructible/vault/spawner/beacon/heavy-core blocks); in-memory Shadow Archer Bow Mode (never mutates/dupes bows); unbreakable temporary Ice Emperor blocks; safe Ghast Cannon & Wither Skull detonation respecting Grace, alliances, and protected domains; non-destructive `YPConfig` loader on malformed JSON.
- **PvP, Grace & Lifecycle Cleanup**: Full Grace cancellation across freezes (`FreezeSystem.clearAllWithSync`), flights, domains, beams, pools, Time Stop, Black Holes, Helldive, and minions; bidirectional combat-tag checks on alliance commands; infinite-reflect `StackOverflowError` guard on Divinity Shield (`DamageTypes.THORNS` + ThreadLocal); chunk-unload-safe `SummonSystem` tracking; complete `onDeath`/`onDisconnect`/`onRemove`/`onServerStopped` cleanup across all 17 powers; and fixed `YPPowersGuideScreen` button layering and `ShadowArcherMorphScreen` dynamic pagination.

## 2.3.0 — Modular Architecture + Legacy Config & World-Save Compatibility

### Architecture & Modularity
- Refactored the `1.19.14` codebase into clean modular packages while keeping **100% compatibility** with your existing flat `config/yppowers_config.json` and existing world saves (`yppowers_data`, `yppowers_alliances`, `yppowers_energy`, Time Domain, Portable Chunks, and Gambit cooldowns):
  - **`core/`**: Typed `AbilityKey`, `HudPill`, and `PowerRegistry`.
  - **`system/`**: `CombatTagSystem`, `EpicVfx`, `PowerCombatUtil`, `SummoningVfx`, `SummonTuning`, `TargetingUtil`.
  - **`progression/`**: `RitualManager` and `AwakeningManager`.
  - **`artifact/`**: `ArtifactSpawnManager`, `GrimoireOfLight*`, and `GauntletOfDarkness*`.
  - **`power/<name>/`**: Dedicated sub-packages for all 17 powers (`shadowarcher/`, `timewarper/`, `iceemperor/`, `teleportgambit/`, `firegod/`, etc.) — removed the flat `power/impl/` folder.
  - **`command/`**: Split commands cleanly into `YPCommands`, `PowerCommands`, `AllianceCommands`, and `AdminCommands` (including `/yp cooldown clear <player>`).
  - **`network/`**: Added unified `HudSnapshot` & `HudSyncService`.

### HUD & Power Menu Upgrades
- **Live Cooldown Pills & Dynamic Bound Keys (`YPHudOverlay`)**: Restored live ability/toggle pills beneath the framed 10-spark Energy panel with **smooth draining cooldown progress bars**, **actual rebound key labels** from Minecraft Controls, power accent colors, Awakening cooldown pill, and red draining Combat Timer banner (toggleable via `energy_hud_show_cooldown_pills` in `config/yppowers_config.json`).
- **3-Tab Power Menu (`U` or `/yp guide`)**:
  1. **Power & Rituals**: Ritual progress, Awakening status/cooldown, Grimoire status, and Ice/Spirit/Shadow Archer selectors.
  2. **Powers Guide (17)**: Browse all 17 powers, passives, moves, and Awakenings with your live bound key labels.
  3. **HUD Settings**: Live-toggle Energy HUD & Cooldown Pills, switch anchor corners (`BOTTOM_RIGHT` default), and adjust X/Y offsets with live preview.

### Security, Exploits & Bug-Fix Audit (1.19.14 Hardening)
- **Dupe & World-Griefing Exploits Closed**:
  - **Portable Chunk Storage**: Blocked copying/clearing indestructible or special blocks (Bedrock, End Portals, Vaults, Spawners, Heavy Cores, Command/Structure blocks) and stripped container `BlockEntity` contents during `captureReplica` (closing the 20x item/chest duplication exploit while keeping Swap chest transfers intact), plus added a 5-failure recovery abort cap to prevent permanent server-wide journal lockups.
  - **Teleport Gambit & Time Warper**: Removed real `Blocks.BEACON` placement from Teleport Gambit Domain (particles only — closes Beacon duplication); fixed `EndPortalBlockMixin` to block *all* entities (mobs, items, pets, players) from entering The End through temporary Gambit gateways; disabled equipment drops on Time Clones and Fallout Warrior minions (closes free diamond/iron gear farming); prevented nesting the Grimoire of Light in bundles/shulkers and blocked hiding artifacts in Armor Stands, Allays, Decorated Pots, Chiseled Bookshelves, cursor stacks, double chests, and Ender Chests.
  - **Domain & Protection Integrity**: Blocked cross-domain portal stacking (`time_domain` ↔ `teleport_gambit`), guarded block-modifying powers (Grimoire Beam, Awakening Omni-Punch, Spatial Erasure, Kitsune Tunneling, Spidey Cobwebs, Ice Emperor Trail, Teleport Pads, Shadow Archer TNT) with world border, build-limit, and `TimeWarperDomainManager.mayModifyBlock` checks, and ensured re-casting Spatial Erasure restores prior erased blocks cleanly.
- **PvP, Grace Period & Alliance Fixes**:
  - **Grace Enforcement**: Summoned mobs (`yppowers_owner_*` & rogue Frost Guards) can no longer target or damage players during Grace; cancelled active Grimoire Beams, Grimoire Flight, Time Stops, Black Holes, Illusionist Grips/Pulls, Kitsune Transformations/Foxfire DoT, Spidey Web Swings, and Awakening passives during Grace; moved `keyType == 11, 13` (Swap / Gambit Portal) and `keyType == 19` (Kitsune Carry) under full Grace, Grimoire-lockout, and Bleeding checks.
  - **Friendly Fire & Attribution**: Switched Thor lightning to cosmetic bolts with attributed damage, attributed all AoE/DoT/projectile/minion abilities via `indirectMagic(player, player)`, unified `PowerCombatUtil.canHarm` (excluding Spectators, allies, friendly minions, and morph disguises while allowing rogue Frost Guards to fight), and made offline-owner alliance checks safe in `MobEntityMixin` and `LivingEntityMixin`.
  - **Cooldown & State Exploits**: Stopped death/disconnect from resetting power cooldowns across all combat powers, rejected dead/removed players in C2S gameplay packets and Energy spends, fixed `ThorMaceItemMixin` to enforce `PowerType.THOR` + Grace + Bleeding + server-authoritative launch, and fixed overlapping flight bugs across Grimoire Flight, Wither Ascendance, Shadow Archer Morph, Boots of the Sky, and Illusionist Cloud Flight (which now enforces its configured duration).
- **Gameplay Bug Fixes & Crash Prevention**:
  - **GOAT Overdrive + Sprint**: Fixed negative/zero speed freeze when combining GOAT sprint acceleration with Overdrive (`GoatPower.computeOverdriveSpeedBonus`), and cleared Overdrive/damage debt/Bleeding cleanly on death or power switch.
  - **Poseidon Tsunami & Shield Drop**: Fixed zero-cooldown Tsunami spam and the Poseidon shield drop check.
  - **Spirit Channeler & Fallout**: Stopped Spirit Channeler from consuming Bones/Prismarine Shards/Phantom Membranes after a form is already unlocked; fixed Fallout Warrior summoning when `fallout_minions_per_cast` > 3.
  - **Stability & Server Shutdown**: Made `ShadowArcherMorphRegistry` thread-safe (`ConcurrentHashMap` + atomic list swap), removed dead `WorldMixin`, fixed Nether ceiling structure arrivals in Teleport Gambit Awakening, excluded bosses from Kitsune Carry & Illusionist Grip, prevented Spidey Web Swing wall-clipping, fixed Kitsune carried-passenger `NoGravity` leaks on disconnect, and wired full `SERVER_STOPPING` / `SERVER_STOPPED` cleanup hooks for all powers and subsystems.

## 2.2.1

### Compatibility
- **Java 21 Target (`>=21`)**: Switched build target, Mixin compatibility level (`JAVA_21`), and `fabric.mod.json` requirement from Java 25 to **Java 21** (classfile major version `65`), so the mod works out-of-the-box on both default Minecraft 1.21.11 **Java 21** and newer JVMs like **Java 25**.

## 2.2.0 — 1.19.14 Full Expansion on Legacy Architecture (Java 25)

### Merged 1.19.14 Content & Legacy Architecture
- Restored the **legacy architecture & flat `config/yppowers_config.json`** (`PowerManager`, `EnergyManager`, `AllianceManager`, `YPConfig`) compiled for **Java 25** (`compatibilityLevel: JAVA_25`, `"java": ">=25"`).
- **Rituals & Awakenings (`P`)**: Full ritual trials (`RitualManager`) and Awakening ultimates (`AwakeningManager`) for all 17 powers, including Fire God **Wither Ascendance** + Skull Volley (`I`), GOAT high-speed ramming, Poseidon Sink confirmation UI, Teleport Gambit structure teleport GUI, and destructive-action confirmation (`F6`).
- **2 World Artifacts (`ArtifactSpawnManager`)**: **Grimoire of Light** (custom visuals, flight, light beam, skillset toggle `J`) and **Gauntlet of Darkness** (vault spawning, Blackened mobs & custom tint renderer).
- **Time Warper Private Dimension & Portable Chunks**: `yppowers:time_domain`, **Chunk Duping Domain** (`M`), and **Portable Chunk Swap** (`Z`).
- **Expanded Power Moves**: Kitsune Carry/Mount/Tunnel (`C`), Stick of Deletion Swap (`X`), Shadow Archer Special Arrows toggle (`J`), Swap With Latest Arrow (`Y`), Bow Enchant Swap (`O`), and first/third-person disguise camera mixins; Teleport Gambit Random Portals; Divinity stored damage/reflect.
- **Bundled Client VFX Engine**: 8 custom particle types/textures (`dust_ring`, `foxfire_wisp`, `frost_shard`, `rune`, `soul_wisp`, `spark`, `toxic_bubble`, `web_strand`), client `VfxManager`, camera shake & FOV punch, and custom advancements (*balright bro*, *Yummy Kebab*).
- **Power Menu (`U`) & Test Mode (`/yp test`)**: Built-in Power Menu for rituals, awakenings, and selectors.

### Carried Forward from v2.1.x
- **Anti-Combat-Log PvP Timer (30s default)**: Server-authoritative PvP tagging (`CombatTagManager`), kills combat-loggers preserving soulbound gear, broadcasts combat-log, blocks mid-fight alliance edits, clears on death/`/grace`, adds `/yp combat clear <player>`, and displays a draining red HUD banner.
- **Consent-Based Alliance Invites**: `/yp alliance invite|add|accept|decline|remove|list` with 60s invites, clickable `[Accept]`/`[Decline]` buttons, and cached offline ally names.
- **Anchorable HUD & Live HUD Settings**: `BOTTOM_RIGHT` default (avoiding Simple Voice Chat), live **HUD Settings** tab inside the `U` Power Menu (`/yp guide`), Power Badge + Grace/Grimoire chip, 10-spark Energy bar, and always-visible-under-F3 rendering.
- **Always-Visible Ability Particles on Minimal**: All 301 server particle calls (`force=true, important=true`), client `VfxManager` spawns, and all 8 custom `VfxParticles` stay visible even on Minimal particles.
- Added `/yp config reload`, `/yp power list`, and `/yp guide`.

## 2.1.1

### VFX & Visibility
- **Always-Visible Ability Particles**: All power particles (`VfxSystem`, GOAT sprint wake, Serious Punch tunnel blasts) now spawn with `force = true` and `important = true`, so ability visuals stay visible even when Minecraft Video Settings → Particles is set to **Minimal** (or **Decreased**).

## 2.1.0 — Combat Timer, Consent Alliances, Dynamic HUD Bars & In-Game Power Guide

### Security & PvP Fixes
- **Anti-Combat-Log PvP Timer (30s default)**:
  - Damaging another non-allied player (directly, via projectiles, lightning, or summoned minions) tags both players in combat for 30 seconds (`config/yppowers.json` → `combat`).
  - Logging out while combat-tagged kills the player (preserving soulbound power items via normal death handling) and broadcasts a combat-log message in chat.
  - Displays a live red `COMBAT <time> — DO NOT LOG OUT` banner with a draining bar on the HUD.
  - Blocks alliance invites/accepts/removals mid-fight (`blockAllianceChangesInCombat`), ignores PvE/allies/Creative/Spectator/Grace, clears on death or `/grace`, and adds `/yp combat clear <player>` for operators.
- **Consent-Based Alliance Invites**: Fixed the unilateral force-ally PvP exploit. `/yp alliance invite <player>` (or `/yp alliance add <player>`) now sends a 60-second invite with clickable `[Accept]` and `[Decline]` buttons in chat (`/yp alliance accept <player>` / `/yp alliance decline <player>`).

### HUD & UI Upgrades
- **Dynamic Bound Key Labels**: HUD ability pills and the Power Guide automatically display each player's *actual* rebound keys from Minecraft Controls instead of hardcoded defaults.
- **Smooth Cooldown Progress Bars**: `CooldownSystem` now tracks & persists max cooldown durations alongside remaining ticks, rendering live draining progress fills inside every cooling-down HUD pill.
- **In-Game Power Guide & HUD Settings Screen (`P` or `/yp guide`)**:
  - **Powers Guide tab**: Browse all 17 powers, passives, and abilities with your live bound key labels (auto-selecting your currently assigned power).
  - **HUD Settings tab**: Live-toggle the Energy Bar & Power Panel, switch HUD anchor presets (`TOP_LEFT`, `TOP_RIGHT`, `TOP_CENTER`, `BOTTOM_LEFT`, `BOTTOM_RIGHT`), adjust X/Y pixel offsets with live preview, and save straight to `config/yppowers.json`.

## 2.0.0 — Complete Clean-Slate Rebuild (Java 25 / Fabric 1.21.11)

### Architecture & Modularity
- Rebuilt the entire mod from the ground up with a thin `YPPowersMod` / `YPPowersClient` composition root and zero power-specific switch cascades.
- Replaced god-classes (`PowerManager`, `EnergyManager`, flat 674-line `YPConfig`, magic integer keybinds `0..9`) with:
  - Typed `PowerId`, `AbilitySlot`, `AbilitySpec`, `PowerRegistry`, and per-power NBT bags in `PlayerDataStore` (`yppowers_v2_players`).
  - Dedicated unified subsystems: `EnergySystem`, `CooldownSystem`, `FreezeSystem`, `SummonSystem`, `SoulboundItemSystem`, `TempBlockSystem`, `AllianceSystem`, `GraceSystem`, `GlobalHealthSystem`, `CombatUtil`, and `VfxSystem`.
  - Clean nested JSON configuration (`config/yppowers.json`) with runtime `/yp config reload`.
  - Sub-packaged implementations for the 4 largest powers (`timewarper/`, `shadowarcher/`, `iceemperor/`, `teleportgambit/`) and focused modules for all 17 powers.

### UX & Visual Polish
- Added an upgraded **Power & Cooldown HUD** above the 10-spark Energy bar displaying the player's Power Badge, active Form/Mode/Shard/Flight chip, Grace/Lockout indicators, and live ability cooldown & toggle pills.
- Overhauled the **Shadow Archer Morph Screen** with category filter tabs (`All`, `Flying`, `Aquatic`, `Nether`, `Overworld`, `Boss`), live search, unlock count, unlocked-first sorting, active-form indicator, and one-click Human return.
- Added `/yp power list`, `/yp energy get`, `/yp cooldown clear`, and `/yp config reload`.

### Bug Fixes & Performance
- Fixed `ThorMaceItemMixin` to enforce `PowerId.THOR` ownership and Grace-period gating on both client prediction and server execution.
- Removed obsolete `WorldMixin` heavy-core hooks completely.
- Fixed offline-owner alliance resolution in friendly-minion combat/AI checks and `/yp alliance list` (now displays cached offline names cleanly without trailing commas).
- Guaranteed temporary block rollback on server shutdown via `TempBlockSystem`.
- Added JUnit 5 unit test suite covering Config, Energy, Cooldowns, Alliances, RewindHistory, PowerId/AbilitySlot, and MorphRegistry.
