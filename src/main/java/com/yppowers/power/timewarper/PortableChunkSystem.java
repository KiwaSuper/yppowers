package com.yppowers.power.timewarper;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.yppowers.config.YPConfig;
import com.yppowers.system.CooldownSystem;
import com.yppowers.system.TempBlockSystem;
import com.yppowers.system.TestModeSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Clean, dupe-proof Portable Chunk Storage for Time Warper's Chunk Duping Domain (M) & Portable Chunk Swap (Z).
 * - Filters out indestructible, portal, command, spawner, vault, and heavy-core blocks.
 * - Captures pure {@link BlockState} blueprints only (strips container BlockEntities) to eliminate item duplication.
 * - Enforces world border, build limits, and {@link TimeDomainManager#mayModifyBlock}.
 */
public final class PortableChunkSystem extends PersistentState {
    public static final String CD_CHUNK_CAPTURE = "time_warper_chunk_capture";
    public static final String CD_CHUNK_SWAP = "time_warper_chunk_swap";

    public record StoredBlock(int dx, int dy, int dz, String blockId) {}

    public record Replica(int width, int height, List<StoredBlock> blocks) {}

    private final Map<UUID, Replica> replicas = new HashMap<>();

    private static final Codec<PortableChunkSystem> CODEC = Codec.PASSTHROUGH.xmap(
            dynamic -> {
                NbtElement el = dynamic.convert(NbtOps.INSTANCE).getValue();
                return fromNbt(el instanceof NbtCompound c ? c : new NbtCompound());
            },
            sys -> new Dynamic<>(NbtOps.INSTANCE, sys.toNbt())
    );

    private static final PersistentStateType<PortableChunkSystem> STATE_TYPE = new PersistentStateType<>(
            "yppowers_v2_portable_chunks", PortableChunkSystem::new, CODEC, null
    );

    public PortableChunkSystem() {}

    public static PortableChunkSystem get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(STATE_TYPE);
    }

    public boolean hasReplica(UUID playerId) {
        Replica r = replicas.get(playerId);
        return r != null && !r.blocks().isEmpty();
    }

    public Replica getReplica(UUID playerId) {
        return replicas.get(playerId);
    }

    public void setReplicaForTests(UUID playerId, Replica replica) {
        replicas.put(playerId, replica);
    }

    /** Pure registry-ID blacklist shared between runtime capture/swap and headless JUnit tests. */
    public static final Set<String> FORBIDDEN_BLOCK_IDS = Set.of(
            "minecraft:bedrock",
            "minecraft:barrier",
            "minecraft:end_portal",
            "minecraft:end_portal_frame",
            "minecraft:end_gateway",
            "minecraft:nether_portal",
            "minecraft:command_block",
            "minecraft:chain_command_block",
            "minecraft:repeating_command_block",
            "minecraft:structure_block",
            "minecraft:structure_void",
            "minecraft:jigsaw",
            "minecraft:light",
            "minecraft:spawner",
            "minecraft:trial_spawner",
            "minecraft:vault",
            "minecraft:heavy_core",
            "minecraft:reinforced_deepslate",
            "minecraft:dragon_egg",
            "minecraft:beacon",
            "minecraft:respawn_anchor",
            "minecraft:budding_amethyst",
            "minecraft:water",
            "minecraft:lava"
    );

    public static boolean isForbiddenBlockId(String blockId) {
        if (blockId == null || blockId.isBlank()) return true;
        if (FORBIDDEN_BLOCK_IDS.contains(blockId)) return true;
        if (blockId.endsWith("_slab") || blockId.endsWith("_candle") || blockId.endsWith("_candle_cake")) {
            return true;
        }
        return switch (blockId) {
            case "minecraft:candle", "minecraft:candle_cake", "minecraft:cake",
                 "minecraft:sea_pickle", "minecraft:turtle_egg", "minecraft:snow" -> true;
            default -> false;
        };
    }

    /** Pure block filter shared between capture and swap. */
    public static boolean isForbiddenBlock(Block block) {
        return block == Blocks.BEDROCK
                || block == Blocks.BARRIER
                || block == Blocks.END_PORTAL
                || block == Blocks.END_PORTAL_FRAME
                || block == Blocks.END_GATEWAY
                || block == Blocks.NETHER_PORTAL
                || block == Blocks.COMMAND_BLOCK
                || block == Blocks.CHAIN_COMMAND_BLOCK
                || block == Blocks.REPEATING_COMMAND_BLOCK
                || block == Blocks.STRUCTURE_BLOCK
                || block == Blocks.STRUCTURE_VOID
                || block == Blocks.JIGSAW
                || block == Blocks.LIGHT
                || block == Blocks.SPAWNER
                || block == Blocks.TRIAL_SPAWNER
                || block == Blocks.VAULT
                || block == Blocks.HEAVY_CORE
                || block == Blocks.REINFORCED_DEEPSLATE
                || block == Blocks.DRAGON_EGG
                || block == Blocks.BEACON
                || block == Blocks.RESPAWN_ANCHOR
                || block == Blocks.BUDDING_AMETHYST
                || block == Blocks.WATER
                || block == Blocks.LAVA
                || block == Blocks.CAKE
                || block == Blocks.SEA_PICKLE
                || block == Blocks.TURTLE_EGG
                || block == Blocks.SNOW
                || block instanceof net.minecraft.block.BedBlock
                || block instanceof net.minecraft.block.DoorBlock
                || block instanceof net.minecraft.block.TallPlantBlock
                || block instanceof net.minecraft.block.PistonBlock
                || block instanceof net.minecraft.block.PistonHeadBlock
                || block instanceof net.minecraft.block.SlabBlock
                || block instanceof net.minecraft.block.AbstractCandleBlock
                || block instanceof net.minecraft.block.CakeBlock
                || block instanceof net.minecraft.block.SeaPickleBlock
                || block instanceof net.minecraft.block.TurtleEggBlock
                || block instanceof net.minecraft.block.SnowBlock;
    }

    public static boolean isCopyable(ServerWorld world, BlockPos pos, BlockState state) {
        if (TempBlockSystem.isTracked(world, pos)) return false;
        if (state == null || state.isAir()) return false;
        if (!state.getFluidState().isEmpty()) return false; // Never capture water/lava (prevents Nether water)
        if (isForbiddenBlock(state.getBlock())) return false;
        if (state.hasBlockEntity()) return false; // Strip all container/block-entity blocks to prevent dupes
        if (TempBlockSystem.isPlayerBreakBlocked(world, pos)) return false;
        if (TempBlockSystem.isProtectedBlock(world, pos, state)) return false;
        return TimeDomainManager.mayModifyBlock(world, pos);
    }

    private static boolean intersectsLivingEntity(ServerWorld world, BlockPos pos) {
        Box box = new Box(pos.getX(), pos.getY(), pos.getZ(),
                pos.getX() + 1.0, pos.getY() + 1.0, pos.getZ() + 1.0);
        return !world.getEntitiesByClass(LivingEntity.class, box,
                e -> e.isAlive() && !e.isSpectator()).isEmpty();
    }

    public static boolean canCaptureOrSwap(ServerPlayerEntity player) {
        if (player == null || !(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return false;
        PortableChunkSystem store = get(world.getServer());
        Replica existing = store.replicas.get(player.getUuid());
        BlockPos origin = player.getBlockPos();
        if (existing != null && !existing.blocks().isEmpty()) {
            for (StoredBlock sb : existing.blocks()) {
                BlockPos target = origin.add(sb.dx(), sb.dy(), sb.dz());
                if (TempBlockSystem.isTracked(world, target)) continue;
                if (intersectsLivingEntity(world, target)) continue;
                if (!TimeDomainManager.mayModifyBlock(world, target)) continue;
                BlockState current = world.getBlockState(target);
                if (!current.isAir() && !isCopyable(world, target, current)) continue;
                if (isForbiddenBlockId(sb.blockId())) continue;
                Identifier blockId = Identifier.tryParse(sb.blockId());
                if (blockId == null || !Registries.BLOCK.containsId(blockId)) continue;
                if (!isForbiddenBlock(Registries.BLOCK.get(blockId))) return true;
            }
            player.sendMessage(Text.literal("Cannot swap Portable Chunk here (all target positions are protected).").formatted(Formatting.RED), true);
            return false;
        }
        int halfW = Math.max(2, Math.min(8, YPConfig.get().awakenings.portableChunkMaxWidth / 2));
        int height = Math.max(4, Math.min(32, YPConfig.get().awakenings.portableChunkMaxHeight));
        for (int dx = -halfW; dx <= halfW; dx++) {
            for (int dz = -halfW; dz <= halfW; dz++) {
                for (int dy = -2; dy < height - 2; dy++) {
                    BlockPos pos = origin.add(dx, dy, dz);
                    if (isCopyable(world, pos, world.getBlockState(pos))) return true;
                }
            }
        }
        player.sendMessage(Text.literal("No copyable terrain blocks found around you.").formatted(Formatting.YELLOW), true);
        return false;
    }

    public static boolean captureChunkReplica(ServerPlayerEntity player) {
        if (player == null || !(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return false;
        MinecraftServer server = world.getServer();
        CooldownSystem cds = CooldownSystem.get(server);
        if (!TestModeSystem.isEnabled(player.getUuid()) && !cds.checkReady(player, CD_CHUNK_CAPTURE, "Chunk Capture")) {
            return false;
        }
        PortableChunkSystem store = get(server);
        if (store.hasReplica(player.getUuid())) {
            player.sendMessage(Text.literal("You already have a captured Portable Chunk! Swap it out (Shift+H) before capturing another.")
                    .formatted(Formatting.YELLOW), true);
            return false;
        }

        int halfW = Math.max(2, Math.min(8, YPConfig.get().awakenings.portableChunkMaxWidth / 2));
        int height = Math.max(4, Math.min(32, YPConfig.get().awakenings.portableChunkMaxHeight));
        BlockPos origin = player.getBlockPos();

        List<StoredBlock> captured = new ArrayList<>();
        List<BlockPos> cutPositions = new ArrayList<>();
        for (int dx = -halfW; dx <= halfW; dx++) {
            for (int dz = -halfW; dz <= halfW; dz++) {
                for (int dy = -2; dy < height - 2; dy++) {
                    BlockPos pos = origin.add(dx, dy, dz);
                    BlockState state = world.getBlockState(pos);
                    if (!isCopyable(world, pos, state)) continue;
                    Identifier id = Registries.BLOCK.getId(state.getBlock());
                    captured.add(new StoredBlock(dx, dy, dz, id.toString()));
                    cutPositions.add(pos.toImmutable());
                }
            }
        }

        if (captured.isEmpty()) {
            player.sendMessage(Text.literal("No copyable terrain blocks found around you.").formatted(Formatting.YELLOW), true);
            return false;
        }

        // Conserve total world blocks (cut on capture) to eliminate infinite block duplication!
        for (BlockPos p : cutPositions) {
            world.setBlockState(p, Blocks.AIR.getDefaultState(), 2);
        }

        store.replicas.put(player.getUuid(), new Replica(halfW * 2 + 1, height, captured));
        store.markDirty();

        if (!TestModeSystem.isEnabled(player.getUuid())) {
            cds.set(player.getUuid(), CD_CHUNK_CAPTURE, YPConfig.get().awakenings.portableChunkCooldownSeconds * 20);
        }
        VfxSystem.shockwave(world, ParticleTypes.PORTAL, ParticleTypes.END_ROD, player.getEntityPos().add(0, 0.4, 0), halfW, 32);
        VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.3f, 0.8f);
        player.sendMessage(Text.literal("Captured Portable Chunk (" + captured.size() + " terrain blocks). Press Shift+H to place/swap!")
                .formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), true);
        return true;
    }

    public static boolean swapPortableChunk(ServerPlayerEntity player) {
        if (player == null || !(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return false;
        MinecraftServer server = world.getServer();
        PortableChunkSystem store = get(server);
        Replica existing = store.replicas.get(player.getUuid());
        if (existing == null || existing.blocks().isEmpty()) {
            player.sendMessage(Text.literal("No Portable Chunk captured yet. Press Shift+H to capture terrain first.").formatted(Formatting.YELLOW), true);
            return false;
        }

        CooldownSystem cds = CooldownSystem.get(server);
        if (!TestModeSystem.isEnabled(player.getUuid()) && !cds.checkReady(player, CD_CHUNK_SWAP, "Portable Chunk Swap")) {
            return false;
        }

        BlockPos origin = player.getBlockPos();
        List<StoredBlock> nextStored = new ArrayList<>();
        int placed = 0;

        for (StoredBlock sb : existing.blocks()) {
            BlockPos target = origin.add(sb.dx(), sb.dy(), sb.dz());
            if (TempBlockSystem.isTracked(world, target)) {
                nextStored.add(sb);
                continue;
            }
            if (intersectsLivingEntity(world, target)) {
                nextStored.add(sb);
                continue;
            }
            if (!TimeDomainManager.mayModifyBlock(world, target)) {
                nextStored.add(sb);
                continue;
            }
            BlockState current = world.getBlockState(target);
            if (!current.isAir() && !isCopyable(world, target, current)) {
                nextStored.add(sb);
                continue;
            }

            if (isForbiddenBlockId(sb.blockId())) continue;
            Identifier blockId = Identifier.tryParse(sb.blockId());
            if (blockId == null || !Registries.BLOCK.containsId(blockId)) continue;
            Block newBlock = Registries.BLOCK.get(blockId);
            if (isForbiddenBlock(newBlock)) continue;

            if (!current.isAir()) {
                nextStored.add(new StoredBlock(sb.dx(), sb.dy(), sb.dz(), Registries.BLOCK.getId(current.getBlock()).toString()));
            }
            world.setBlockState(target, newBlock.getDefaultState(), 2);
            placed++;
        }

        if (placed == 0) {
            player.sendMessage(Text.literal("Cannot swap Portable Chunk here (all target positions are protected).").formatted(Formatting.RED), true);
            return false;
        }

        if (!nextStored.isEmpty()) {
            store.replicas.put(player.getUuid(), new Replica(existing.width(), existing.height(), nextStored));
        } else {
            store.replicas.remove(player.getUuid());
        }
        store.markDirty();

        if (!TestModeSystem.isEnabled(player.getUuid())) {
            cds.set(player.getUuid(), CD_CHUNK_SWAP, YPConfig.get().awakenings.portableChunkCooldownSeconds * 20);
        }
        VfxSystem.shockwave(world, ParticleTypes.REVERSE_PORTAL, ParticleTypes.PORTAL,
                Vec3d.ofCenter(origin), Math.max(4.0, existing.width() * 0.5), 36);
        VfxSystem.playSound(world, Vec3d.ofCenter(origin), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.3f, 0.7f);
        player.sendMessage(Text.literal("Swapped Portable Chunk (" + placed + " blocks)!").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), true);
        return true;
    }

    public NbtCompound toNbt() {
        NbtCompound root = new NbtCompound();
        NbtCompound playersNbt = new NbtCompound();
        replicas.forEach((uuid, replica) -> {
            NbtCompound rNbt = new NbtCompound();
            rNbt.putInt("W", replica.width());
            rNbt.putInt("H", replica.height());
            NbtList list = new NbtList();
            for (StoredBlock sb : replica.blocks()) {
                NbtCompound b = new NbtCompound();
                b.putInt("x", sb.dx());
                b.putInt("y", sb.dy());
                b.putInt("z", sb.dz());
                b.putString("id", sb.blockId());
                list.add(b);
            }
            rNbt.put("Blocks", list);
            playersNbt.put(uuid.toString(), rNbt);
        });
        root.put("Replicas", playersNbt);
        return root;
    }

    public static PortableChunkSystem fromNbt(NbtCompound root) {
        PortableChunkSystem sys = new PortableChunkSystem();
        NbtCompound playersNbt = root.getCompoundOrEmpty("Replicas");
        for (String key : playersNbt.getKeys()) {
            try {
                UUID id = UUID.fromString(key);
                NbtCompound rNbt = playersNbt.getCompoundOrEmpty(key);
                int w = Math.max(1, rNbt.getInt("W", 8));
                int h = Math.max(1, rNbt.getInt("H", 8));
                NbtList list = rNbt.getListOrEmpty("Blocks");
                List<StoredBlock> blocks = new ArrayList<>(list.size());
                for (int i = 0; i < list.size(); i++) {
                    NbtCompound b = list.getCompoundOrEmpty(i);
                    String blockId = b.getString("id", "");
                    if (!blockId.isBlank()) {
                        blocks.add(new StoredBlock(b.getInt("x", 0), b.getInt("y", 0), b.getInt("z", 0), blockId));
                    }
                }
                if (!blocks.isEmpty()) sys.replicas.put(id, new Replica(w, h, blocks));
            } catch (IllegalArgumentException ignored) {}
        }
        return sys;
    }
}
