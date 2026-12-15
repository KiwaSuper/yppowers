package com.yppowers.progression;

import com.yppowers.config.RitualConfig;
import com.yppowers.config.YPConfig;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.PowerId;
import com.yppowers.power.shadowarcher.ShadowArcherPower;
import com.yppowers.system.FreezeSystem;
import com.yppowers.system.SummonSystem;
import com.yppowers.system.TestModeSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Clean Ritual trial tracker for all 17 powers.
 * Completing a power's Ritual permanently unlocks its Awakening.
 */
public final class RitualSystem {
    private record FireTrial(int windowTicksRemaining, int lavaTicksAccumulated) {}
    private record TaggedCredit(UUID ownerId, PowerId powerId, String counterKey, int expiresAtTick) {}

    private static final Map<UUID, FireTrial> FIRE_TRIALS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> DIVINITY_WARDEN_TICKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Map<UUID, TaggedCredit>> ENTITY_CREDITS = new ConcurrentHashMap<>();

    private RitualSystem() {}

    public static boolean isComplete(MinecraftServer server, UUID playerId, PowerId powerId) {
        if (server == null || playerId == null || powerId == null) return false;
        return RitualStore.get(server).isRitualComplete(playerId, powerId);
    }

    public static boolean isAwakeningUnlocked(MinecraftServer server, UUID playerId, PowerId powerId) {
        if (server == null) return false;
        return isAwakeningUnlocked(RitualStore.get(server), playerId, powerId);
    }

    public static boolean isAwakeningUnlocked(RitualStore store, UUID playerId, PowerId powerId) {
        if (playerId == null || powerId == null) return false;
        if (!YPConfig.get().rituals.enabled) return true;
        if (TestModeSystem.isEnabled(playerId)) return true;
        return store != null && store.isAwakeningUnlocked(playerId, powerId);
    }

    public static boolean complete(ServerPlayerEntity player, PowerId powerId) {
        if (player == null || powerId == null || player.getEntityWorld().getServer() == null) return false;
        if (!YPConfig.get().rituals.enabled) return false;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (!RitualStore.get(server).markRitualComplete(player.getUuid(), powerId)) return false;

        var power = com.yppowers.core.PowerRegistry.get(powerId);
        String suffix = (power != null && power.hasActiveAwakening())
                ? " (Press Shift+V)!" : " (Active passively!)";
        player.sendMessage(Text.literal("RITUAL COMPLETE! Awakening unlocked for " + powerId.displayName() + suffix)
                .formatted(Formatting.GOLD, Formatting.BOLD), false);
        if (player.getEntityWorld() instanceof ServerWorld world) {
            VfxSystem.risingHelix(world, ParticleTypes.TOTEM_OF_UNDYING, player.getEntityPos(), 1.3, 2.8, 28);
            VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 1.0f, 1.0f);
        }
        return true;
    }

    public static int addProgress(ServerPlayerEntity player, PowerId powerId, String counterKey, int delta, int goal) {
        if (player == null || powerId == null || player.getEntityWorld().getServer() == null) return 0;
        if (!YPConfig.get().rituals.enabled) return 0;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (!PlayerDataStore.get(server).hasPower(player, powerId)) return 0;
        RitualStore store = RitualStore.get(server);
        if (store.isAwakeningUnlocked(player.getUuid(), powerId)) return goal;

        int next = store.addCounter(player.getUuid(), counterKey, delta);
        if (next >= goal) {
            complete(player, powerId);
        } else {
            player.sendMessage(Text.literal("Ritual progress (" + powerId.displayName() + "): " + next + "/" + goal)
                    .formatted(Formatting.GOLD), true);
        }
        return next;
    }

    /** Tags a target entity so if it dies within {@code windowTicks}, the owner receives ritual credit without overwriting other players. */
    public static void tagEntityCredit(ServerPlayerEntity owner, PowerId powerId, String counterKey, Entity target, int windowTicks) {
        if (owner == null || target == null || owner.getEntityWorld().getServer() == null) return;
        int expires = owner.getEntityWorld().getServer().getTicks() + Math.max(20, windowTicks);
        ENTITY_CREDITS
                .computeIfAbsent(target.getUuid(), ignored -> new ConcurrentHashMap<>())
                .put(owner.getUuid(), new TaggedCredit(owner.getUuid(), powerId, counterKey, expires));
    }

    public static void beginFireGodTrial(ServerPlayerEntity player) {
        if (player == null || player.getEntityWorld().getServer() == null) return;
        if (!YPConfig.get().rituals.enabled) return;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (!PlayerDataStore.get(server).hasPower(player, PowerId.FIRE_GOD)) return;
        if (isAwakeningUnlocked(server, player.getUuid(), PowerId.FIRE_GOD)) return;
        int windowTicks = YPConfig.get().rituals.fireGodPotionTrialSeconds * 20;
        FIRE_TRIALS.put(player.getUuid(), new FireTrial(windowTicks, 0));
        RitualStore.get(server).setCounter(player.getUuid(), "fire_god_lava_sec", 0);
        player.sendMessage(Text.literal("Fire God Ritual Trial started! Endure lava for "
                + YPConfig.get().rituals.fireGodLavaTrialSeconds + "s!").formatted(Formatting.GOLD), true);
    }

    public static void recordDangerEscape(ServerPlayerEntity player) {
        if (player == null || player.getEntityWorld().getServer() == null) return;
        if (isInDanger(player)) {
            addProgress(player, PowerId.GAMBIT, "gambit_escapes", 1, YPConfig.get().rituals.gambitDangerEscapeGoal);
        }
    }

    public static boolean isInDanger(ServerPlayerEntity player) {
        if (player == null) return false;
        return player.getHealth() <= player.getMaxHealth() * 0.45f
                || player.isOnFire()
                || player.isInLava()
                || player.fallDistance >= 6.0f
                || player.getAttacker() != null;
    }

    public static void recordDivinityWardenHold(ServerPlayerEntity player, WardenEntity warden) {
        if (player == null || warden == null || player.getEntityWorld().getServer() == null) return;
        if (!YPConfig.get().rituals.enabled) return;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (!PlayerDataStore.get(server).hasPower(player, PowerId.DIVINITY)) return;
        if (isAwakeningUnlocked(server, player.getUuid(), PowerId.DIVINITY)) return;
        RitualStore store = RitualStore.get(server);
        int goalTicks = YPConfig.get().rituals.divinityWardenHoldSeconds * 20;
        int baseTicks = DIVINITY_WARDEN_TICKS.computeIfAbsent(player.getUuid(),
                id -> store.getCounter(id, "divinity_warden_sec") * 20);
        int held = baseTicks + 1;
        DIVINITY_WARDEN_TICKS.put(player.getUuid(), held);
        if (held % 20 == 0) {
            store.setCounter(player.getUuid(), "divinity_warden_sec", held / 20);
        }
        if (held >= goalTicks) {
            DIVINITY_WARDEN_TICKS.remove(player.getUuid());
            complete(player, PowerId.DIVINITY);
        }
    }

    public static void onSpiritFormUnlocked(ServerPlayerEntity player, int totalUnlocked) {
        if (player == null || player.getEntityWorld().getServer() == null) return;
        if (!YPConfig.get().rituals.enabled) return;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (!PlayerDataStore.get(server).hasPower(player, PowerId.SPIRIT_CHANNELER)) return;
        if (isAwakeningUnlocked(server, player.getUuid(), PowerId.SPIRIT_CHANNELER)) return;
        RitualStore.get(server).setCounter(player.getUuid(), "spirit_forms", totalUnlocked);
        if (totalUnlocked >= YPConfig.get().rituals.spiritChannelerAllFormsGoal) {
            complete(player, PowerId.SPIRIT_CHANNELER);
        }
    }

    public static void tickPlayer(ServerPlayerEntity player) {
        if (player == null || player.getEntityWorld().getServer() == null) return;
        MinecraftServer server = player.getEntityWorld().getServer();
        UUID id = player.getUuid();
        FireTrial trial = FIRE_TRIALS.get(id);
        if (trial != null) {
            if (!player.isAlive() || !PlayerDataStore.get(server).hasPower(player, PowerId.FIRE_GOD)) {
                FIRE_TRIALS.remove(id);
                RitualStore.get(server).setCounter(id, "fire_god_lava_sec", 0);
                return;
            }
            int rem = trial.windowTicksRemaining() - 1;
            boolean inLava = player.isInLava();
            int lava = trial.lavaTicksAccumulated() + (inLava ? 1 : 0);
            int goalTicks = YPConfig.get().rituals.fireGodLavaTrialSeconds * 20;
            if (inLava && lava % 20 == 0) {
                RitualStore.get(server).setCounter(id, "fire_god_lava_sec", lava / 20);
            }
            if (lava >= goalTicks) {
                FIRE_TRIALS.remove(id);
                complete(player, PowerId.FIRE_GOD);
            } else if (rem <= 0) {
                FIRE_TRIALS.remove(id);
                RitualStore.get(server).setCounter(id, "fire_god_lava_sec", 0);
                player.sendMessage(Text.literal("Fire God Ritual Trial expired.").formatted(Formatting.GRAY), true);
            } else {
                FIRE_TRIALS.put(id, new FireTrial(rem, lava));
            }
        }
    }

    public static void serverTick(MinecraftServer server) {
        if (server == null || server.getTicks() % 40 != 0 || ENTITY_CREDITS.isEmpty()) return;
        int now = server.getTicks();
        Iterator<Map.Entry<UUID, Map<UUID, TaggedCredit>>> it = ENTITY_CREDITS.entrySet().iterator();
        while (it.hasNext()) {
            Map<UUID, TaggedCredit> map = it.next().getValue();
            map.values().removeIf(c -> c.expiresAtTick() <= now);
            if (map.isEmpty()) it.remove();
        }
    }

    public static void onEntityDeath(LivingEntity victim, DamageSource source) {
        if (victim == null || !(victim.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        MinecraftServer server = world.getServer();
        RitualConfig cfg = YPConfig.get().rituals;
        if (!cfg.enabled) return;

        UUID victimSummonOwner = SummonSystem.getOwnerUuid(victim);
        Set<UUID> falloutCreditedOwners = new HashSet<>();

        // 1. Explicit per-owner ability kill-credit tags
        Map<UUID, TaggedCredit> credits = ENTITY_CREDITS.remove(victim.getUuid());
        if (credits != null) {
            int now = server.getTicks();
            for (TaggedCredit credit : credits.values()) {
                if (credit.expiresAtTick() < now) continue;
                if (credit.ownerId().equals(victimSummonOwner)) continue; // block own-summon farming
                ServerPlayerEntity owner = server.getPlayerManager().getPlayer(credit.ownerId());
                if (owner != null && owner != victim) {
                    int goal = goalForCounter(credit.powerId(), cfg);
                    addProgress(owner, credit.powerId(), credit.counterKey(), 1, goal);
                    if (credit.powerId() == PowerId.FALLOUT_WARRIOR) {
                        falloutCreditedOwners.add(credit.ownerId());
                    }
                }
            }
        }

        // 2. Resolve direct/projectile/lightning/summon killer
        ServerPlayerEntity killer = resolveKiller(server, source);
        if (killer == null || killer == victim) return;
        if (killer.getUuid().equals(victimSummonOwner)) return; // block own-summon farming
        PowerId powerId = PlayerDataStore.get(server).getPowerId(killer.getUuid());
        if (powerId == null || isAwakeningUnlocked(server, killer.getUuid(), powerId)) return;

        switch (powerId) {
            case GOAT -> {
                if (killer.isSprinting()) {
                    addProgress(killer, PowerId.GOAT, "goat_sprint_kills", 1, cfg.goatSprintKillGoal);
                }
            }
            case TIME_WARPER -> {
                if (FreezeSystem.isFrozenBy(victim, FreezeSystem.Source.TIME_STOP)) {
                    addProgress(killer, PowerId.TIME_WARPER, "time_stop_kills", 1, cfg.timeWarperTimeStopKillGoal);
                }
            }
            case PUNCH -> {
                if (killer.getMainHandStack().isEmpty() && isBoss(victim)) {
                    addProgress(killer, PowerId.PUNCH, "punch_boss_kills", 1, cfg.punchBossKillGoal);
                }
            }
            case POSEIDON -> {
                if (killer.isSubmergedInWater() || killer.isTouchingWater()) {
                    addProgress(killer, PowerId.POSEIDON, "poseidon_water_kills", 1, cfg.poseidonUnderwaterKillGoal);
                }
            }
            case SHADOW_ARCHER -> {
                if (ShadowArcherPower.isMorphed(killer.getUuid())) {
                    addProgress(killer, PowerId.SHADOW_ARCHER, "archer_morph_kills", 1, cfg.shadowArcherMorphedKillGoal);
                }
            }
            case BOOTS_SKY -> {
                if (!killer.isOnGround()) {
                    addProgress(killer, PowerId.BOOTS_SKY, "boots_air_kills", 1, cfg.bootsAirborneKillGoal);
                }
            }
            case ICE_EMPEROR -> {
                if (FreezeSystem.isFrozenBy(victim, FreezeSystem.Source.ICE_EMPEROR) || victim.isFrozen()) {
                    addProgress(killer, PowerId.ICE_EMPEROR, "ice_freeze_kills", 1, cfg.iceEmperorFreezeKillGoal);
                }
            }
            case THOR -> {
                if (source.getName().contains("lightning")
                        || source.getSource() instanceof LightningEntity
                        || killer.getMainHandStack().getItem() == net.minecraft.item.Items.MACE) {
                    addProgress(killer, PowerId.THOR, "thor_kills", 1, cfg.thorLightningKillGoal);
                }
            }
            case FALLOUT_WARRIOR -> {
                if (!falloutCreditedOwners.contains(killer.getUuid())
                        && source.getAttacker() instanceof MobEntity mob
                        && SummonSystem.getOwnerUuid(mob) != null) {
                    addProgress(killer, PowerId.FALLOUT_WARRIOR, "fallout_minion_kills", 1, cfg.falloutMinionKillGoal);
                }
            }
            default -> {}
        }
    }

    private static ServerPlayerEntity resolveKiller(MinecraftServer server, DamageSource source) {
        if (source == null) return null;
        Entity attacker = source.getAttacker();
        if (attacker instanceof ServerPlayerEntity sp) return sp;
        if (attacker instanceof ProjectileEntity proj && proj.getOwner() instanceof ServerPlayerEntity sp) return sp;
        if (source.getSource() instanceof LightningEntity lightning && lightning.getChanneler() != null) {
            return lightning.getChanneler();
        }
        if (attacker instanceof MobEntity mob && !SummonSystem.isRogue(mob)) {
            UUID ownerId = SummonSystem.getOwnerUuid(mob);
            if (ownerId != null) return server.getPlayerManager().getPlayer(ownerId);
        }
        return null;
    }

    private static boolean isBoss(LivingEntity e) {
        return e instanceof WitherEntity
                || e instanceof EnderDragonEntity
                || e instanceof WardenEntity
                || e instanceof ElderGuardianEntity;
    }

    private static int goalForCounter(PowerId powerId, RitualConfig cfg) {
        return switch (powerId) {
            case DELETION -> cfg.deletionSwapKillGoal;
            case SPIDEY -> cfg.spideyWebKillGoal;
            case ILLUSIONIST -> cfg.illusionistThrownKillGoal;
            case KITSUNE -> cfg.kitsuneFoxfireKillGoal;
            case FALLOUT_WARRIOR -> cfg.falloutMinionKillGoal;
            default -> 5;
        };
    }

    public static String progressSummary(MinecraftServer server, UUID playerId, PowerId powerId) {
        if (server == null || playerId == null || powerId == null) return "No power assigned";
        RitualStore store = RitualStore.get(server);
        if (isAwakeningUnlocked(store, playerId, powerId)) {
            if (!YPConfig.get().rituals.enabled) return "Awakening Unlocked (rituals disabled)";
            return TestModeSystem.isEnabled(playerId) ? "Complete (Test Mode)"
                    : (store.isRitualComplete(playerId, powerId) ? "Complete (Awakening Unlocked)" : "Awakening Unlocked (Grimoire)");
        }
        RitualConfig cfg = YPConfig.get().rituals;
        return switch (powerId) {
            case DIVINITY -> "Block a Warden in Dome: " + store.getCounter(playerId, "divinity_warden_sec") + "/" + cfg.divinityWardenHoldSeconds + "s";
            case GOAT -> "Sprint kills: " + store.getCounter(playerId, "goat_sprint_kills") + "/" + cfg.goatSprintKillGoal;
            case TIME_WARPER -> "Time-Stopped kills: " + store.getCounter(playerId, "time_stop_kills") + "/" + cfg.timeWarperTimeStopKillGoal;
            case GAMBIT -> "Gateway danger escapes: " + store.getCounter(playerId, "gambit_escapes") + "/" + cfg.gambitDangerEscapeGoal;
            case PUNCH -> "Bare-hand boss kills: " + store.getCounter(playerId, "punch_boss_kills") + "/" + cfg.punchBossKillGoal;
            case POSEIDON -> "Underwater kills: " + store.getCounter(playerId, "poseidon_water_kills") + "/" + cfg.poseidonUnderwaterKillGoal;
            case SHADOW_ARCHER -> "Morphed kills: " + store.getCounter(playerId, "archer_morph_kills") + "/" + cfg.shadowArcherMorphedKillGoal;
            case BOOTS_SKY -> "Airborne kills: " + store.getCounter(playerId, "boots_air_kills") + "/" + cfg.bootsAirborneKillGoal;
            case DELETION -> "Stick Launch/Swap kills: " + store.getCounter(playerId, "deletion_kills") + "/" + cfg.deletionSwapKillGoal;
            case FIRE_GOD -> "Drink Fire Res potion & endure lava: " + store.getCounter(playerId, "fire_god_lava_sec") + "/" + cfg.fireGodLavaTrialSeconds + "s";
            case ICE_EMPEROR -> "Frozen enemy kills: " + store.getCounter(playerId, "ice_freeze_kills") + "/" + cfg.iceEmperorFreezeKillGoal;
            case THOR -> "Mace/Lightning kills: " + store.getCounter(playerId, "thor_kills") + "/" + cfg.thorLightningKillGoal;
            case FALLOUT_WARRIOR -> "Squad/Pool kills: " + store.getCounter(playerId, "fallout_minion_kills") + "/" + cfg.falloutMinionKillGoal;
            case SPIDEY -> "Web/Dive kills: " + store.getCounter(playerId, "spidey_kills") + "/" + cfg.spideyWebKillGoal;
            case SPIRIT_CHANNELER -> "Spirit forms bound: " + store.getCounter(playerId, "spirit_forms") + "/" + cfg.spiritChannelerAllFormsGoal;
            case ILLUSIONIST -> "Thrown-grip kills: " + store.getCounter(playerId, "illusionist_kills") + "/" + cfg.illusionistThrownKillGoal;
            case KITSUNE -> "Foxfire kills: " + store.getCounter(playerId, "kitsune_kills") + "/" + cfg.kitsuneFoxfireKillGoal;
        };
    }

    public static void onDisconnect(UUID playerId) {
        onDisconnect(null, playerId);
    }

    public static void onDisconnect(MinecraftServer server, UUID playerId) {
        if (playerId == null) return;
        FIRE_TRIALS.remove(playerId);
        DIVINITY_WARDEN_TICKS.remove(playerId);
        if (server != null) {
            RitualStore.get(server).setCounter(playerId, "fire_god_lava_sec", 0);
        }
    }

    public static void clearRuntimeState() {
        FIRE_TRIALS.clear();
        DIVINITY_WARDEN_TICKS.clear();
        ENTITY_CREDITS.clear();
    }
}
