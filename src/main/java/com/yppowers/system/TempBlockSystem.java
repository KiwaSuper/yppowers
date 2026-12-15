package com.yppowers.system;

import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.TallPlantBlock;
import net.minecraft.block.TallSeagrassBlock;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Tracks temporary block overrides (Ice Emperor trails/prisons, Illusionist Spatial Erasure,
 * Teleport Gambit gateways, Spidey Auto-MLG cobwebs) with automatic restoration and shutdown rollback.
 */
public final class TempBlockSystem {
    public record BlockKey(RegistryKey<World> dimension, BlockPos pos) {}

    public static final class Entry {
        public final BlockState originalState;
        public final BlockState expectedTempState;
        public final String tag;
        public int ticksRemaining;
        public final boolean unbreakableByPlayers;
        public final Runnable onRestore;

        Entry(BlockState originalState, BlockState expectedTempState, String tag, int ticksRemaining,
              boolean unbreakableByPlayers, Runnable onRestore) {
            this.originalState = originalState;
            this.expectedTempState = expectedTempState;
            this.tag = tag;
            this.ticksRemaining = ticksRemaining;
            this.unbreakableByPlayers = unbreakableByPlayers;
            this.onRestore = onRestore;
        }
    }

    private static final Map<BlockKey, Entry> TRACKED = new HashMap<>();

    private TempBlockSystem() {}

    /**
     * Replaces a block temporarily and schedules automatic restoration to its prior state.
     * Refuses to overwrite bedrock, end portals/frames, barriers, or block entities.
     */
    public static boolean setTemporary(ServerWorld world, BlockPos pos, BlockState tempState,
                                       int durationTicks, String tag, boolean unbreakableByPlayers, Runnable onRestore) {
        if (world == null || pos == null || tempState == null || durationTicks <= 0) return false;
        BlockPos immutable = pos.toImmutable();
        BlockKey key = new BlockKey(world.getRegistryKey(), immutable);

        Entry existing = TRACKED.get(key);
        if (existing != null) {
            if ("gambit_gateway".equals(existing.tag)) return false;
            if (existing.unbreakableByPlayers && !unbreakableByPlayers) return false;
            // Preserve true original state and chain any existing onRestore callback.
            Runnable chained = existing.onRestore == null ? onRestore
                    : (onRestore == null ? existing.onRestore : () -> { existing.onRestore.run(); onRestore.run(); });
            int mergedTicks = Math.max(existing.ticksRemaining, durationTicks);
            boolean mergedUnbreakable = existing.unbreakableByPlayers || unbreakableByPlayers;
            world.setBlockState(immutable, tempState);
            TRACKED.put(key, new Entry(existing.originalState, tempState, tag, mergedTicks, mergedUnbreakable, chained));
            return true;
        }

        BlockState original = world.getBlockState(immutable);
        if (isProtectedBlock(world, immutable, original)) return false;

        world.setBlockState(immutable, tempState);
        TRACKED.put(key, new Entry(original, tempState, tag, durationTicks, unbreakableByPlayers, onRestore));
        return true;
    }

    public static boolean isProtectedBlock(ServerWorld world, BlockPos pos, BlockState state) {
        if (state.getHardness(world, pos) < 0.0f) return true;
        if (state.hasBlockEntity()) return true;
        if (state.getBlock() instanceof BedBlock || state.getBlock() instanceof DoorBlock
                || state.getBlock() instanceof TallPlantBlock || state.getBlock() instanceof TallSeagrassBlock
                || state.getBlock() instanceof ChestBlock) {
            return true;
        }
        return state.isOf(Blocks.BEDROCK)
                || state.isOf(Blocks.BARRIER)
                || state.isOf(Blocks.END_PORTAL)
                || state.isOf(Blocks.END_PORTAL_FRAME)
                || state.isOf(Blocks.NETHER_PORTAL)
                || state.isOf(Blocks.COMMAND_BLOCK)
                || state.isOf(Blocks.CHAIN_COMMAND_BLOCK)
                || state.isOf(Blocks.REPEATING_COMMAND_BLOCK)
                || state.isOf(Blocks.STRUCTURE_BLOCK);
    }

    public static boolean isTracked(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) return false;
        return TRACKED.containsKey(new BlockKey(world.getRegistryKey(), pos.toImmutable()));
    }

    public static boolean isPlayerBreakBlocked(ServerWorld world, BlockPos pos) {
        Entry e = TRACKED.get(new BlockKey(world.getRegistryKey(), pos.toImmutable()));
        return e != null && e.unbreakableByPlayers;
    }

    public static boolean hasTag(ServerWorld world, BlockPos pos, String tag) {
        Entry e = TRACKED.get(new BlockKey(world.getRegistryKey(), pos.toImmutable()));
        return e != null && tag.equals(e.tag);
    }

    public static void restoreNow(ServerWorld world, BlockPos pos) {
        BlockKey key = new BlockKey(world.getRegistryKey(), pos.toImmutable());
        Entry e = TRACKED.remove(key);
        if (e != null) applyRestore(world, key.pos(), e, true);
    }

    public static void serverTick(MinecraftServer server) {
        if (TRACKED.isEmpty()) return;
        java.util.List<Map.Entry<BlockKey, Entry>> expired = new java.util.ArrayList<>();
        Iterator<Map.Entry<BlockKey, Entry>> it = TRACKED.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockKey, Entry> pair = it.next();
            Entry e = pair.getValue();
            e.ticksRemaining--;
            if (e.ticksRemaining <= 0) {
                expired.add(pair);
                it.remove();
            }
        }
        for (Map.Entry<BlockKey, Entry> pair : expired) {
            ServerWorld world = server.getWorld(pair.getKey().dimension());
            if (world != null) applyRestore(world, pair.getKey().pos(), pair.getValue(), true);
        }
    }

    /** Guaranteed rollback of all temporary blocks before the server saves and exits. */
    public static void restoreAll(MinecraftServer server) {
        restoreAll(server, true);
    }

    public static void restoreAll(MinecraftServer server, boolean runCallbacks) {
        if (TRACKED.isEmpty()) return;
        Map<BlockKey, Entry> snapshot = new HashMap<>(TRACKED);
        TRACKED.clear();
        snapshot.forEach((key, entry) -> {
            ServerWorld world = server.getWorld(key.dimension());
            if (world != null) applyRestore(world, key.pos(), entry, runCallbacks);
        });
    }

    private static void applyRestore(ServerWorld world, BlockPos pos, Entry e, boolean runCallbacks) {
        BlockState current = world.getBlockState(pos);
        // Match by block type so aging blocks (e.g. FROSTED_ICE) still restore cleanly.
        boolean frostedMelted = e.expectedTempState.isOf(Blocks.FROSTED_ICE) && current.isOf(Blocks.WATER);
        if (current.isOf(e.expectedTempState.getBlock()) || current.isAir() || frostedMelted) {
            world.setBlockState(pos, e.originalState);
        }
        if (runCallbacks && e.onRestore != null) {
            try {
                e.onRestore.run();
            } catch (RuntimeException ex) {
                com.yppowers.YPPowersMod.LOGGER.warn("TempBlock restore callback failed at {}: {}", pos, ex.getMessage());
            }
        }
    }

    public static int trackedCount() {
        return TRACKED.size();
    }

    public static void clearForTests() {
        TRACKED.clear();
    }
}
