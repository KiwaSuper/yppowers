package com.yppowers.progression;

import com.yppowers.YPPowersMod;
import com.yppowers.artifact.GrimoireSystem;
import com.yppowers.config.YPConfig;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.Power;
import com.yppowers.core.PowerId;
import com.yppowers.system.CooldownSystem;
import com.yppowers.system.EnergySystem;
import com.yppowers.system.GraceSystem;
import com.yppowers.system.TestModeSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.advancement.AdvancementProgress;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Clean central Awakening orchestrator.
 * Handles unlock/Grace/Bleeding/cooldown gating, F6 destructive confirmations, and advancement grants,
 * delegating power-specific Awakening behavior cleanly to each {@link Power} implementation.
 */
public final class AwakeningSystem {
    public record PendingConfirmation(PowerId powerId, String actionId, int expiresAtTick) {}

    private static final Map<UUID, PendingConfirmation> PENDING_CONFIRMATIONS = new ConcurrentHashMap<>();

    private AwakeningSystem() {}

    public static boolean isAwakened(MinecraftServer server, UUID playerId, PowerId powerId) {
        if (server == null || playerId == null || powerId == null) return false;
        if (!YPConfig.get().awakenings.enabled) return false;
        return RitualSystem.isAwakeningUnlocked(server, playerId, powerId);
    }

    public static boolean tryGrimoireUnlock(ServerPlayerEntity player) {
        if (player == null || !player.isAlive() || player.isRemoved()) return false;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null || !YPConfig.get().awakenings.enabled) return false;
        if (GraceSystem.blockAbility(player)) return false;
        if (EnergySystem.get(server).isBleeding(player.getUuid())) return false;

        Power power = PlayerDataStore.get(server).getPower(player);
        if (power == null || isAwakened(server, player.getUuid(), power.id())) return false;
        if (!GrimoireSystem.hasGrimoire(player)) return false;

        RitualStore.get(server).unlockAwakening(player.getUuid(), power.id());
        if (player.getEntityWorld() instanceof ServerWorld world) {
            VfxSystem.risingHelix(world, ParticleTypes.TOTEM_OF_UNDYING, player.getEntityPos(), 1.3, 2.8, 28);
            VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 1.0f, 1.0f);
        }
        String suffix = power.hasActiveAwakening()
                ? " Press Shift+V to activate it!"
                : " It is now active passively!";
        player.sendMessage(Text.literal(power.id().displayName()
                + " Awakening permanently unlocked via Grimoire of Light!" + suffix)
                .formatted(Formatting.AQUA, Formatting.BOLD), false);
        return true;
    }

    public static void activate(ServerPlayerEntity player) {
        if (player == null || !player.isAlive() || player.isRemoved()) return;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return;

        Power power = PlayerDataStore.get(server).getPower(player);
        boolean bypassingForTimeDomainExit = power != null && power.id() == PowerId.TIME_WARPER
                && com.yppowers.power.timewarper.TimeDomainManager.isInTimeDomain(player);
        if (bypassingForTimeDomainExit) {
            power.onAwakeningActivate(player);
            return;
        }

        if (!YPConfig.get().awakenings.enabled) return;
        if (GraceSystem.blockAbility(player)) return;

        if (EnergySystem.get(server).isBleeding(player.getUuid())) {
            player.sendMessage(Text.literal("You are Bleeding. Awakening is disabled until it ends.")
                    .formatted(Formatting.RED), true);
            return;
        }

        if (power == null) {
            player.sendMessage(Text.literal("You do not have a power assigned.").formatted(Formatting.GRAY), true);
            return;
        }

        if (!isAwakened(server, player.getUuid(), power.id())) {
            if (tryGrimoireUnlock(player)) return;
            player.sendMessage(Text.literal("Awakening locked! Complete your Ritual ("
                    + RitualSystem.progressSummary(server, player.getUuid(), power.id())
                    + ") or carry the Grimoire of Light and press Awakening to unlock permanently.")
                    .formatted(Formatting.YELLOW), true);
            return;
        }

        if (!power.hasActiveAwakening()) {
            player.sendMessage(Text.literal(power.id().displayName() + " Awakening is always active passively!")
                    .formatted(Formatting.GOLD), true);
            return;
        }

        CooldownSystem cds = CooldownSystem.get(server);
        if (!TestModeSystem.isEnabled(player.getUuid())
                && !cds.checkReady(player, power.awakeningCooldownKey(), power.id().displayName() + " Awakening")) {
            return;
        }

        double cost = TestModeSystem.isEnabled(player.getUuid())
                ? 0.0 : power.awakeningEnergyCost(player);
        if (cost > 0.0 && !EnergySystem.get(server).trySpend(player, cost, power.id().displayName() + " Awakening")) {
            return;
        }

        power.onAwakeningActivate(player);
    }

    public static void clearPendingConfirmation(UUID playerId) {
        if (playerId != null) PENDING_CONFIRMATIONS.remove(playerId);
    }

    public static void requestDestructiveConfirmation(ServerPlayerEntity player, PowerId powerId, String actionId, String prompt) {
        if (player == null || player.getEntityWorld().getServer() == null) return;
        int timeoutTicks = YPConfig.get().awakenings.confirmationTimeoutSeconds * 20;
        int expires = player.getEntityWorld().getServer().getTicks() + timeoutTicks;
        PENDING_CONFIRMATIONS.put(player.getUuid(), new PendingConfirmation(powerId, actionId, expires));
        player.sendMessage(Text.literal(prompt + " Press F6 within "
                + YPConfig.get().awakenings.confirmationTimeoutSeconds + "s to confirm.")
                .formatted(Formatting.GOLD, Formatting.BOLD), false);
    }

    public static void confirmDestructiveAction(ServerPlayerEntity player) {
        if (player == null || !player.isAlive() || player.isRemoved() || player.isSpectator()) return;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null || !YPConfig.get().awakenings.enabled || GraceSystem.blockAbility(player)) return;
        if (EnergySystem.get(server).isBleeding(player.getUuid())) {
            player.sendMessage(Text.literal("You are Bleeding. Awakening is disabled until it ends.").formatted(Formatting.RED), true);
            return;
        }

        PendingConfirmation pending = PENDING_CONFIRMATIONS.remove(player.getUuid());
        if (pending == null || pending.expiresAtTick() < server.getTicks()) {
            player.sendMessage(Text.literal("No pending Awakening confirmation.").formatted(Formatting.GRAY), true);
            return;
        }

        Power power = PlayerDataStore.get(server).getPower(player);
        if (power == null || power.id() != pending.powerId()) {
            player.sendMessage(Text.literal("Power changed; confirmation cancelled.").formatted(Formatting.YELLOW), true);
            return;
        }

        if (!isAwakened(server, player.getUuid(), power.id())) return;
        if (!TestModeSystem.isEnabled(player.getUuid())
                && !CooldownSystem.get(server).checkReady(player, power.awakeningCooldownKey(), power.id().displayName() + " Awakening")) {
            return;
        }
        power.onAwakeningConfirm(player, pending.actionId());
    }

    public static void tickPlayer(ServerPlayerEntity player) {
        if (player == null || !player.isAlive() || player.isSpectator() || player.getEntityWorld().getServer() == null) return;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (!YPConfig.get().awakenings.enabled || GraceSystem.isActive(server)) return;

        Power power = PlayerDataStore.get(server).getPower(player);
        if (power != null && isAwakened(server, player.getUuid(), power.id())) {
            power.onAwakeningTick(player);
        }
    }

    public static int cooldownTicks(ServerPlayerEntity player, Power power) {
        if (player == null || power == null || player.getEntityWorld().getServer() == null) return 0;
        return CooldownSystem.get(player.getEntityWorld().getServer())
                .getRemaining(player.getUuid(), power.awakeningCooldownKey());
    }

    public static void grantAdvancement(ServerPlayerEntity player, String advancementPath) {
        if (player == null || player.getEntityWorld().getServer() == null) return;
        Identifier id = Identifier.of(YPPowersMod.MOD_ID, advancementPath);
        AdvancementEntry entry = player.getEntityWorld().getServer().getAdvancementLoader().get(id);
        if (entry == null) return;
        AdvancementProgress progress = player.getAdvancementTracker().getProgress(entry);
        if (progress.isDone()) return;
        for (String criterion : progress.getUnobtainedCriteria()) {
            player.getAdvancementTracker().grantCriterion(entry, criterion);
        }
    }

    public static void onDisconnect(UUID playerId) {
        if (playerId != null) PENDING_CONFIRMATIONS.remove(playerId);
    }

    public static void clearRuntimeState() {
        PENDING_CONFIRMATIONS.clear();
    }
}
