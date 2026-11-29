package com.yppowers.system;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Session-scoped testing mode (/yp test on|off|status).
 * When active for a player, bypasses Ritual unlock requirements, Awakening cooldowns, and Energy limits.
 */
public final class TestModeSystem {
    private static final Set<UUID> ENABLED_PLAYERS = ConcurrentHashMap.newKeySet();

    private TestModeSystem() {}

    public static boolean isEnabled(UUID playerId) {
        return playerId != null && ENABLED_PLAYERS.contains(playerId);
    }

    public static void setEnabled(UUID playerId, boolean enabled) {
        if (playerId == null) return;
        if (enabled) {
            ENABLED_PLAYERS.add(playerId);
        } else {
            ENABLED_PLAYERS.remove(playerId);
        }
    }

    public static void onDisconnect(UUID playerId) {
        if (playerId != null) ENABLED_PLAYERS.remove(playerId);
    }

    public static void clearRuntimeState() {
        ENABLED_PLAYERS.clear();
    }
}
