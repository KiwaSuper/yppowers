package com.yppowers.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.yppowers.artifact.ArtifactSpawnSystem;
import com.yppowers.artifact.ArtifactStore;
import com.yppowers.config.YPConfig;
import com.yppowers.item.YPItems;
import com.yppowers.network.YPNetworking;
import com.yppowers.system.CombatTagSystem;
import com.yppowers.system.CooldownSystem;
import com.yppowers.system.EnergySystem;
import com.yppowers.system.FlightSystem;
import com.yppowers.system.FreezeSystem;
import com.yppowers.system.GlobalHealthSystem;
import com.yppowers.system.GraceSystem;
import com.yppowers.system.TestModeSystem;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

/** Operator commands: /grace, /yp energy, combat, cooldown, health, config, test, artifact, web_slingers. */
final class AdminCommands {
    private AdminCommands() {}

    static void registerRoot(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("grace")
                .requires(YPCommands::isOp)
                .then(CommandManager.argument("minutes", IntegerArgumentType.integer(0, Integer.MAX_VALUE / 1200))
                        .executes(ctx -> {
                            int minutes = IntegerArgumentType.getInteger(ctx, "minutes");
                            MinecraftServer server = ctx.getSource().getServer();
                            GraceSystem grace = GraceSystem.get(server);
                            if (minutes == 0) {
                                boolean wasActive = grace.getTicksRemaining() > 0;
                                grace.setTicksRemaining(0);
                                if (wasActive) {
                                    server.getPlayerManager().broadcast(
                                            Text.literal("Grace period ended by an administrator. Abilities and PvP are enabled again.")
                                                    .formatted(Formatting.GREEN), false);
                                }
                                ctx.getSource().sendFeedback(() -> Text.literal(wasActive
                                        ? "Grace period disabled." : "No grace period was active."), true);
                                return 1;
                            }
                            grace.setTicksRemaining(Math.multiplyExact(minutes, 1200));
                            CombatTagSystem.clearAll();
                            FlightSystem.clearForGrace(server);
                            FreezeSystem.clearAllWithSync(server);
                            EnergySystem energy = EnergySystem.get(server);
                            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                                energy.clearBleeding(p.getUuid());
                                YPNetworking.syncHud(p);
                            }
                            server.getPlayerManager().broadcast(
                                    Text.literal("Grace period started for " + minutes
                                            + (minutes == 1 ? " minute" : " minutes")
                                            + ". Abilities and PvP are disabled.").formatted(Formatting.GOLD), false);
                            ctx.getSource().sendFeedback(() -> Text.literal("Grace period set to " + minutes + " minute(s)."), true);
                            return 1;
                        })));
    }

    static void attach(LiteralArgumentBuilder<ServerCommandSource> yp) {
        yp.then(CommandManager.literal("energy")
                .requires(YPCommands::isOp)
                .then(CommandManager.argument("player", EntityArgumentType.player())
                        .then(CommandManager.literal("set")
                                .then(CommandManager.argument("amount", DoubleArgumentType.doubleArg(0.0, 100000.0))
                                        .executes(ctx -> {
                                            ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                                            double amount = DoubleArgumentType.getDouble(ctx, "amount");
                                            EnergySystem energy = EnergySystem.get(ctx.getSource().getServer());
                                            energy.setEnergy(target.getUuid(), amount);
                                            energy.clearBleeding(target.getUuid());
                                            YPNetworking.syncHud(target);
                                            ctx.getSource().sendFeedback(() -> Text.literal("Set " + target.getName().getString()
                                                    + "'s Energy to " + amount + ".").formatted(Formatting.GREEN), true);
                                            return 1;
                                        })))
                        .then(CommandManager.literal("get")
                                .executes(ctx -> {
                                    ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                                    double val = EnergySystem.get(ctx.getSource().getServer()).getEnergy(target.getUuid());
                                    ctx.getSource().sendFeedback(() -> Text.literal(target.getName().getString()
                                            + " Energy: " + String.format("%.1f / %.1f", val, YPConfig.get().energy.maxEnergy))
                                            .formatted(Formatting.AQUA), false);
                                    return 1;
                                }))));

        yp.then(CommandManager.literal("combat")
                .requires(YPCommands::isOp)
                .then(CommandManager.literal("clear")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> {
                                    ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                                    CombatTagSystem.clearTag(target.getUuid());
                                    YPNetworking.syncHud(target);
                                    ctx.getSource().sendFeedback(() -> Text.literal("Cleared combat tag for "
                                            + target.getName().getString() + ".").formatted(Formatting.GREEN), true);
                                    return 1;
                                }))));

        yp.then(CommandManager.literal("cooldown")
                .requires(YPCommands::isOp)
                .then(CommandManager.literal("clear")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> {
                                    ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                                    CooldownSystem.get(ctx.getSource().getServer()).clearAll(target.getUuid());
                                    YPNetworking.syncHud(target);
                                    ctx.getSource().sendFeedback(() -> Text.literal("Cleared all cooldowns for "
                                            + target.getName().getString() + ".").formatted(Formatting.GREEN), true);
                                    return 1;
                                }))));

        yp.then(CommandManager.literal("health")
                .requires(YPCommands::isOp)
                .then(CommandManager.literal("enable").executes(ctx -> {
                    YPConfig.get().general.globalHealthEnabled = true;
                    YPConfig.save();
                    GlobalHealthSystem.applyAll(ctx.getSource().getServer());
                    ctx.getSource().sendFeedback(() -> Text.literal("Global player health enabled ("
                            + YPConfig.get().general.globalPlayerHealth + " HP).").formatted(Formatting.GREEN), true);
                    return 1;
                }))
                .then(CommandManager.literal("disable").executes(ctx -> {
                    YPConfig.get().general.globalHealthEnabled = false;
                    YPConfig.save();
                    GlobalHealthSystem.applyAll(ctx.getSource().getServer());
                    ctx.getSource().sendFeedback(() -> Text.literal("Global player health disabled.").formatted(Formatting.YELLOW), true);
                    return 1;
                }))
                .then(CommandManager.literal("status").executes(ctx -> {
                    YPConfig cfg = YPConfig.get();
                    ctx.getSource().sendFeedback(() -> Text.literal("Global player health: "
                            + (cfg.general.globalHealthEnabled ? "enabled (" + cfg.general.globalPlayerHealth + " HP)" : "disabled"))
                            .formatted(Formatting.YELLOW), false);
                    return 1;
                })));

        yp.then(CommandManager.literal("config")
                .requires(YPCommands::isOp)
                .then(CommandManager.literal("reload").executes(ctx -> {
                    if (!YPConfig.reload()) {
                        ctx.getSource().sendFeedback(() -> Text.literal(
                                "Failed to reload config/yppowers.json (invalid JSON); keeping existing configuration.")
                                .formatted(Formatting.RED), false);
                        return 0;
                    }
                    ArtifactSpawnSystem.serverStarted(ctx.getSource().getServer());
                    GlobalHealthSystem.applyAll(ctx.getSource().getServer());
                    var store = com.yppowers.core.PlayerDataStore.get(ctx.getSource().getServer());
                    for (ServerPlayerEntity p : ctx.getSource().getServer().getPlayerManager().getPlayerList()) {
                        var power = store.getPower(p);
                        if (power != null) power.onConfigReload(p);
                        YPNetworking.syncHud(p);
                    }
                    ctx.getSource().sendFeedback(() -> Text.literal("Reloaded config/yppowers.json.").formatted(Formatting.GREEN), true);
                    return 1;
                })));

        yp.then(CommandManager.literal("test")
                .requires(YPCommands::isOp)
                .then(CommandManager.argument("player", EntityArgumentType.player())
                        .then(CommandManager.literal("on").executes(ctx -> setTestMode(ctx.getSource(), EntityArgumentType.getPlayer(ctx, "player"), true)))
                        .then(CommandManager.literal("off").executes(ctx -> setTestMode(ctx.getSource(), EntityArgumentType.getPlayer(ctx, "player"), false)))
                        .then(CommandManager.literal("status").executes(ctx -> {
                            ServerPlayerEntity t = EntityArgumentType.getPlayer(ctx, "player");
                            boolean on = TestModeSystem.isEnabled(t.getUuid());
                            ctx.getSource().sendFeedback(() -> Text.literal(t.getName().getString() + " Test Mode: " + (on ? "ON" : "OFF"))
                                    .formatted(on ? Formatting.LIGHT_PURPLE : Formatting.GRAY), false);
                            return 1;
                        }))));

        yp.then(CommandManager.literal("artifact")
                .requires(YPCommands::isOp)
                .then(CommandManager.literal("spawn")
                        .then(CommandManager.literal("grimoire").executes(ctx -> spawnArtifact(ctx.getSource(), true)))
                        .then(CommandManager.literal("gauntlet").executes(ctx -> spawnArtifact(ctx.getSource(), false))))
                .then(CommandManager.literal("give")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .then(CommandManager.literal("grimoire").executes(ctx -> giveArtifact(ctx.getSource(), EntityArgumentType.getPlayer(ctx, "player"), true)))
                                .then(CommandManager.literal("gauntlet").executes(ctx -> giveArtifact(ctx.getSource(), EntityArgumentType.getPlayer(ctx, "player"), false)))))
                .then(CommandManager.literal("status").executes(ctx -> {
                    ArtifactStore store = ArtifactStore.get(ctx.getSource().getServer());
                    ctx.getSource().sendFeedback(() -> Text.literal("Grimoire of Light: gen=" + store.grimoireGeneration
                            + ", active=" + store.grimoireActive
                            + (store.grimoireLastPos != null ? ", lastPos=" + store.grimoireLastPos.toShortString() : ""))
                            .formatted(Formatting.YELLOW), false);
                    ctx.getSource().sendFeedback(() -> Text.literal("Gauntlet of Darkness: gen=" + store.gauntletGeneration
                            + ", active=" + store.gauntletActive
                            + (store.gauntletLastPos != null ? ", lastPos=" + store.gauntletLastPos.toShortString() : ""))
                            .formatted(Formatting.DARK_PURPLE), false);
                    return 1;
                })));

        yp.then(CommandManager.literal("web_slingers")
                .requires(YPCommands::isOp)
                .then(CommandManager.literal("give")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> {
                                    ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                                    MinecraftServer server = ctx.getSource().getServer();
                                    if (!target.isAlive() || target.isSpectator()) {
                                        ctx.getSource().sendFeedback(() -> Text.literal(
                                                target.getName().getString() + " is not alive.").formatted(Formatting.RED), false);
                                        return 0;
                                    }
                                    if (!com.yppowers.core.PlayerDataStore.get(server).hasPower(target, com.yppowers.core.PowerId.SPIDEY)) {
                                        ctx.getSource().sendFeedback(() -> Text.literal(
                                                target.getName().getString() + " must have the Spidey power.").formatted(Formatting.RED), false);
                                        return 0;
                                    }
                                    ItemStack issued = com.yppowers.system.SoulboundItemSystem.ensureEquippedOrPresent(
                                            target, com.yppowers.core.PowerId.SPIDEY, "spidey_web_slingers", () -> {
                                                ItemStack stack = new ItemStack(YPItems.WEB_SLINGERS);
                                                stack.set(DataComponentTypes.CUSTOM_NAME,
                                                        Text.literal("Web Slingers").formatted(Formatting.AQUA, Formatting.BOLD));
                                                return stack;
                                            });
                                    if (issued.isEmpty()) {
                                        ctx.getSource().sendFeedback(() -> Text.literal(
                                                target.getName().getString() + " has no inventory space.").formatted(Formatting.RED), false);
                                        return 0;
                                    }
                                    ctx.getSource().sendFeedback(() -> Text.literal("Gave Web Slingers to "
                                            + target.getName().getString()).formatted(Formatting.GREEN), true);
                                    return 1;
                                }))));
    }

    private static int setTestMode(ServerCommandSource source, ServerPlayerEntity target, boolean enabled) {
        TestModeSystem.setEnabled(target.getUuid(), enabled);
        YPNetworking.syncHud(target);
        source.sendFeedback(() -> Text.literal("Test Mode " + (enabled ? "ENABLED" : "DISABLED")
                + " for " + target.getName().getString() + ".").formatted(Formatting.LIGHT_PURPLE), true);
        return 1;
    }

    private static int spawnArtifact(ServerCommandSource source, boolean isGrimoire) {
        BlockPos pos = ArtifactSpawnSystem.spawnArtifactInWorld(source.getServer(), isGrimoire);
        source.sendFeedback(() -> Text.literal("Spawned " + (isGrimoire ? "Grimoire of Light" : "Gauntlet of Darkness")
                + (pos != null ? " at " + pos.toShortString() : ".")).formatted(Formatting.GOLD), true);
        return 1;
    }

    private static int giveArtifact(ServerCommandSource source, ServerPlayerEntity target, boolean isGrimoire) {
        ArtifactSpawnSystem.giveToPlayer(target, isGrimoire);
        source.sendFeedback(() -> Text.literal("Gave " + (isGrimoire ? "Grimoire of Light" : "Gauntlet of Darkness")
                + " to " + target.getName().getString() + ".").formatted(Formatting.GOLD), true);
        return 1;
    }
}
