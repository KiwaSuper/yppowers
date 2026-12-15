package com.yppowers.system;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Single source of truth for mod-granted creative flight.
 * Prevents overlapping flight sources (Grimoire, Wither Ascendance, Shadow Archer Morph,
 * Boots of the Sky, Illusionist Cloud Flight) from clobbering each other or leaking flight on exit.
 */
public final class FlightSystem {
    public enum Source {
        BOOTS_OF_THE_SKY,
        ILLUSIONIST_CLOUD,
        SHADOW_ARCHER_MORPH,
        WITHER_ASCENDANCE,
        GRIMOIRE_OF_LIGHT
    }

    private static final Map<UUID, Set<Source>> ACTIVE_SOURCES = new ConcurrentHashMap<>();

    private FlightSystem() {}

    public static void grant(ServerPlayerEntity player, Source source) {
        if (player == null || source == null) return;
        Set<Source> sources = ACTIVE_SOURCES.computeIfAbsent(player.getUuid(), ignored -> EnumSet.noneOf(Source.class));
        sources.add(source);
        if (!player.isCreative() && !player.isSpectator()) {
            if (!player.getAbilities().allowFlying) {
                player.getAbilities().allowFlying = true;
                player.sendAbilitiesUpdate();
            }
        }
    }

    public static void revoke(ServerPlayerEntity player, Source source) {
        if (player == null || source == null) return;
        Set<Source> sources = ACTIVE_SOURCES.get(player.getUuid());
        if (sources == null) return;
        sources.remove(source);
        if (sources.isEmpty()) {
            ACTIVE_SOURCES.remove(player.getUuid());
            disableSurvivalFlight(player);
        }
    }

    public static void revokeAll(ServerPlayerEntity player) {
        if (player == null) return;
        if (ACTIVE_SOURCES.remove(player.getUuid()) != null) {
            disableSurvivalFlight(player);
        }
    }

    public static void reconcileOnJoin(ServerPlayerEntity player) {
        if (player == null) return;
        if (!hasAnySource(player.getUuid())) {
            disableSurvivalFlight(player);
        }
    }

    public static boolean hasAnySource(UUID playerId) {
        Set<Source> sources = ACTIVE_SOURCES.get(playerId);
        return sources != null && !sources.isEmpty();
    }

    public static boolean hasSource(UUID playerId, Source source) {
        Set<Source> sources = ACTIVE_SOURCES.get(playerId);
        return sources != null && sources.contains(source);
    }

    public static void clearForGrace(MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            revokeAll(player);
        }
    }

    public static void shutdown(MinecraftServer server) {
        if (server != null) {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                revokeAll(player);
            }
        }
        ACTIVE_SOURCES.clear();
    }

    public static void clearRuntimeState() {
        ACTIVE_SOURCES.clear();
    }

    private static void disableSurvivalFlight(ServerPlayerEntity player) {
        if (player.isCreative() || player.isSpectator()) return;
        if (player.getAbilities().allowFlying || player.getAbilities().flying) {
            player.getAbilities().allowFlying = false;
            player.getAbilities().flying = false;
            player.sendAbilitiesUpdate();
        }
    }
}
