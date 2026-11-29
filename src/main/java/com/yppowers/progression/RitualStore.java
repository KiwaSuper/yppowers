package com.yppowers.progression;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.yppowers.core.PowerId;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Clean world-scoped persistent storage for player Ritual progress and Awakening unlocks.
 */
public final class RitualStore extends PersistentState {
    private final Map<UUID, Set<PowerId>> completedRituals = new HashMap<>();
    private final Map<UUID, Set<PowerId>> unlockedAwakenings = new HashMap<>();
    private final Map<UUID, Map<String, Integer>> intCounters = new HashMap<>();

    private static final Codec<RitualStore> CODEC = Codec.PASSTHROUGH.xmap(
            dynamic -> {
                NbtElement el = dynamic.convert(NbtOps.INSTANCE).getValue();
                return fromNbt(el instanceof NbtCompound c ? c : new NbtCompound());
            },
            store -> new Dynamic<>(NbtOps.INSTANCE, store.toNbt())
    );

    private static final PersistentStateType<RitualStore> STATE_TYPE = new PersistentStateType<>(
            "yppowers_v2_rituals", RitualStore::new, CODEC, null
    );

    public RitualStore() {}

    public static RitualStore get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(STATE_TYPE);
    }

    public boolean isRitualComplete(UUID playerId, PowerId powerId) {
        if (playerId == null || powerId == null) return false;
        Set<PowerId> set = completedRituals.get(playerId);
        return set != null && set.contains(powerId);
    }

    public boolean markRitualComplete(UUID playerId, PowerId powerId) {
        if (playerId == null || powerId == null) return false;
        boolean added = completedRituals.computeIfAbsent(playerId, ignored -> EnumSet.noneOf(PowerId.class)).add(powerId);
        boolean unlocked = unlockedAwakenings.computeIfAbsent(playerId, ignored -> EnumSet.noneOf(PowerId.class)).add(powerId);
        if (added || unlocked) markDirty();
        return added;
    }

    public boolean isAwakeningUnlocked(UUID playerId, PowerId powerId) {
        if (playerId == null || powerId == null) return false;
        Set<PowerId> set = unlockedAwakenings.get(playerId);
        return set != null && set.contains(powerId);
    }

    public boolean unlockAwakening(UUID playerId, PowerId powerId) {
        if (playerId == null || powerId == null) return false;
        boolean added = unlockedAwakenings.computeIfAbsent(playerId, ignored -> EnumSet.noneOf(PowerId.class)).add(powerId);
        if (added) markDirty();
        return added;
    }

    public int getCounter(UUID playerId, String key) {
        if (playerId == null || key == null || key.isEmpty()) return 0;
        Map<String, Integer> map = intCounters.get(playerId);
        return map == null ? 0 : map.getOrDefault(key, 0);
    }

    public void setCounter(UUID playerId, String key, int value) {
        if (playerId == null || key == null || key.isEmpty()) return;
        intCounters.computeIfAbsent(playerId, ignored -> new HashMap<>()).put(key, Math.max(0, value));
        markDirty();
    }

    public int addCounter(UUID playerId, String key, int delta) {
        int next = Math.max(0, getCounter(playerId, key) + delta);
        setCounter(playerId, key, next);
        return next;
    }

    public void resetPlayer(UUID playerId) {
        if (playerId == null) return;
        boolean changed = completedRituals.remove(playerId) != null;
        changed |= unlockedAwakenings.remove(playerId) != null;
        changed |= intCounters.remove(playerId) != null;
        if (changed) markDirty();
    }

    public NbtCompound toNbt() {
        NbtCompound root = new NbtCompound();

        NbtCompound compNbt = new NbtCompound();
        completedRituals.forEach((uuid, set) -> {
            if (set.isEmpty()) return;
            NbtList list = new NbtList();
            for (PowerId id : set) list.add(NbtString.of(id.id()));
            compNbt.put(uuid.toString(), list);
        });
        root.put("Completed", compNbt);

        NbtCompound awakeNbt = new NbtCompound();
        unlockedAwakenings.forEach((uuid, set) -> {
            if (set.isEmpty()) return;
            NbtList list = new NbtList();
            for (PowerId id : set) list.add(NbtString.of(id.id()));
            awakeNbt.put(uuid.toString(), list);
        });
        root.put("Awakenings", awakeNbt);

        NbtCompound counterNbt = new NbtCompound();
        intCounters.forEach((uuid, map) -> {
            if (map.isEmpty()) return;
            NbtCompound p = new NbtCompound();
            map.forEach(p::putInt);
            counterNbt.put(uuid.toString(), p);
        });
        root.put("Counters", counterNbt);

        return root;
    }

    public static RitualStore fromNbt(NbtCompound root) {
        RitualStore store = new RitualStore();

        NbtCompound compNbt = root.getCompoundOrEmpty("Completed");
        for (String key : compNbt.getKeys()) {
            try {
                UUID uuid = UUID.fromString(key);
                NbtList list = compNbt.getListOrEmpty(key);
                Set<PowerId> set = EnumSet.noneOf(PowerId.class);
                for (int i = 0; i < list.size(); i++) {
                    PowerId id = PowerId.fromId(list.getString(i, ""));
                    if (id != null) set.add(id);
                }
                if (!set.isEmpty()) store.completedRituals.put(uuid, set);
            } catch (IllegalArgumentException ignored) {}
        }

        NbtCompound awakeNbt = root.getCompoundOrEmpty("Awakenings");
        for (String key : awakeNbt.getKeys()) {
            try {
                UUID uuid = UUID.fromString(key);
                NbtList list = awakeNbt.getListOrEmpty(key);
                Set<PowerId> set = EnumSet.noneOf(PowerId.class);
                for (int i = 0; i < list.size(); i++) {
                    PowerId id = PowerId.fromId(list.getString(i, ""));
                    if (id != null) set.add(id);
                }
                if (!set.isEmpty()) store.unlockedAwakenings.put(uuid, set);
            } catch (IllegalArgumentException ignored) {}
        }

        NbtCompound counterNbt = root.getCompoundOrEmpty("Counters");
        for (String key : counterNbt.getKeys()) {
            try {
                UUID uuid = UUID.fromString(key);
                NbtCompound p = counterNbt.getCompoundOrEmpty(key);
                Map<String, Integer> map = new HashMap<>();
                for (String ck : p.getKeys()) {
                    map.put(ck, Math.max(0, p.getInt(ck, 0)));
                }
                if (!map.isEmpty()) store.intCounters.put(uuid, map);
            } catch (IllegalArgumentException ignored) {}
        }

        return store;
    }
}
