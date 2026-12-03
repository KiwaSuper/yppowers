package com.yppowers.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.yppowers.config.YPConfig;
import com.yppowers.system.AllianceSystem;
import com.yppowers.system.CombatTagSystem;
import com.yppowers.system.CooldownSystem;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Consent-based alliance commands under {@code /yp alliance}. */
final class AllianceCommands {
    private AllianceCommands() {}

    static void attach(LiteralArgumentBuilder<ServerCommandSource> yp) {
        yp.then(CommandManager.literal("alliance")
                .then(CommandManager.literal("invite")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> sendInvite(ctx.getSource(), EntityArgumentType.getPlayer(ctx, "player")))))
                .then(CommandManager.literal("add")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> sendInvite(ctx.getSource(), EntityArgumentType.getPlayer(ctx, "player")))))
                .then(CommandManager.literal("accept")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> {
                                    ServerPlayerEntity self = ctx.getSource().getPlayerOrThrow();
                                    ServerPlayerEntity sender = EntityArgumentType.getPlayer(ctx, "player");
                                    if (blockInCombat(ctx.getSource(), self, self) || blockInCombat(ctx.getSource(), self, sender)) return 0;
                                    MinecraftServer server = ctx.getSource().getServer();
                                    AllianceSystem alliances = AllianceSystem.get(server);
                                    if (!alliances.acceptInvite(self.getUuid(), sender.getUuid(), server.getTicks())) {
                                        ctx.getSource().sendError(Text.literal("No pending alliance invite from "
                                                + sender.getName().getString() + ".").formatted(Formatting.RED));
                                        return 0;
                                    }
                                    alliances.rememberName(self.getUuid(), self.getName().getString());
                                    alliances.rememberName(sender.getUuid(), sender.getName().getString());
                                    ctx.getSource().sendFeedback(() -> Text.literal("You are now allied with "
                                            + sender.getName().getString() + "!").formatted(Formatting.GREEN), false);
                                    sender.sendMessage(Text.literal(self.getName().getString()
                                            + " accepted your alliance invite!").formatted(Formatting.GREEN));
                                    return 1;
                                })))
                .then(CommandManager.literal("decline")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> {
                                    ServerPlayerEntity self = ctx.getSource().getPlayerOrThrow();
                                    ServerPlayerEntity sender = EntityArgumentType.getPlayer(ctx, "player");
                                    MinecraftServer server = ctx.getSource().getServer();
                                    if (!AllianceSystem.get(server).declineInvite(self.getUuid(), sender.getUuid(), server.getTicks())) {
                                        ctx.getSource().sendError(Text.literal("No pending alliance invite from "
                                                + sender.getName().getString() + ".").formatted(Formatting.RED));
                                        return 0;
                                    }
                                    ctx.getSource().sendFeedback(() -> Text.literal("Declined alliance invite from "
                                            + sender.getName().getString() + ".").formatted(Formatting.YELLOW), false);
                                    sender.sendMessage(Text.literal(self.getName().getString()
                                            + " declined your alliance invite.").formatted(Formatting.YELLOW));
                                    return 1;
                                })))
                .then(CommandManager.literal("remove")
                        .then(CommandManager.argument("player", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    ServerPlayerEntity self = ctx.getSource().getPlayer();
                                    if (self == null) return builder.buildFuture();
                                    MinecraftServer server = ctx.getSource().getServer();
                                    AllianceSystem alliances = AllianceSystem.get(server);
                                    List<String> names = new ArrayList<>();
                                    for (UUID allyId : alliances.getAllies(self.getUuid())) {
                                        names.add(alliances.getDisplayName(server, allyId));
                                    }
                                    return CommandSource.suggestMatching(names, builder);
                                })
                                .executes(ctx -> {
                                    ServerPlayerEntity self = ctx.getSource().getPlayerOrThrow();
                                    String targetName = StringArgumentType.getString(ctx, "player");
                                    MinecraftServer server = ctx.getSource().getServer();
                                    AllianceSystem alliances = AllianceSystem.get(server);
                                    ServerPlayerEntity onlineTarget = server.getPlayerManager().getPlayer(targetName);
                                    UUID targetId = onlineTarget != null ? onlineTarget.getUuid()
                                            : alliances.findAllyUuidByName(server, self.getUuid(), targetName);

                                    if (self.getUuid().equals(targetId) || self.getName().getString().equalsIgnoreCase(targetName)) {
                                        ctx.getSource().sendError(Text.literal("You cannot remove yourself from your alliances.").formatted(Formatting.RED));
                                        return 0;
                                    }
                                    if (targetId == null || !alliances.getAllies(self.getUuid()).contains(targetId)) {
                                        ctx.getSource().sendError(Text.literal("You are not allied with " + targetName + ".").formatted(Formatting.RED));
                                        return 0;
                                    }
                                    if (blockInCombat(ctx.getSource(), self, self)
                                            || (onlineTarget != null && blockInCombat(ctx.getSource(), self, onlineTarget))) {
                                        return 0;
                                    }
                                    String displayName = onlineTarget != null
                                            ? onlineTarget.getName().getString()
                                            : alliances.getDisplayName(server, targetId);
                                    alliances.removeAlliance(self.getUuid(), targetId);
                                    ctx.getSource().sendFeedback(() -> Text.literal("Removed alliance with " + displayName)
                                            .formatted(Formatting.YELLOW), false);
                                    if (onlineTarget != null) {
                                        onlineTarget.sendMessage(Text.literal(self.getName().getString()
                                                + " removed their alliance with you.").formatted(Formatting.RED));
                                    }
                                    return 1;
                                })))
                .then(CommandManager.literal("list")
                        .executes(ctx -> {
                            ServerPlayerEntity self = ctx.getSource().getPlayerOrThrow();
                            MinecraftServer server = ctx.getSource().getServer();
                            AllianceSystem alliances = AllianceSystem.get(server);
                            Set<UUID> allyIds = alliances.getAllies(self.getUuid());
                            if (allyIds.isEmpty()) {
                                ctx.getSource().sendFeedback(() -> Text.literal("You have no allies.").formatted(Formatting.YELLOW), false);
                                return 1;
                            }
                            List<String> names = new ArrayList<>(allyIds.size());
                            for (UUID id : allyIds) {
                                boolean online = server.getPlayerManager().getPlayer(id) != null;
                                String display = alliances.getDisplayName(server, id);
                                names.add(online ? display : display + " (offline)");
                            }
                            ctx.getSource().sendFeedback(() -> Text.literal("Allies (" + names.size() + "): "
                                    + String.join(", ", names)).formatted(Formatting.GREEN), false);
                            return 1;
                        })));
    }

    private static boolean blockInCombat(ServerCommandSource source, ServerPlayerEntity self, ServerPlayerEntity subject) {
        if (YPConfig.get().combat.enabled && YPConfig.get().combat.blockAllianceChangesInCombat
                && CombatTagSystem.isTagged(subject.getUuid())) {
            String who = subject == self ? "You cannot" : subject.getName().getString() + " cannot";
            source.sendError(Text.literal(who + " change alliances while in PvP combat ("
                    + CooldownSystem.formatSeconds(CombatTagSystem.getRemainingTicks(subject.getUuid())) + " remaining).")
                    .formatted(Formatting.RED));
            return true;
        }
        return false;
    }

    private static int sendInvite(ServerCommandSource source, ServerPlayerEntity other)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity self = source.getPlayerOrThrow();
        if (blockInCombat(source, self, self) || blockInCombat(source, self, other)) return 0;
        MinecraftServer server = source.getServer();
        AllianceSystem.InviteResult result = AllianceSystem.get(server).sendInvite(self.getUuid(), other.getUuid(), server.getTicks());
        switch (result) {
            case SELF_INVITE -> {
                source.sendError(Text.literal("You cannot ally with yourself.").formatted(Formatting.RED));
                return 0;
            }
            case ALREADY_ALLIED -> {
                source.sendError(Text.literal("You are already allied with " + other.getName().getString() + ".").formatted(Formatting.YELLOW));
                return 0;
            }
            case ALREADY_PENDING -> {
                source.sendError(Text.literal("You already have a pending invite to " + other.getName().getString() + ".").formatted(Formatting.YELLOW));
                return 0;
            }
            case SENT -> {
                String senderName = self.getName().getString();
                source.sendFeedback(() -> Text.literal("Sent alliance invite to " + other.getName().getString()
                        + " (expires in 60s).").formatted(Formatting.AQUA), false);
                MutableText acceptBtn = Text.literal("[Accept]")
                        .formatted(Formatting.GREEN, Formatting.BOLD)
                        .styled(s -> s.withClickEvent(new ClickEvent.RunCommand("/yp alliance accept " + senderName))
                                .withHoverEvent(new HoverEvent.ShowText(Text.literal("Accept alliance with " + senderName))));
                MutableText declineBtn = Text.literal("[Decline]")
                        .formatted(Formatting.RED, Formatting.BOLD)
                        .styled(s -> s.withClickEvent(new ClickEvent.RunCommand("/yp alliance decline " + senderName))
                                .withHoverEvent(new HoverEvent.ShowText(Text.literal("Decline alliance invite"))));
                other.sendMessage(Text.literal(senderName + " invited you to an alliance! ")
                        .formatted(Formatting.GOLD).append(acceptBtn).append(Text.literal(" ")).append(declineBtn));
                return 1;
            }
        }
        return 0;
    }
}
