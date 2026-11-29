package com.yppowers.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.permission.Permission;
import net.minecraft.command.permission.PermissionLevel;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;

/** Root command registrar delegating cleanly to Power, Alliance, and Admin command modules. */
public final class YPCommands {
    private YPCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register(YPCommands::registerAll);
    }

    static boolean isOp(ServerCommandSource source) {
        return source.getPermissions().hasPermission(new Permission.Level(PermissionLevel.GAMEMASTERS));
    }

    private static void registerAll(CommandDispatcher<ServerCommandSource> dispatcher,
                                    CommandRegistryAccess registryAccess,
                                    CommandManager.RegistrationEnvironment environment) {
        AdminCommands.registerRoot(dispatcher);

        LiteralArgumentBuilder<ServerCommandSource> yp = CommandManager.literal("yp");
        PowerCommands.attach(yp);
        AllianceCommands.attach(yp);
        AdminCommands.attach(yp);
        dispatcher.register(yp);
    }
}
