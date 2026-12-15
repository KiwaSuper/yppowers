package com.yppowers.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.yppowers.network.YPNetworking;
import com.yppowers.system.SoulboundItemSystem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Set;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Clean world-scoped persistent store for power assignments and per-power NBT state bags.
 * Each power reads/writes its own scoped {@link NbtCompound} rather than adding ad-hoc fields here.
 */
public final class PlayerDataStore extends PersistentState {
    private final Map<UUID, PowerId> assignments = new HashMap<>();
    private final Map<UUID, Map<PowerId, NbtCompound>> powerData = new HashMap<>();
    private boolean selfHelpEnabled = false;
    private final Set<UUID> selfHelpUsed = new HashSet<>();
    private final Map<UUID, NbtCompound> soulboundRecovery = new HashMap<>();

    private static final Codec<PlayerDataStore> CODEC = Codec.PASSTHROUGH.xmap(
            dynamic -> {
                NbtElement element = dynamic.convert(NbtOps.INSTANCE).getValue();
                return fromNbt(element instanceof NbtCompound compound ? compound : new NbtCompound());
            },
            store -> new Dynamic<>(NbtOps.INSTANCE, store.toNbt())
    );

    private static final PersistentStateType<PlayerDataStore> STATE_TYPE = new PersistentStateType<>(
            "yppowers_v2_players", PlayerDataStore::new, CODEC, null
    );

    public PlayerDataStore() {}

    public static PlayerDataStore get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(STATE_TYPE);
    }

    public PowerId getPowerId(UUID playerId) {
        return assignments.get(playerId);
    }

    public Power getPower(UUID playerId) {
        return PowerRegistry.get(assignments.get(playerId));
    }

    public Power getPower(ServerPlayerEntity player) {
        return player == null ? null : getPower(player.getUuid());
    }

    public boolean hasPower(UUID playerId, PowerId id) {
        return id != null && assignments.get(playerId) == id;
    }

    public boolean hasPower(ServerPlayerEntity player, PowerId id) {
        return player != null && hasPower(player.getUuid(), id);
    }

    public void assignPower(ServerPlayerEntity player, PowerId newId) {
        UUID uuid = player.getUuid();
        com.yppowers.progression.AwakeningSystem.clearPendingConfirmation(uuid);
        PowerId oldId = assignments.get(uuid);
        if (oldId != null) {
            Power oldPower = PowerRegistry.get(oldId);
            if (oldPower != null) oldPower.onRemove(player);
            SoulboundItemSystem.stripAllForPower(player, oldId);
        }

        if (newId == null) {
            assignments.remove(uuid);
        } else {
            assignments.put(uuid, newId);
            Power newPower = PowerRegistry.get(newId);
            if (newPower != null) {
                newPower.onAssign(player);
                if (com.yppowers.artifact.GrimoireSystem.isSkillsetActive(player)) {
                    newPower.onGrimoireSuspend(player);
                    com.yppowers.system.FlightSystem.revokeAll(player);
                }
            }
        }

        markDirty();
        YPNetworking.syncPlayerFull(player);
    }

    public void clearPower(ServerPlayerEntity player) {
        assignPower(player, null);
    }

    public boolean isSelfHelpEnabled() {
        return selfHelpEnabled;
    }

    public void setSelfHelpEnabled(boolean enabled) {
        this.selfHelpEnabled = enabled;
        markDirty();
    }

    public boolean hasUsedSelfHelp(UUID playerId) {
        return playerId != null && selfHelpUsed.contains(playerId);
    }

    public void markSelfHelpUsed(UUID playerId) {
        if (playerId != null && selfHelpUsed.add(playerId)) {
            markDirty();
        }
    }

    public boolean resetSelfHelpUsed(UUID playerId) {
        if (playerId != null && selfHelpUsed.remove(playerId)) {
            markDirty();
            return true;
        }
        return false;
    }

    /**
     * Returns the mutable persistent NBT bag scoped to {@code (playerId, powerId)}.
     * Call {@link #markDirty()} after mutating it.
     */
    public NbtCompound getPowerNbt(UUID playerId, PowerId powerId) {
        return powerData
                .computeIfAbsent(playerId, ignored -> new EnumMap<>(PowerId.class))
                .computeIfAbsent(powerId, ignored -> new NbtCompound());
    }

    public void clearPowerNbt(UUID playerId, PowerId powerId) {
        Map<PowerId, NbtCompound> map = powerData.get(playerId);
        if (map != null && map.remove(powerId) != null) {
            if (map.isEmpty()) powerData.remove(playerId);
            markDirty();
        }
    }

    public NbtCompound getSoulboundRecovery(UUID playerId) {
        if (playerId == null) return new NbtCompound();
        NbtCompound saved = soulboundRecovery.get(playerId);
        return saved == null ? new NbtCompound() : saved.copy();
    }

    public void setSoulboundRecovery(UUID playerId, NbtCompound data) {
        if (playerId == null) return;
        if (data == null || data.isEmpty()) {
            if (soulboundRecovery.remove(playerId) != null) markDirty();
        } else {
            soulboundRecovery.put(playerId, data.copy());
            markDirty();
        }
    }

    public NbtCompound toNbt() {
        NbtCompound root = new NbtCompound();

        NbtCompound assignedNbt = new NbtCompound();
        assignments.forEach((uuid, powerId) -> assignedNbt.putString(uuid.toString(), powerId.id()));
        root.put("Assignments", assignedNbt);

        NbtCompound dataNbt = new NbtCompound();
        powerData.forEach((uuid, perPower) -> {
            NbtCompound playerBag = new NbtCompound();
            perPower.forEach((powerId, compound) -> {
                if (!compound.isEmpty()) {
                    playerBag.put(powerId.id(), compound.copy());
                }
            });
            if (!playerBag.isEmpty()) {
                dataNbt.put(uuid.toString(), playerBag);
            }
        });
        root.put("PowerData", dataNbt);
        root.putBoolean("SelfHelpEnabled", selfHelpEnabled);
        NbtCompound usedNbt = new NbtCompound();
        for (UUID u : selfHelpUsed) usedNbt.putBoolean(u.toString(), true);
        root.put("SelfHelpUsed", usedNbt);
        NbtCompound recoveryNbt = new NbtCompound();
        soulboundRecovery.forEach((uuid, data) -> {
            if (!data.isEmpty()) recoveryNbt.put(uuid.toString(), data.copy());
        });
        root.put("SoulboundRecovery", recoveryNbt);
        return root;
    }

    public static PlayerDataStore fromNbt(NbtCompound root) {
        PlayerDataStore store = new PlayerDataStore();
        store.selfHelpEnabled = root.getBoolean("SelfHelpEnabled", false);

        NbtCompound assignedNbt = root.getCompoundOrEmpty("Assignments");
        for (String key : assignedNbt.getKeys()) {
            try {
                UUID uuid = UUID.fromString(key);
                PowerId powerId = PowerId.fromId(assignedNbt.getString(key, ""));
                if (powerId != null) store.assignments.put(uuid, powerId);
            } catch (IllegalArgumentException ignored) {
                // Skip malformed UUIDs
            }
        }

        NbtCompound dataNbt = root.getCompoundOrEmpty("PowerData");
        for (String key : dataNbt.getKeys()) {
            try {
                UUID uuid = UUID.fromString(key);
                NbtCompound playerBag = dataNbt.getCompoundOrEmpty(key);
                Map<PowerId, NbtCompound> map = new EnumMap<>(PowerId.class);
                for (String powerKey : playerBag.getKeys()) {
                    PowerId powerId = PowerId.fromId(powerKey);
                    if (powerId != null) {
                        map.put(powerId, playerBag.getCompoundOrEmpty(powerKey).copy());
                    }
                }
                if (!map.isEmpty()) store.powerData.put(uuid, map);
            } catch (IllegalArgumentException ignored) {
                // Skip malformed UUIDs
            }
        }
        NbtCompound usedNbt = root.getCompoundOrEmpty("SelfHelpUsed");
        for (String key : usedNbt.getKeys()) {
            if (usedNbt.getBoolean(key, false)) {
                try { store.selfHelpUsed.add(UUID.fromString(key)); } catch (IllegalArgumentException ignored) {}
            }
        }
        NbtCompound recoveryNbt = root.getCompoundOrEmpty("SoulboundRecovery");
        for (String key : recoveryNbt.getKeys()) {
            try {
                UUID uuid = UUID.fromString(key);
                NbtCompound data = recoveryNbt.getCompoundOrEmpty(key);
                if (!data.isEmpty()) store.soulboundRecovery.put(uuid, data.copy());
            } catch (IllegalArgumentException ignored) {}
        }
        return store;
    }
}
