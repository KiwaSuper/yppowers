package com.yppowers.artifact;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Clean world-scoped persistence for World Artifacts (Grimoire of Light & Gauntlet of Darkness).
 */
public final class ArtifactStore extends PersistentState {
    public int grimoireGeneration = 0;
    public boolean grimoireActive = false;
    public long grimoireNextSpawnTick = -1L;
    public BlockPos grimoireLastPos = null;

    public int gauntletGeneration = 0;
    public boolean gauntletActive = false;
    public long gauntletNextSpawnTick = -1L;
    public BlockPos gauntletLastPos = null;

    private final Set<UUID> grimoireSkillsetEnabled = new HashSet<>();

    private static final Codec<ArtifactStore> CODEC = Codec.PASSTHROUGH.xmap(
            dynamic -> {
                NbtElement el = dynamic.convert(NbtOps.INSTANCE).getValue();
                return fromNbt(el instanceof NbtCompound c ? c : new NbtCompound());
            },
            store -> new Dynamic<>(NbtOps.INSTANCE, store.toNbt())
    );

    private static final PersistentStateType<ArtifactStore> STATE_TYPE = new PersistentStateType<>(
            "yppowers_v2_artifacts", ArtifactStore::new, CODEC, null
    );

    public ArtifactStore() {}

    public static ArtifactStore get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(STATE_TYPE);
    }

    public boolean isGrimoireSkillsetEnabled(UUID playerId) {
        return playerId != null && grimoireSkillsetEnabled.contains(playerId);
    }

    public boolean setGrimoireSkillsetEnabled(UUID playerId, boolean enabled) {
        if (playerId == null) return false;
        boolean changed = enabled ? grimoireSkillsetEnabled.add(playerId) : grimoireSkillsetEnabled.remove(playerId);
        if (changed) markDirty();
        return changed;
    }

    public NbtCompound toNbt() {
        NbtCompound root = new NbtCompound();
        root.putInt("GrimoireGen", grimoireGeneration);
        root.putBoolean("GrimoireActive", grimoireActive);
        root.putLong("GrimoireNextSpawn", grimoireNextSpawnTick);
        if (grimoireLastPos != null) root.putLong("GrimoirePos", grimoireLastPos.asLong());

        root.putInt("GauntletGen", gauntletGeneration);
        root.putBoolean("GauntletActive", gauntletActive);
        root.putLong("GauntletNextSpawn", gauntletNextSpawnTick);
        if (gauntletLastPos != null) root.putLong("GauntletPos", gauntletLastPos.asLong());

        NbtList list = new NbtList();
        for (UUID id : grimoireSkillsetEnabled) list.add(NbtString.of(id.toString()));
        root.put("GrimoireSkillset", list);
        return root;
    }

    public static ArtifactStore fromNbt(NbtCompound root) {
        ArtifactStore store = new ArtifactStore();
        store.grimoireGeneration = Math.max(0, root.getInt("GrimoireGen", 0));
        store.grimoireActive = root.getBoolean("GrimoireActive", false);
        store.grimoireNextSpawnTick = root.getLong("GrimoireNextSpawn", -1L);
        if (root.contains("GrimoirePos")) store.grimoireLastPos = BlockPos.fromLong(root.getLong("GrimoirePos", 0L));

        store.gauntletGeneration = Math.max(0, root.getInt("GauntletGen", 0));
        store.gauntletActive = root.getBoolean("GauntletActive", false);
        store.gauntletNextSpawnTick = root.getLong("GauntletNextSpawn", -1L);
        if (root.contains("GauntletPos")) store.gauntletLastPos = BlockPos.fromLong(root.getLong("GauntletPos", 0L));

        NbtList list = root.getListOrEmpty("GrimoireSkillset");
        for (int i = 0; i < list.size(); i++) {
            try {
                store.grimoireSkillsetEnabled.add(UUID.fromString(list.getString(i, "")));
            } catch (IllegalArgumentException ignored) {}
        }
        return store;
    }
}
