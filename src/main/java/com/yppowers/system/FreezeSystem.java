package com.yppowers.system;

import com.yppowers.access.FreezeNetworkAccess;
import com.yppowers.network.YPNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Single source of truth for entity freeze/stun states across all powers
 * (Time Stop, Serious Punch stun, Ice Emperor Absolute Zero / Ice Meteor, Poseidon Tsunami stun).
 */
public final class FreezeSystem {
    public record FrozenAnchor(RegistryKey<World> worldKey, double x, double y, double z, float yaw, float pitch) {}

    public enum Source {
        TIME_STOP(true, true),
        SERIOUS_PUNCH(false, false),
        ICE_EMPEROR(false, false),
        POSEIDON_TSUNAMI(false, false);

        public final boolean resetHurtInvuln;
        public final boolean applyFrozenVisualTint;

        Source(boolean resetHurtInvuln, boolean applyFrozenVisualTint) {
            this.resetHurtInvuln = resetHurtInvuln;
            this.applyFrozenVisualTint = applyFrozenVisualTint;
        }
    }

    private static final int KNOCKBACK_GRACE_TICKS = 6;

    private static final Map<UUID, EnumMap<Source, Integer>> FROZEN = new HashMap<>();
    private static final Map<UUID, Integer> SYNCED_PLAYER_ENTITY_IDS = new HashMap<>();
    private static final Map<UUID, FrozenAnchor> FROZEN_ANCHORS = new HashMap<>();
    private static final Map<UUID, Integer> KNOCKBACK_GRACE = new HashMap<>();

    private FreezeSystem() {}

    public static void freeze(Entity entity, Source source, int ticks) {
        if (entity == null || source == null || ticks <= 0) return;
        boolean wasFrozen = isFrozen(entity.getUuid());
        boolean hadVisual = hasVisualFreeze(entity.getUuid());
        EnumMap<Source, Integer> map = FROZEN.computeIfAbsent(entity.getUuid(), ignored -> new EnumMap<>(Source.class));
        map.merge(source, ticks, Math::max);

        boolean allowKnockbackGrace = source == Source.POSEIDON_TSUNAMI || source == Source.SERIOUS_PUNCH;
        if (!wasFrozen) {
            if (allowKnockbackGrace) {
                KNOCKBACK_GRACE.put(entity.getUuid(), Math.min(KNOCKBACK_GRACE_TICKS, Math.max(1, ticks - 1)));
            } else if (entity instanceof ServerPlayerEntity player) {
                captureAnchor(player);
            }
        } else if (!allowKnockbackGrace) {
            KNOCKBACK_GRACE.remove(entity.getUuid());
            if (entity instanceof ServerPlayerEntity player && !FROZEN_ANCHORS.containsKey(player.getUuid())) {
                captureAnchor(player);
            }
        }

        if (entity instanceof ServerPlayerEntity player) {
            if (!hadVisual && source.applyFrozenVisualTint) {
                SYNCED_PLAYER_ENTITY_IDS.put(player.getUuid(), player.getId());
                if (player.getEntityWorld().getServer() != null) {
                    YPNetworking.broadcastTimeStopVisual(player.getEntityWorld().getServer(), player.getId(), true);
                }
            }
        }
    }

    private static void captureAnchor(ServerPlayerEntity player) {
        boolean mounted = player.hasVehicle() && player.getRootVehicle() != null && player.getRootVehicle() != player;
        Entity anchorEntity = mounted ? player.getRootVehicle() : player;
        FROZEN_ANCHORS.put(player.getUuid(), new FrozenAnchor(
                player.getEntityWorld().getRegistryKey(),
                anchorEntity.getX(), anchorEntity.getY(), anchorEntity.getZ(),
                mounted ? anchorEntity.getYaw() : player.getYaw(),
                mounted ? anchorEntity.getPitch() : player.getPitch()));
    }

    public static void updateAnchor(ServerPlayerEntity player) {
        if (player == null || !isFrozen(player.getUuid())) return;
        KNOCKBACK_GRACE.remove(player.getUuid());
        captureAnchor(player);
    }

    public static FrozenAnchor getAnchor(UUID uuid) {
        return uuid == null ? null : FROZEN_ANCHORS.get(uuid);
    }

    public static boolean isMovementLocked(Entity entity) {
        return entity != null && isFrozen(entity.getUuid()) && !KNOCKBACK_GRACE.containsKey(entity.getUuid());
    }

    public static void unfreeze(Entity entity, Source source) {
        if (entity == null || source == null) return;
        unfreezeByUuid(entity.getUuid(), source, entity.getEntityWorld().getServer());
    }

    public static void unfreezeByUuid(UUID uuid, Source source, MinecraftServer server) {
        EnumMap<Source, Integer> map = FROZEN.get(uuid);
        if (map == null) return;
        boolean hadVisual = hasVisualFreeze(uuid);
        map.remove(source);
        if (map.isEmpty()) {
            FROZEN.remove(uuid);
            FROZEN_ANCHORS.remove(uuid);
            KNOCKBACK_GRACE.remove(uuid);
        }
        if (hadVisual && !hasVisualFreeze(uuid)) {
            Integer entityId = SYNCED_PLAYER_ENTITY_IDS.remove(uuid);
            if (entityId != null && server != null) {
                YPNetworking.broadcastTimeStopVisual(server, entityId, false);
            }
        }
    }

    public static void clearSource(Source source, MinecraftServer server) {
        Iterator<Map.Entry<UUID, EnumMap<Source, Integer>>> it = FROZEN.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, EnumMap<Source, Integer>> entry = it.next();
            UUID uuid = entry.getKey();
            boolean hadVisual = hasVisualFreeze(uuid);
            entry.getValue().remove(source);
            if (entry.getValue().isEmpty()) {
                it.remove();
                FROZEN_ANCHORS.remove(uuid);
                KNOCKBACK_GRACE.remove(uuid);
            }
            if (hadVisual && !hasVisualFreeze(uuid)) {
                Integer entityId = SYNCED_PLAYER_ENTITY_IDS.remove(uuid);
                if (entityId != null && server != null) {
                    YPNetworking.broadcastTimeStopVisual(server, entityId, false);
                }
            }
        }
    }

    public static boolean isFrozen(Entity entity) {
        return entity != null && isFrozen(entity.getUuid());
    }

    public static boolean isFrozen(UUID uuid) {
        EnumMap<Source, Integer> map = FROZEN.get(uuid);
        return map != null && !map.isEmpty();
    }

    public static boolean isFrozenBy(Entity entity, Source source) {
        if (entity == null || source == null) return false;
        EnumMap<Source, Integer> map = FROZEN.get(entity.getUuid());
        return map != null && map.getOrDefault(source, 0) > 0;
    }

    public static boolean shouldResetHurtInvulnerability(LivingEntity entity) {
        if (entity == null) return false;
        EnumMap<Source, Integer> map = FROZEN.get(entity.getUuid());
        if (map == null) return false;
        for (Source src : map.keySet()) {
            if (src.resetHurtInvuln) return true;
        }
        return false;
    }

    private static boolean hasVisualFreeze(UUID uuid) {
        EnumMap<Source, Integer> map = FROZEN.get(uuid);
        if (map == null) return false;
        for (Source src : map.keySet()) {
            if (src.applyFrozenVisualTint) return true;
        }
        return false;
    }

    public static void serverTick(MinecraftServer server) {
        if (!KNOCKBACK_GRACE.isEmpty()) {
            Iterator<Map.Entry<UUID, Integer>> gIt = KNOCKBACK_GRACE.entrySet().iterator();
            while (gIt.hasNext()) {
                Map.Entry<UUID, Integer> gEntry = gIt.next();
                int next = gEntry.getValue() - 1;
                if (next <= 0) {
                    UUID uuid = gEntry.getKey();
                    gIt.remove();
                    if (server != null && isFrozen(uuid)) {
                        ServerPlayerEntity p = server.getPlayerManager().getPlayer(uuid);
                        if (p != null && p.isAlive()) {
                            captureAnchor(p);
                        }
                    }
                } else {
                    gEntry.setValue(next);
                }
            }
        }

        Iterator<Map.Entry<UUID, EnumMap<Source, Integer>>> it = FROZEN.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, EnumMap<Source, Integer>> entry = it.next();
            UUID uuid = entry.getKey();
            EnumMap<Source, Integer> map = entry.getValue();
            boolean hadVisual = hasVisualFreeze(uuid);

            Iterator<Map.Entry<Source, Integer>> srcIt = map.entrySet().iterator();
            while (srcIt.hasNext()) {
                Map.Entry<Source, Integer> srcEntry = srcIt.next();
                int next = srcEntry.getValue() - 1;
                if (next <= 0) srcIt.remove();
                else srcEntry.setValue(next);
            }

            if (map.isEmpty()) {
                it.remove();
                FROZEN_ANCHORS.remove(uuid);
                KNOCKBACK_GRACE.remove(uuid);
            }
            if (hadVisual && !hasVisualFreeze(uuid)) {
                Integer entityId = SYNCED_PLAYER_ENTITY_IDS.remove(uuid);
                if (entityId != null && server != null) {
                    YPNetworking.broadcastTimeStopVisual(server, entityId, false);
                }
            }
        }

        if (server != null && !FROZEN.isEmpty()) {
            for (UUID uuid : FROZEN.keySet()) {
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(uuid);
                if (player == null || !player.isAlive()) continue;
                FreezeNetworkAccess netAccess =
                        (FreezeNetworkAccess) player.networkHandler;
                netAccess.yppowers$clearFloatingTicks();
                if (KNOCKBACK_GRACE.containsKey(uuid)) continue;

                FrozenAnchor anchor = FROZEN_ANCHORS.get(uuid);
                if (anchor == null || !player.getEntityWorld().getRegistryKey().equals(anchor.worldKey())) {
                    captureAnchor(player);
                    anchor = FROZEN_ANCHORS.get(uuid);
                }
                if (anchor == null) continue;

                if (player.hasVehicle() && player.getRootVehicle() != null && player.getRootVehicle() != player) {
                    Entity root = player.getRootVehicle();
                    if (root.getControllingPassenger() == player) {
                        root.setVelocity(Vec3d.ZERO);
                        if (player.getEntityWorld().getRegistryKey().equals(anchor.worldKey())) {
                            double dx = root.getX() - anchor.x();
                            double dy = root.getY() - anchor.y();
                            double dz = root.getZ() - anchor.z();
                            if (dx * dx + dy * dy + dz * dz > 0.0025) {
                                root.refreshPositionAndAngles(anchor.x(), anchor.y(), anchor.z(), anchor.yaw(), anchor.pitch());
                                player.networkHandler.sendPacket(
                                        net.minecraft.network.packet.s2c.play.VehicleMoveS2CPacket.fromVehicle(root));
                            }
                        }
                    }
                    continue;
                }

                player.setVelocity(Vec3d.ZERO);
                ((com.yppowers.mixin.EntityVelocityAccessor) player).invokeYppowersScheduleVelocityUpdate();
                if (player.getEntityWorld().getRegistryKey().equals(anchor.worldKey())
                        && !netAccess.yppowers$hasPendingTeleport()) {
                    double dx = player.getX() - anchor.x();
                    double dy = player.getY() - anchor.y();
                    double dz = player.getZ() - anchor.z();
                    if (dx * dx + dy * dy + dz * dz > 0.0025) {
                        player.networkHandler.requestTeleport(anchor.x(), anchor.y(), anchor.z(), anchor.yaw(), anchor.pitch());
                    }
                }
            }
        }
    }

    public static void syncVisualsTo(ServerPlayerEntity target) {
        for (int entityId : SYNCED_PLAYER_ENTITY_IDS.values()) {
            YPNetworking.sendTimeStopVisual(target, entityId, true);
        }
    }

    public static void clearEntity(UUID uuid, MinecraftServer server) {
        if (uuid == null) return;
        boolean hadVisual = hasVisualFreeze(uuid);
        FROZEN.remove(uuid);
        FROZEN_ANCHORS.remove(uuid);
        KNOCKBACK_GRACE.remove(uuid);
        Integer entityId = SYNCED_PLAYER_ENTITY_IDS.remove(uuid);
        if (hadVisual && entityId != null && server != null) {
            YPNetworking.broadcastTimeStopVisual(server, entityId, false);
        }
    }

    public static void clearAllWithSync(MinecraftServer server) {
        if (server != null) {
            for (int entityId : SYNCED_PLAYER_ENTITY_IDS.values()) {
                YPNetworking.broadcastTimeStopVisual(server, entityId, false);
            }
        }
        FROZEN.clear();
        SYNCED_PLAYER_ENTITY_IDS.clear();
        FROZEN_ANCHORS.clear();
        KNOCKBACK_GRACE.clear();
    }

    public static void clearAll() {
        FROZEN.clear();
        SYNCED_PLAYER_ENTITY_IDS.clear();
        FROZEN_ANCHORS.clear();
        KNOCKBACK_GRACE.clear();
    }
}
