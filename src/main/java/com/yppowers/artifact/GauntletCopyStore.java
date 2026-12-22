package com.yppowers.artifact;

import com.yppowers.core.PowerId;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * World-scoped persistence for Gauntlet of Darkness power-copy rituals.
 * <p>
 * For each bearer it tracks:
 * <ul>
 *   <li>which powers they have earned the right to copy (completed ritual),</li>
 *   <li>their in-progress hunt against each target: which of the four items
 *       they currently hold and whether they have slain that target while
 *       carrying all four.</li>
 * </ul>
 */
public final class GauntletCopyStore extends PersistentState {
    /** Bearer -> set of PowerIds whose copy ritual they have completed. */
    private final Map<UUID, Set<PowerId>> unlocked = new HashMap<>();
    /** Bearer -> target -> hunt progress (found item bitmask + kill flag). */
    private final Map<UUID, Map<UUID, Hunt>> hunts = new HashMap<>();

    private static final Codec<GauntletCopyStore> CODEC = com.mojang.serialization.Codec.PASSTHROUGH.xmap(
            dynamic -> {
                NbtElement el = dynamic.convert(NbtOps.INSTANCE).getValue();
                return fromNbt(el instanceof NbtCompound c ? c : new NbtCompound());
            },
            store -> new com.mojang.serialization.Dynamic<>(NbtOps.INSTANCE, store.toNbt())
    );

    private static final PersistentStateType<GauntletCopyStore> STATE_TYPE = new PersistentStateType<>(
            "yppowers_v2_gauntlet_copy", GauntletCopyStore::new, CODEC, null
    );

    public GauntletCopyStore() {}

    public static GauntletCopyStore get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(STATE_TYPE);
    }

    /** Returns the powers the bearer has unlocked the right to copy. */
    public Set<PowerId> getUnlocked(UUID bearer) {
        if (bearer == null) return EnumSet.noneOf(PowerId.class);
        return unlocked.computeIfAbsent(bearer, ignored -> EnumSet.noneOf(PowerId.class));
    }

    /** Marks a power as copyable by the bearer once its ritual is complete. */
    public void unlock(UUID bearer, PowerId power) {
        if (bearer == null || power == null) return;
        Set<PowerId> set = getUnlocked(bearer);
        if (set.add(power)) markDirty();
    }

    /** Whether the bearer may copy the given power. */
    public boolean isUnlocked(UUID bearer, PowerId power) {
        return bearer != null && power != null
                && getUnlocked(bearer).contains(power);
    }

    public Hunt getHunt(UUID bearer, UUID target) {
        if (bearer == null || target == null) return null;
        return hunts.computeIfAbsent(bearer, ignored -> new HashMap<>())
                .computeIfAbsent(target, ignored -> new Hunt());
    }

    /** Record that the bearer now holds one of the four ritual items for a target. */
    public void markFound(UUID bearer, UUID target, int itemIndex) {
        if (bearer == null || target == null || itemIndex < 0 || itemIndex >= 4) return;
        Hunt hunt = getHunt(bearer, target);
        int next = hunt.found | (1 << itemIndex);
        if (next != hunt.found) {
            hunt.found = next;
            markDirty();
        }
    }

    /** Record that the bearer slew the target while carrying all four items. */
    public void markKilled(UUID bearer, UUID target) {
        if (bearer == null || target == null) return;
        Hunt hunt = getHunt(bearer, target);
        if (!hunt.killed) {
            hunt.killed = true;
            markDirty();
        }
    }

    /** Clear a completed hunt once the power has been copied, so the bearer must re-earn it per target. */
    public void clearHunt(UUID bearer, UUID target) {
        if (bearer == null || target == null) return;
        Map<UUID, Hunt> map = hunts.get(bearer);
        if (map != null && map.remove(target) != null) {
            if (map.isEmpty()) hunts.remove(bearer);
            markDirty();
        }
    }

    /** Current ritual progress against a target: 0..4 items found, killed flag. */
    public static final class Hunt {
        int found;       // bitmask over the 4 recipe items
        boolean killed;  // slain while carrying all four

        int found() { return found; }
        boolean killed() { return killed; }
        int foundCount() {
            int c = 0;
            for (int i = 0; i < 4; i++) if ((found & (1 << i)) != 0) c++;
            return c;
        }
        boolean complete() { return foundCount() >= 4 && killed; }
    }

    // ------------------------------------------------------------------ NBT

    public NbtCompound toNbt() {
        NbtCompound root = new NbtCompound();
        NbtCompound bearers = new NbtCompound();
        for (Map.Entry<UUID, Set<PowerId>> e : unlocked.entrySet()) {
            NbtList list = new NbtList();
            for (PowerId p : e.getValue()) list.add(NbtString.of(p.id()));
            bearers.put(e.getKey().toString(), list);
        }
        root.put("Unlocked", bearers);

        NbtCompound huntsNbt = new NbtCompound();
        for (Map.Entry<UUID, Map<UUID, Hunt>> be : hunts.entrySet()) {
            NbtCompound targets = new NbtCompound();
            for (Map.Entry<UUID, Hunt> te : be.getValue().entrySet()) {
                NbtCompound h = new NbtCompound();
                h.putInt("Found", te.getValue().found);
                h.putBoolean("Killed", te.getValue().killed);
                targets.put(te.getKey().toString(), h);
            }
            if (!targets.isEmpty()) huntsNbt.put(be.getKey().toString(), targets);
        }
        root.put("Hunts", huntsNbt);
        return root;
    }

    @SuppressWarnings("unchecked")
    public static GauntletCopyStore fromNbt(NbtCompound root) {
        GauntletCopyStore store = new GauntletCopyStore();
        NbtCompound bearers = root.getCompoundOrEmpty("Unlocked");
        for (String key : bearers.getKeys()) {
            try {
                UUID uuid = UUID.fromString(key);
                NbtList list = bearers.getListOrEmpty(key);
                Set<PowerId> set = new java.util.HashSet<>();
                for (int i = 0; i < list.size(); i++) {
                    PowerId p = PowerId.fromId(list.getString(i, ""));
                    if (p != null) set.add(p);
                }
                if (!set.isEmpty()) store.unlocked.put(uuid, set);
            } catch (IllegalArgumentException ignored) {}
        }

        NbtCompound huntsNbt = root.getCompoundOrEmpty("Hunts");
        for (String bKey : huntsNbt.getKeys()) {
            try {
                UUID bearer = UUID.fromString(bKey);
                NbtCompound targets = huntsNbt.getCompoundOrEmpty(bKey);
                Map<UUID, Hunt> map = new HashMap<>();
                for (String tKey : targets.getKeys()) {
                    UUID target = UUID.fromString(tKey);
                    NbtCompound h = targets.getCompoundOrEmpty(tKey);
                    Hunt hunt = new Hunt();
                    hunt.found = Math.max(0, Math.min(15, h.getInt("Found", 0)));
                    hunt.killed = h.getBoolean("Killed", false);
                    map.put(target, hunt);
                }
                if (!map.isEmpty()) store.hunts.put(bearer, map);
            } catch (IllegalArgumentException ignored) {}
        }
        return store;
    }
}
