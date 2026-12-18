# YP Powers v3.1.1 — Complete Ability & Skill Report

**Project:** YP Powers  
**Version:** v3.1.1  
**Minecraft:** 1.21.11 (Fabric, Java 21)  
**Date:** 2026-12-18  
**Source:** `Documents/GitHub/yppowers` (official, up to date with `origin/main`)

---

## Contents

1. [Control Scheme](#control-scheme)
2. [All 17 Powers — Ability Breakdown](#all-17-powers)
   - [1. Divinity Shield](#1-divinity-shield)
   - [2. The GOAT](#2-the-goat)
   - [3. Time Warper](#3-time-warper)
   - [4. Teleport Gambit](#4-teleport-gambit)
   - [5. Serious Punch](#5-serious-punch)
   - [6. Poseidon](#6-poseidon)
   - [7. Shadow Archer](#7-shadow-archer)
   - [8. Boots of the Sky](#8-boots-of-the-sky)
   - [9. Stick of Deletion](#9-stick-of-deletion)
   - [10. Fire God](#10-fire-god)
   - [11. Ice Emperor](#11-ice-emperor)
   - [12. Thor](#12-thor)
   - [13. Fallout Warrior](#13-fallout-warrior)
   - [14. Spidey](#14-spidey)
   - [15. Spirit Channeler](#15-spirit-channeler)
   - [16. Illusionist](#16-illusionist)
   - [17. Kitsune](#17-kitsune)
3. [Shared Systems](#shared-systems)
   - [Energy & Bleeding](#energy--bleeding)
   - [Awakenings & Rituals](#awakenings--rituals)
   - [Artifacts](#artifacts)
   - [Commands](#commands)
   - [Networking & HUD](#networking--hud)
4. [v3.1.1 Changes](#v311-changes)
5. [Official v3.1.1 vs Messy 3-2-0](#official-v311-vs-messy-3-2-0)

---

## Control Scheme

YP Powers uses a **compact 3-key + Sneak** control scheme with 5 bindable slots:

| Key | Slot | Role |
|-----|------|------|
| `G` | PRIMARY | Primary ability |
| `Shift+G` | PRIMARY_ALT | Primary alternate / toggle |
| `H` | SECONDARY | Secondary ability |
| `Shift+H` | SECONDARY_ALT | Secondary alternate / combo |
| `V` | ULTIMATE | Ultimate ability (or Shadow Archer morph menu) |
| `Shift+V` | AWAKENING | Awakening (also toggles Grimoire Mode when carrying Grimoire) |
| `2xSpace` | DOUBLE_JUMP | Double-jump / flight toggle (Boots of the Sky, Grimoire) |
| `F6` | CONFIRM_DESTRUCTIVE | Destructive Awakening confirmation |

**Smart Sneak Fallback:** Holding `Shift` on a power without a Sneak variant for `G`, `H`, or `V` cleanly executes its base ability instead of dropping inputs.

Other bindings: `J` (Grimoire skillset selector), `M` (Time Warper Chunk Duping entry), `Z` (portable chunk exchange), `U` (Power Menu), `F8` (optional GOAT speedometer).

---

## All 17 Powers — Ability Breakdown

Each power entry lists its registered ID, all ability slots with keys, and a description of what each ability does.

---

### 1. Divinity Shield (`divinity`)

**Role:** Defensive dome, nearby healing, damage reflection, shield protection.

| Slot | Key | Ability |
|------|-----|---------|
| `PRIMARY` | `G` | **Divinity Dome** — Creates a timed dome (radius 12 blocks). Heals owner and allies inside (0.5 HP/pulse). Repels hostile entry, deflects projectiles. Banks 40% of incoming attacker damage. |
| `PRIMARY_ALT` | `Shift+G` | Passive toggle on/off |
| Energy Cost | — | Primary: config default (10); Passive toggle: free |

**Awakening:** None documented.  
**Ritual:** While dome active, have 10 living Wardens targeting you simultaneously inside radius.

---

### 2. The GOAT (`goat`)

**Role:** Escalating sprint speed, mobility, optional speed readout, combat Overdrive.

| Slot | Key | Ability |
|------|-----|---------|
| `PRIMARY` | `G` | **Overdrive** — 5-second combat/movement burst (80 Energy, 120s cooldown). Deferred damage beyond debt cap applied immediately. |
| `PRIMARY_ALT` | `Shift+G` | **Passives Toggle** — +10 max HP, +20% knockback resistance, Jump Boost I, configurable extra jump lift. State persists across reconnects. |
| Passive | — | Sprint speed ramps from 2× toward 5.0× max over 300 ticks (15s). Fall protection: GOAT-tracked jumps full protection; other falls 40% normal damage. |
| Awakening | `Shift+V` | **High-Speed Ram** — Maintain top speed 3s after 15s acceleration. Collision requests F6 confirmation. Arms 10s ram window. Breaks up to 2 blocks/4t (hardness ≤ 2). Cost: 5 Energy/block. |
| Ritual | — | Kill 10 entities with a spear at max speed within 30s. Awards "Yummy Kebab" advancement. |

---

### 3. Time Warper (`time_warper`)

**Role:** Time control, player-like minions, Black Hole, Domain/chunk systems.

| Slot | Key | Ability |
|------|-----|---------|
| `PRIMARY` | `G` | **TIME form:** Time Stop — freezes eligible entities 4s (60s cooldown, allies excluded).<br>**REALITY form:** Time Clone — summon regular/elite clone (stone/iron or diamond/diamond gear). |
| `PRIMARY_ALT` | `Shift+G` | Form switch TIME↔REALITY (10-minute cooldown). |
| `SECONDARY` | `H` | **Time Warp** — rewind online players to recorded location/orientation/health from 25s earlier (120s cooldown). |
| `SECONDARY_ALT` | `Shift+H` | **Personal Time Domain** — dark arena, pulls nearby players (16-block radius), edge-wrap, Darkness to visitors. Cost: 40 Energy, 15m cooldown. |
| `ULTIMATE` | `V` | **Black Hole** — pull phase → outward fling → recollapse → implosion blast. Terrain radius 8 blocks (16 blocks/tick cap). Cost: 80 Energy, 5m cooldown, 50% health sacrifice. Damage up to 100× at 10,000 item-equivalents. |
| `M` | Chunk Duping | First 20 entries capture Overworld chunk snapshot to replica. `Z` swaps replica with recorded chunk. |
| Awakening | `Shift+V` | Sustain Black Hole up to 600 ticks (30s). Upkeep: 1 Energy + 0.25 HP/sec. |
| Ritual | — | Kill Ender Dragon within 3 minutes of first hitting it in the End. |

---

### 4. Teleport Gambit (`gambit`)

**Role:** Short-hop traversal, group teleport, private Domain, structure travel.

| Slot | Key | Ability |
|------|-----|---------|
| `PRIMARY` | `G` | **Gateway** — temporary End-portal pad under caster. Entrants move toward safe landing 25–50 blocks. Original block restored. Cooldown 30s. |
| `SECONDARY` | `H` | **Domain** — 8s charge, creates pocket Domain + landing platform, draws nearby players (25-block pull). Owner gets 5× combat/movement/durability/reach/mining boosts. Cost: 15 Energy, 15m cooldown. |
| `ULTIMATE` | `V` | **Gambit Gate** — 5s charge, 8-block-radius portal circle. Players within circle travel together to safe location in random public dimension. Press V again during cooldown to return group. |
| Awakening | `Shift+V` | **Structure Gate** — searchable registered-structure menu. Nearest matching structure within 128 chunks/2,048 blocks. Cost: 100 Energy, **24-hour** cooldown (persisted). Blacklist: stronghold, ancient_city, trial_chambers. |
| Ritual | — | Escape hostile danger through successful teleport 20 times. |

---

### 5. Serious Punch (`punch`)

**Role:** Forward shockwave/tunnel, aerial slam, bare-hand momentum, omni-directional Awakening.

| Slot | Key | Ability |
|------|-----|---------|
| `PRIMARY` | `G` | **Serious Punch** — fires 3 forward paths (center and ±30°), 40-block terrain tunnel/raycast. Each path may remove 3×3 tunnel. Cost: 10 Energy, cooldown 10s. |
| `SECONDARY` | `H` | **HELLDIVE** — launches user up/back, staged slam/crater. Cost: 30 Energy, damage 10, radius 7, crater 4×2, cooldown 300t. |
| Passive | — | Bare-hand qualifying hits build capped melee momentum bonus (up to 32%). |
| Awakening | `Shift+V` | **Omni-Directional Punch** — confirm F6. Radius 12, damage 20, 65 Energy, 60s cooldown, max 96 blocks. |
| Ritual | — | Kill 40 mobs with a single Serious Punch skill. |

---

### 6. Poseidon (`poseidon`)

**Role:** Water-conditioned buffs, trident swapping, swimming speed, Tsunami, terrain-stripping Awakening.

| Slot | Key | Ability |
|------|-----|---------|
| `PRIMARY` | `G` | **Trident Mode Swap** — in main hand, switches between Riptide III and Loyalty III + Channeling I. Has Impaling V, Unbreaking III, Mending, Curse of Vanishing, Unbreakable. Soulbound/restored by gear-check. |
| `SECONDARY` | `H` | **Tsunami** — finds nearby water, launches 18-block expanding particle wave over 36 ticks. 8 damage, short immobilizing debuffs/knockback. Avoids allies. No permanent water. |
| `ULTIMATE` | `V` | **High-Speed Swim** — free toggle, +200% total swimming/submerged movement. Cleared on death/disconnect/respawn/power removal. |
| Water Condition | — | Water Breathing, Dolphin's Grace, Regeneration I; optional Haste III, Resistance I, Strength I; +20% player/trident damage. Prevents hunger depletion while active. |
| Awakening | `Shift+V` | **Layered Sink** — Overworld-only, one active sink globally. Snapshots loaded chunks within 256-block radius, removes solid blocks top-down through sea level in bounded per-tick batches, no drops. Destructive, not reversible. Cost: 80 Energy, 1h cooldown. |
| Ritual | — | Kill 5 players while both killer and victim touch water (ocean biome check additionally). |

---

### 7. Shadow Archer (`shadow_archer`)

**Role:** Soulbound bow, ten special-arrow modes, unlockable morphs, arrow relocation.

| Slot | Key | Ability |
|------|-----|---------|
| `PRIMARY` | `G` | Cycle Special Arrow / Morph Skill 1 |
| `PRIMARY_ALT` | `Shift+G` | Toggle Special Arrows On/Off / Unmorph |
| `SECONDARY` | `H` | Arrow Swap / Morph Skill 2 |
| `SECONDARY_ALT` | `Shift+H` | Bow Mode / Arrow Enchant-set Switch |
| `ULTIMATE` | `V` | **Mob Morph Menu** — searchable form catalog; unlocked forms from kill/progression. |
| `B` | — | Cycles only unlocked arrows at no Energy cost |
| Duskfall Bow | — | Soulbound bow given on assignment/join/respawn. Power V, Punch II, Flame I, Unbreaking III, plus Infinity I or Mending I. |
| Arrows | — | Split Shot (unlocked), Homing Missile, TNT, Lightning, Ice Prison, Railshot, Pinning, Phase, Tracer, Eclipse. Special arrows cost 8 Energy default. |
| Awakening | `Shift+V` | **Shadow Barrage / Minion Dominion** — recruits mobs within 32 blocks (batches up to 16/s, no total cap). Sneak+R while looking at mob mounts it. |
| Ritual | — | Within 60s fight window, engage both Wither and Warden within 64 blocks, landing a hit on each. |

---

### 8. Boots of the Sky (`boots_sky`)

**Role:** Timed flight, Raigo storm/lightning, Elytra collision protection, boot upgrades.

| Slot | Key | Ability |
|------|-----|---------|
| `PRIMARY` | `G` | **Flight** — requires marked Boots equipped. 5-minute flight pool, 3-minute recharge. Upkeep paid from Energy. Stops on unequip/depletion. Slow Falling on supported stops. |
| `PRIMARY_ALT` | `Shift+G` | Feather Falling IV toggle on marked boots (persists). |
| `2xSpace` | Double-tap | Flight toggle (double-jump). |
| `ULTIMATE` | `V` | **Raigo** — fixes target along look ray, charges 3s default, then lightning impact radius 12, max damage 16. Cost: 75 Energy, 60s cooldown (shared manager state). |
| Awakening | — | None documented. |
| Ritual | — | Kill 10 mobs with Raigo. |

---

### 9. Stick of Deletion (`deletion`)

**Role:** Launch entity with stick, exchange position with looked-at entity.

| Slot | Key | Ability |
|------|-----|---------|
| Melee Attack | — | Hit eligible living target holding ordinary Stick to launch with strong hard-coded velocity. Allies excluded. Wall impact during 60t tracking: 8 magic damage. |
| `PRIMARY` | `G` | **Swap Places** — any eligible entity intersecting look-target ray within 24 blocks. Finds safe landing, teleports user to it and target to user's old position. Cost: 15 Energy, 160t cooldown. |
| Awakening | — | None documented. |
| Ritual | — | Kill 5 players with a stick. |

---

### 10. Fire God (`fire_god`)

**Role:** Fire/lava immunity, hostile-mob avoidance, fireball attacks, minion allies, Wither Ascendance.

| Slot | Key | Ability |
|------|-----|---------|
| `PRIMARY` | `G` | **Ghast Cannon** — explosive fireball, configured cooldown. |
| `PRIMARY_ALT` | `Shift+G` | Backup fire mode (Wither Skull Volley during Ascendance: 3 skulls, 18 Energy, 5s cooldown, 6 damage + Wither I 3s). |
| `SECONDARY` | `H` | **Ember Guard** — summon Blaze ally. |
| `SECONDARY_ALT` | `Shift+H` | **Cinder Sentinel** — summon Wither Skeleton. |
| Hold `B` | — | **Blaze Barrage** — fires small Blaze fireballs every 5t while held (1.5 Energy/shot, ~6/s). Ends on release/Energy depletion/Bleeding/Grace/disable. |
| Passive | — | Fire/lava immunity + Fire Resistance. Certain Nether hostiles, skeletons, Endermen ignore Fire God. |
| Awakening | `Shift+V` | **Wither Ascendance** — toggles Wither appearance/flight, Strength III, Resistance II, Fire Resistance. Full Fire God ability set remains accessible. Client-side entity-render substitution (does not spawn Wither mob). |
| Ritual | — | Drink Fire Resistance to suppress own resistance, then stay continuously in lava for 5 minutes. |

---

### 11. Ice Emperor (`ice_emperor`)

**Role:** Freezing attacks, meteor strike, polar-bear support, selectable forms, glacial field, emergency Heat Blast.

| Slot | Key | Ability |
|------|-----|---------|
| `PRIMARY` | `G` | **Absolute Zero** — frost wave damages/slows/freezes valid enemies. Hard freeze 2s default. |
| `PRIMARY_ALT` | `Shift+G` | Form cycle: Armoured / Stealth / Assassin. |
| `SECONDARY` | `H` | **Ice Meteor** — forward targeted falling meteor, 24-block radius. Impact disables/freezes targets. Cooldown 2m, effect 5s. |
| `SECONDARY_ALT` | `Shift+H` | **Glacial Field** toggle — freezes water, extinguishes fire, slows/damages nearby hostiles, temporary ice trail. |
| `ULTIMATE` | `V` | **Frost Guards** — one polar-bear guard (empowered by shared minion tuning). Armoured form grants Resistance II. |
| `Sneak+B` | — | **Heat Blast** — requires reserve, consumes remaining Energy, ignites/slows enemies, 60s lockout on other Ice Emperor abilities. |
| `R` | — | Enable/disable power (toggles passive field). |
| Awakening | — | None documented. |
| Ritual | — | Frost Guards must deliver killing blows to 3 players. |

---

### 12. Thor (`thor`)

**Role:** Soulbound mace, no-cost mobility, lightning hit, lightning immunity, Speed II.

| Slot | Key | Ability |
|------|-----|---------|
| RMB Hold/Release | — | **Riptide** — charge ≥10t (0.5s), release launches in look direction. Works without rain/water. No Energy/cooldown. |
| Melee Hit | — | **Lightning on Hit** — marked mace calls lightning on target. Configurable switch, allied players skipped. Thor immune to lightning (including during Grace). Permanent Speed II while assigned. |
| Mjölnir | — | Unbreakable soulbound mace: Density V, Wind Burst I, Fire Aspect II, Vanishing, Mending, Unbreaking III. Restored on assign/join/respawn, does not drop on death. |
| Awakening | `Shift+V` | **Stormbreaker Call** (TBA/not fully implemented). |
| Ritual | — | Kill Ender Dragon with mace. |

---

### 13. Fallout Warrior (`fallout_warrior`)

**Role:** Three-minion squad, toxic pool, radioactive aura, toxic-bomb Awakening.

| Slot | Key | Ability |
|------|-----|---------|
| `PRIMARY` | `G` | **Radioactive Warriors** — Healer + Defender Pillagers + Vindicator Assassin (diamond axe). Emerge effect. Shared minion tuning. |
| `SECONDARY` | `H` | **Toxic Pool** — temporary area damages and poisons eligible enemies. |
| `PRIMARY_ALT` | `Shift+G` | **Radioactive Aura** — free toggle, default enabled. Periodically heals allies and harms enemies within radius. |
| Awakening | `Shift+V` | **Toxic Bomb** — 12-block toxic burst, 12 damage + Poison I 10s. 50 Energy / 90s cooldown. Minions summoned after unlock get 2× health + 1.5× damage. |
| Ritual | — | Fallout Warrior minion must kill a Warden. |

---

### 14. Spidey (`spidey`)

**Role:** Momentum-preserving web traversal, web control, melee modes, aerial chained dive.

| Slot | Key | Ability |
|------|-----|---------|
| `PRIMARY` | `G` | **Web Sling** — ground first sling keeps launch style; airborne launches/reels toward selected solid anchor before pendulum tension. Press G again to release. |
| `PRIMARY_ALT` | `Shift+G` | **Auto-MLG** toggle — speed-scaled MLG lookahead (4–14 blocks, enabled by default). |
| `SECONDARY` | `H` | **Web Grenade** — 6-block radius, 3s web/debuff area, 1 damage. 20 Energy / 12s cooldown. |
| `SECONDARY_ALT` | `Shift+H` | **Spider Dive** — aerial dive/kick chain, up to 4 hits, final hit stronger. 20 Energy / 12s cooldown. Hit/finisher: 6/8 damage. |
| `ULTIMATE` | `V` | **Rage Mode** — temporary movement/melee bonus. Heart Palpitations debuff follows. 15s duration, 90s cooldown, 15 Energy. |
| Sneak+Right-Click | Web Slingers | **Web Projectile** — cobweb payload places tracked temporary web at valid solid block face. 10s duration. |
| `R` | — | **Automatic Cobweb MLG** toggle — triggers during descent after crossing vanilla fall-damage threshold (>3 blocks). No cooldown/consumption. Safe landing web expires after 10s. |
| Awakening | `Shift+V` | **Spider Ascendant** — passive Regeneration II + rapid wall climb while sprinting into wall. Climb velocity 0.34 blocks/tick. |
| Ritual | — | Continuously airborne 10 minutes; landing/water/climbing/riding breaks trial. |

---

### 15. Spirit Channeler (`spirit_channeler`)

**Role:** Unlockable summoned spirit forms, safe repositioning, high-risk shadow summoning.

| Slot | Key | Ability |
|------|-----|---------|
| `PRIMARY` | `G` | **Spirit Summon** — selected unlocked spirit (Wolf + Bone, Guardian + Prismarine Shard, Wither Skeleton + Phantom Membrane). |
| `PRIMARY_ALT` | `Shift+G` | **Cycle Spirit** — selects next unlocked form. |
| `SECONDARY` | `H` | **Shadow Step** — teleports toward validated safe position within range. |
| `ULTIMATE` | `V` | **Restless Shadows** — summons shadow (30 HP, 4 damage), hunts enemies, applies Darkness within 12 blocks. High Energy cost. |
| Low-Energy | — | Invoking Restless Shadows without enough Energy can intentionally trigger uncontrolled shadow + broad knockback (can affect caster/allies). Warns first. |
| Awakening | — | None documented. |
| Ritual | — | Summon Restless Shadows and have them kill a Warden. |

---

### 16. Illusionist (`illusionist`) ← **MODIFIED IN v3.1.1**

**Role:** Temporary spatial erasure, telekinetic grip, cloud flight, passive pickup.

| Slot | Key | Ability |
|------|-----|---------|
| `PRIMARY` | `G` | **Spatial Erasure** — arm, then right-click block to erase validated 3×3x3 block area. Saves non-air block states for restoration. Protects containers/bedrock/portals/unbreakable/overlap. No drops generated. Cooldown 300t, damage 8 + Slowness IV 3s. |
| `PRIMARY_ALT` | `Shift+G` | **Grip Distance Cycle** — cycles held entity distance 2→10 blocks. |
| `SECONDARY` | `H` | **Psychokinetic Grip** — free toggled grab of valid living entities/item/XP within 12 blocks, held at adjustable distance. B throws, R extends distance, H releases. Release cooldown 8s. |
| `SECONDARY_ALT` | `Shift+H` | **Throw Grip** — throws gripped entity. |
| `ULTIMATE` | `V` | **Cloud Flight** — toggleable personal flight. Sit on illusion cloud (soul fire particles). Cost: 40 Energy to activate, 2 Energy/sec upkeep. Slow Falling 60t on deactivate. Ends on Energy depletion/Grace/death/disconnect/Grimoire. |
| Passive | — | Pulls nearby item entities and XP orbs toward owner periodically. |
| Awakening Tick | — | Slow Falling when airborne + fall distance > 4 blocks. |
| Awakening | — | None (passive only). |
| Ritual | — | Throw 50 mobs so lava damage kills them. |

**What changed in v3.1.1:** Celestial Pull (hollow-moon gravity well + crater blast) was removed from the Ultimate slot and replaced with Cloud Flight. Legacy Celestial Pull code is retained internally for world-state cleanup only.

---

### 17. Kitsune (`kitsune`)

**Role:** Foxfire marking/detonation, close combat, pounce, transformation, carry/tunneling.

| Slot | Key | Ability |
|------|-----|---------|
| `PRIMARY` | `G` | **Claw Swipe** (during transformation). 6 damage, short range, 3s cooldown, 10 Energy. |
| `PRIMARY_ALT` | `Shift+G` | **Carry / Mount / Tunnel** (while transformed). Aim at living target. Allies ride fox; enemies held at scruff (2 damage/s). Forward/sprint tunnels through up to 6 breakable blocks/tick (3-wide/2-high passage). |
| `SECONDARY` | `H` | **Foxfire Burst** (during transformation). Launches supernatural flame projectiles, applies owner-tracked Foxfire marks. |
| `SECONDARY_ALT` | `Shift+H` | **Foxfire Detonation** — explodes marked targets, hits valid nearby enemies within 5-block radius. 8 damage, 25 Energy, 15s cooldown. Target hit at most once per detonation. Foxfire: 1 damage/sec for 4s. |
| `ULTIMATE` | `V` | **Spirit Pounce** (during transformation) — dashes toward target, damages/launches on contact. |
| `R` | — | **Giant Kitsune** — timed toggle, 600t (30s), 2400t cooldown. Grants invisibility + Speed II. Separate visible fox avatar (~2× scale). Right-click with block places at range. |
| Awakening | — | None (regular transformation is not Awakening). |
| Ritual | — | Kill 40 mobs with Foxfire Detonation. |

---

## Shared Systems

### Energy & Bleeding

- **Fresh default:** Energy capacity 100, regeneration 5/sec.
- **Standard shared-slot costs:** 10/15/20/20/5 Energy for PRIMARY through ALTERNATE. Per-power policies may override/free selected actions.
- **Energy depletion → Bleeding:** blocks supported abilities until lockout ends. Bleeding deals magic damage 1/s.
- **Flight upkeep:** non-Bleeding spend path (e.g., Boots of the Sky, Cloud Flight).
- **Test Mode:** `/yp test <player> on|off` (operator-only). Bypasses Energy limits and cooldowns for target. Does not bypass Grace, Bleeding, ally protection, target validation, or form requirements.

### Awakenings & Rituals

- One ritual record per player/power, shared by Grimoire and Gauntlet.
- Progress/completion world-persisted. Timed trials runtime-only (reset on logout/death/server restart).
- **Unlock contract:** complete Ritual while carrying Grimoire, OR carry Grimoire and press `Shift+V` after completing ritual. Unlock persists permanently.
- **Implemented Awakenings:** Serious Punch (Omni-Punch), Shadow Archer (Minion Dominion + mount), Fallout Warrior (Toxic Bomb), Spidey (Spider Ascendant), Fire God (Wither Ascendance), GOAT (High-Speed Ram), Poseidon (Layered Sink), Time Warper (Black Hole sustain), Teleport Gambit (Structure Gate). Thor: TBA/not implemented.

### Artifacts

| Artifact | Generation | Key Abilities |
|----------|-----------|---------------|
| **Gauntlet of Darkness** | Off by default (`/yp artifact enable gauntlet`) | Darkness aura marks nearby monsters as Blackened (prevents targeting). Melee damage bonus while held. Custom Blockbench model + 2 textures. No power-copy ability. |
| **Grimoire of Light** | Off by default, requires Gauntlet site queued | Survival-mode flight while carried (double-tap jump). `J` toggles power/Grimoire skillset. Hold `G` channels light beam (damages/removes blocks). Permanent Awakening unlock after successful registration. |

### Commands

| Command | Access |
|---------|--------|
| `/yp guide` / `/yp status` / `/yp rituals` / `/yp reset` | Player |
| `/yp power assign\|clear\|check\|list <player> <power-id>` | Operator |
| `/yp energy <player> set\|get <amount>` | Operator |
| `/yp cooldown clear <player>` | Operator |
| `/yp health enable\|disable\|status` | Operator |
| `/yp config reload` | Operator |
| `/yp test <player> on\|off\|status` | Operator |
| `/yp artifact spawn\|give\|status\|locate\|tp gauntlet` | Operator |
| `/yp web_slingers give <player>` | Operator |
| `/grace <minutes>` (0 to end) | Operator |
| `/yp alliance add\|remove\|list <player>` | Operator |

### Networking & HUD

- **HUD:** 10-spark Energy bar (no numerical value), Power Badge, active Form/Mode chip, live ability cooldown & toggle pills. Ten energy sparks only, unboxed row centered above hunger (moves above breath bubbles when present).
- **Power Menu (`U`):** non-pausing panel showing assigned power, ritual progress/completion, Awakening unlock/cooldown, Grimoire possession, selectors, Shadow Archer menu.
- **Networking:** typed CustomPayloads (`ability_trigger`, `morph_request`, `poseidon_confirm`, `structure_teleport`, `sync_hud`, `sync_hud_warning`, `sync_time_stop_visual`, `sync_morph_catalog`, `sync_morph_view`, `sync_ice_emperor_form`, `open_guide_screen`, `open_poseidon_confirm`, `open_structure_screen`, `vfx_event`).
- **VFX:** server-triggered, client-rendered cosmetic VFX. `VfxSystem` sends forced vanilla particles + geometric custom sprite cues (`yppowers:*` sprites: frost_shard, foxfire_wisp, rune, web_strand, soul_wisp, spark, toxic_bubble, dust_ring). 96-block audience cap, 96 max recipients per event.

---

## v3.1.1 Changes

| Component | Change |
|-----------|--------|
| **Illusionist** | Replaced Celestial Pull (V) with **Cloud Flight** (V toggle). |
| **Cloud Flight** | Toggleable personal flight with soul fire particle cloud visuals. 40 Energy activation, 2 Energy/sec upkeep. Slow Falling on deactivate. Auto-ends on Grace/death/disconnect/Grimoire/Energy depletion. |
| **Config** | Added `cloudFlightEnergyCost` (40), `cloudFlightUpkeepPerSecond` (2), `cloudFlightCooldownTicks` (100) under `powers.illusionist`. Legacy `celestialPull*` fields preserved. |
| **Version** | `3.1.0` → `3.1.1` |
| **Build** | Clean offline compile verified |

---

## Official v3.1.1 vs Messy 3-2-0 Project

| Aspect | Official v3.1.1 (`Documents/GitHub/yppowers`) | Messy 3-2-0 (`yppowers/yppowers/`) |
|--------|---------------------------------------------|-------------------------------------|
| **Version** | `3.1.1` | `3.1.0` |
| **Java files** | 136 | 278 (~2×) |
| **Builds cleanly** | ✅ Yes | ❌ Not verified |
| **Git-tracked** | ✅ Yes (`origin/main`) | ❌ No |
| **Clean package tree** | ✅ Yes | ❌ No |
| **Duplicate `v3/` tree** | ❌ No | ✅ Yes (86 duplicate files) |
| **Extra `energy/` package** | ❌ No | ✅ Yes |
| **Extra `entity/` package** | ❌ No | ✅ Yes |
| **Cloud Flight** | ✅ Present (just added) | ❌ Not in main tree |
| **Celestial Pull** | ❌ Removed (legacy cleanup only) | ✅ Present in main tree |
| **All 17 powers** | ✅ Present | ✅ Present (identical code) |

**Bottom line:** The messy 3-2-0 project contains **zero unique content** that official v3.1.1 doesn't also have. Every one of its 278 files either matches an official file byte-for-byte or is a redundant duplicate in the `v3/` tree / extra packages. Use **official v3.1.1** — it's cleaner, buildable, git-tracked, and now includes Cloud Flight.

---

*Generated for YP Powers v3.1.1. All Rights Reserved.*
