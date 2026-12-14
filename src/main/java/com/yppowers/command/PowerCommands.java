package com.yppowers.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.yppowers.artifact.GrimoireSystem;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.Power;
import com.yppowers.core.PowerId;
import com.yppowers.network.YPNetworking;
import com.yppowers.progression.RitualSystem;
import com.yppowers.system.EnergySystem;
import com.yppowers.system.TestModeSystem;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

/** Player-facing and power-assignment subcommands under {@code /yp}. */
final class PowerCommands {
    private PowerCommands() {}

    static void attach(LiteralArgumentBuilder<ServerCommandSource> yp) {
        yp.then(CommandManager.literal("guide")
                .executes(ctx -> {
                    YPNetworking.sendOpenGuide(ctx.getSource().getPlayerOrThrow());
                    return 1;
                }));

        yp.then(CommandManager.literal("status")
                .executes(ctx -> reportStatus(ctx.getSource(), ctx.getSource().getPlayerOrThrow())));

        yp.then(CommandManager.literal("rituals")
                .executes(ctx -> {
                    ServerPlayerEntity self = ctx.getSource().getPlayerOrThrow();
                    MinecraftServer server = ctx.getSource().getServer();
                    PowerId id = PlayerDataStore.get(server).getPowerId(self.getUuid());
                    if (id == null) {
                        ctx.getSource().sendFeedback(() -> Text.literal("No power assigned.").formatted(Formatting.YELLOW), false);
                        return 1;
                    }
                    String summary = RitualSystem.progressSummary(server, self.getUuid(), id);
                    ctx.getSource().sendFeedback(() -> Text.literal("Ritual (" + id.displayName() + "): " + summary)
                            .formatted(Formatting.GOLD), false);
                    return 1;
                }));

        yp.then(CommandManager.literal("reset")
                .executes(ctx -> {
                    ServerPlayerEntity self = ctx.getSource().getPlayerOrThrow();
                    Power power = PlayerDataStore.get(ctx.getSource().getServer()).getPower(self);
                    if (power == null) {
                        ctx.getSource().sendFeedback(() -> Text.literal("You do not have a power assigned.").formatted(Formatting.YELLOW), false);
                        return 1;
                    }
                    if (GrimoireSystem.isSkillsetActive(self)) {
                        ctx.getSource().sendFeedback(() -> Text.literal("Exit Grimoire Mode (Shift+V) before resetting power gear.")
                                .formatted(Formatting.YELLOW), false);
                        return 1;
                    }
                    power.onJoin(self);
                    ctx.getSource().sendFeedback(() -> Text.literal("Restored " + power.id().displayName() + " gear.")
                            .formatted(Formatting.GOLD), false);
                    return 1;
                }));

        yp.then(CommandManager.literal("self-help")
                .then(CommandManager.literal("enable")
                        .requires(YPCommands::isOp)
                        .executes(ctx -> {
                            PlayerDataStore.get(ctx.getSource().getServer()).setSelfHelpEnabled(true);
                            ctx.getSource().sendFeedback(() -> Text.literal("Self-help power assignment enabled (one-time use per player).")
                                    .formatted(Formatting.GREEN), true);
                            return 1;
                        }))
                .then(CommandManager.literal("disable")
                        .requires(YPCommands::isOp)
                        .executes(ctx -> {
                            PlayerDataStore.get(ctx.getSource().getServer()).setSelfHelpEnabled(false);
                            ctx.getSource().sendFeedback(() -> Text.literal("Self-help power assignment disabled.")
                                    .formatted(Formatting.YELLOW), true);
                            return 1;
                        }))
                .then(CommandManager.literal("status")
                        .executes(ctx -> {
                            boolean enabled = PlayerDataStore.get(ctx.getSource().getServer()).isSelfHelpEnabled();
                            ctx.getSource().sendFeedback(() -> Text.literal("Self-help power assignment is currently "
                                            + (enabled ? "ENABLED" : "DISABLED") + ".")
                                    .formatted(enabled ? Formatting.GREEN : Formatting.YELLOW), false);
                            return 1;
                        }))
                .then(CommandManager.literal("reset")
                        .requires(YPCommands::isOp)
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> {
                                    ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                                    boolean cleared = PlayerDataStore.get(ctx.getSource().getServer()).resetSelfHelpUsed(target.getUuid());
                                    ctx.getSource().sendFeedback(() -> Text.literal(cleared
                                                    ? "Reset self-help usage for " + target.getName().getString() + "."
                                                    : target.getName().getString() + " had not used self-help yet.")
                                            .formatted(cleared ? Formatting.GREEN : Formatting.YELLOW), true);
                                    return 1;
                                })))
                .then(CommandManager.argument("power", StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            for (PowerId id : PowerId.values()) builder.suggest(id.id());
                            return builder.buildFuture();
                        })
                        .executes(ctx -> {
                            ServerPlayerEntity self = ctx.getSource().getPlayerOrThrow();
                            if (GrimoireSystem.isSkillsetActive(self)) {
                                ctx.getSource().sendError(Text.literal("Exit Grimoire Mode (Shift+V) before using self-help power assignment.").formatted(Formatting.RED));
                                return 0;
                            }
                            PlayerDataStore store = PlayerDataStore.get(ctx.getSource().getServer());
                            if (!store.isSelfHelpEnabled()) {
                                ctx.getSource().sendError(Text.literal("Self-help power assignment is currently disabled.").formatted(Formatting.RED));
                                return 0;
                            }
                            if (store.hasUsedSelfHelp(self.getUuid())) {
                                ctx.getSource().sendError(Text.literal("You have already used your one-time self-help power assignment.").formatted(Formatting.RED));
                                return 0;
                            }
                            String raw = StringArgumentType.getString(ctx, "power");
                            PowerId id = PowerId.fromId(raw);
                            if (id == null) {
                                ctx.getSource().sendError(Text.literal("Unknown power: " + raw).formatted(Formatting.RED));
                                return 0;
                            }
                            store.assignPower(self, id);
                            store.markSelfHelpUsed(self.getUuid());
                            YPNetworking.syncHud(self);
                            ctx.getSource().sendFeedback(() -> Text.literal("Assigned " + id.displayName()
                                    + " to yourself (one-time self-help used).").formatted(Formatting.GREEN), false);
                            return 1;
                        })));

        yp.then(CommandManager.literal("power")
                .then(CommandManager.literal("assign")
                        .requires(YPCommands::isOp)
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .then(CommandManager.argument("power", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            for (PowerId id : PowerId.values()) builder.suggest(id.id());
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> {
                                            ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                                            String raw = StringArgumentType.getString(ctx, "power");
                                            PowerId id = PowerId.fromId(raw);
                                            if (id == null) {
                                                ctx.getSource().sendError(Text.literal("Unknown power: " + raw).formatted(Formatting.RED));
                                                return 0;
                                            }
                                            PlayerDataStore.get(ctx.getSource().getServer()).assignPower(target, id);
                                            ctx.getSource().sendFeedback(() -> Text.literal("Assigned " + id.displayName()
                                                    + " to " + target.getName().getString()).formatted(Formatting.GREEN), true);
                                            return 1;
                                        }))))
                .then(CommandManager.literal("clear")
                        .requires(YPCommands::isOp)
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> {
                                    ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                                    PlayerDataStore.get(ctx.getSource().getServer()).clearPower(target);
                                    ctx.getSource().sendFeedback(() -> Text.literal("Cleared power for "
                                            + target.getName().getString()).formatted(Formatting.GREEN), true);
                                    return 1;
                                })))
                .then(CommandManager.literal("check")
                        .executes(ctx -> reportPower(ctx.getSource(), ctx.getSource().getPlayerOrThrow()))
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .requires(YPCommands::isOp)
                                .executes(ctx -> reportPower(ctx.getSource(), EntityArgumentType.getPlayer(ctx, "player")))))
                .then(CommandManager.literal("list")
                        .executes(ctx -> {
                            List<String> names = new ArrayList<>();
                            for (PowerId id : PowerId.values()) names.add(id.id() + " (" + id.displayName() + ")");
                            ctx.getSource().sendFeedback(() -> Text.literal("Available powers (" + names.size() + "): "
                                    + String.join(", ", names)).formatted(Formatting.AQUA), false);
                            return 1;
                        })));
    }

    private static int reportStatus(ServerCommandSource source, ServerPlayerEntity player) {
        MinecraftServer server = source.getServer();
        PowerId id = PlayerDataStore.get(server).getPowerId(player.getUuid());
        EnergySystem energy = EnergySystem.get(server);
        String name = id != null ? id.displayName() : "None";
        source.sendFeedback(() -> Text.literal("Power: " + name
                + (GrimoireSystem.isSkillsetActive(player) ? " [Grimoire Active]" : "")
                + (TestModeSystem.isEnabled(player.getUuid()) ? " [TEST MODE]" : ""))
                .formatted(Formatting.GOLD), false);
        source.sendFeedback(() -> Text.literal(String.format("Energy: %.1f", energy.getEnergy(player.getUuid())))
                .formatted(Formatting.LIGHT_PURPLE), false);
        if (id != null) {
            source.sendFeedback(() -> Text.literal("Ritual: " + RitualSystem.progressSummary(server, player.getUuid(), id))
                    .formatted(Formatting.AQUA), false);
        }
        return 1;
    }

    private static int reportPower(ServerCommandSource source, ServerPlayerEntity target) {
        PowerId id = PlayerDataStore.get(source.getServer()).getPowerId(target.getUuid());
        String display = id != null ? id.displayName() + " (" + id.id() + ")" : "None";
        source.sendFeedback(() -> Text.literal(target.getName().getString() + "'s Power: " + display)
                .formatted(Formatting.YELLOW), false);
        return 1;
    }
}
