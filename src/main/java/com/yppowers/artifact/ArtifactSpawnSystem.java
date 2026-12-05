package com.yppowers.artifact;

import com.yppowers.config.ArtifactConfig;
import com.yppowers.config.YPConfig;
import com.yppowers.item.ItemMarkerUtil;
import com.yppowers.item.YPItems;
import com.yppowers.mixin.DoubleInventoryAccessor;
import com.yppowers.system.VfxSystem;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.passive.AllayEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.DoubleInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

/**
 * Manages scheduled spawning, vault placement, and strict anti-hiding containment
 * for World Artifacts (Grimoire of Light & Gauntlet of Darkness).
 */
public final class ArtifactSpawnSystem {
    public static final String KEY_GENERATION = "YPArtifactGen";

    private ArtifactSpawnSystem() {}

    public static boolean isArtifact(ItemStack stack) {
        return isGrimoire(stack) || isGauntlet(stack);
    }

    public static boolean isGrimoire(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.isOf(YPItems.GRIMOIRE_OF_LIGHT);
    }

    public static boolean isGauntlet(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.isOf(YPItems.GAUNTLET_OF_DARKNESS);
    }

    public static boolean isAllowedStorageInventory(Inventory inventory) {
        if (inventory instanceof PlayerInventory) return true;
        if (inventory instanceof DoubleInventory dbl) {
            DoubleInventoryAccessor acc = (DoubleInventoryAccessor) dbl;
            return isAllowedStorageInventory(acc.yppowers$getFirst())
                    && isAllowedStorageInventory(acc.yppowers$getSecond());
        }
        return false;
    }

    /** Prevents players from hiding artifacts or soulbound items inside Armor Stands, Allays, Item Frames, Decorated Pots, Shelves, or Chiseled Bookshelves. */
    public static ActionResult guardEntityInteraction(ServerPlayerEntity player, Hand hand, Entity target) {
        ItemStack held = player.getStackInHand(hand);
        boolean artifact = isArtifact(held);
        boolean soulbound = com.yppowers.system.SoulboundItemSystem.isSoulbound(held);
        if (!artifact && !soulbound) return ActionResult.PASS;
        if (target instanceof ArmorStandEntity
                || target instanceof AllayEntity
                || target instanceof net.minecraft.entity.decoration.ItemFrameEntity) {
            String label = artifact ? "World Artifacts" : "Soulbound items";
            player.sendMessage(Text.literal(label + " cannot be stored on " + target.getName().getString() + ".")
                    .formatted(Formatting.RED), true);
            return ActionResult.FAIL;
        }
        return ActionResult.PASS;
    }

    public static ActionResult guardBlockInteraction(ServerPlayerEntity player, Hand hand, BlockPos pos) {
        if (!(player.getEntityWorld() instanceof ServerWorld world)) return ActionResult.PASS;
        var state = world.getBlockState(pos);
        if (state.getBlock() instanceof net.minecraft.block.ShelfBlock) {
            for (int i = 0; i < 9; i++) {
                ItemStack slotStack = player.getInventory().getStack(i);
                if (isArtifact(slotStack) || com.yppowers.system.SoulboundItemSystem.isSoulbound(slotStack)) {
                    String label = isArtifact(slotStack) ? "World Artifacts" : "Soulbound items";
                    player.sendMessage(Text.literal(label + " cannot be stored on a Shelf while in your hotbar.")
                            .formatted(Formatting.RED), true);
                    return ActionResult.FAIL;
                }
            }
        }
        ItemStack held = player.getStackInHand(hand);
        boolean artifact = isArtifact(held);
        boolean soulbound = com.yppowers.system.SoulboundItemSystem.isSoulbound(held);
        if (!artifact && !soulbound) return ActionResult.PASS;
        if (state.isOf(Blocks.DECORATED_POT) || state.isOf(Blocks.CHISELED_BOOKSHELF)
                || state.isOf(Blocks.ENDER_CHEST) || state.isOf(Blocks.HOPPER)
                || state.getBlock() instanceof net.minecraft.block.ShelfBlock) {
            String label = artifact ? "World Artifacts" : "Soulbound items";
            player.sendMessage(Text.literal(label + " cannot be stored in that container.")
                    .formatted(Formatting.RED), true);
            return ActionResult.FAIL;
        }
        return ActionResult.PASS;
    }

    public static boolean isCurrentGeneration(MinecraftServer server, ItemStack stack) {
        if (server == null || !isArtifact(stack)) return false;
        ArtifactStore store = ArtifactStore.get(server);
        int gen = getGeneration(stack);
        if (isGrimoire(stack)) return gen == store.grimoireGeneration && gen > 0;
        if (isGauntlet(stack)) return gen == store.gauntletGeneration && gen > 0;
        return false;
    }

    public static ItemStack createGrimoire(int generation) {
        ItemStack stack = new ItemStack(YPItems.GRIMOIRE_OF_LIGHT);
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Grimoire of Light").formatted(Formatting.YELLOW, Formatting.BOLD));
        ItemMarkerUtil.setString(stack, KEY_GENERATION, Integer.toString(generation));
        return stack;
    }

    public static ItemStack createGauntlet(int generation) {
        ItemStack stack = new ItemStack(YPItems.GAUNTLET_OF_DARKNESS);
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Gauntlet of Darkness").formatted(Formatting.DARK_PURPLE, Formatting.BOLD));
        ItemMarkerUtil.setString(stack, KEY_GENERATION, Integer.toString(generation));
        return stack;
    }

    public static int getGeneration(ItemStack stack) {
        String raw = ItemMarkerUtil.getString(stack, KEY_GENERATION, "");
        if (raw == null || raw.isEmpty()) return 0;
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    public static void serverStarted(MinecraftServer server) {
        ArtifactStore store = ArtifactStore.get(server);
        ArtifactConfig cfg = YPConfig.get().artifacts;
        long now = server.getOverworld().getTime();
        if (cfg.autoSpawnEnabled) {
            if (!store.grimoireActive && store.grimoireNextSpawnTick < 0) {
                store.grimoireNextSpawnTick = now + cfg.respawnDelayMinutes * 60L * 20L;
                store.markDirty();
            }
            if (!store.gauntletActive && store.gauntletNextSpawnTick < 0) {
                store.gauntletNextSpawnTick = now + cfg.respawnDelayMinutes * 60L * 20L;
                store.markDirty();
            }
        }
    }

    public static void serverTick(MinecraftServer server) {
        if (server == null || server.getTicks() % 20 != 0) return;
        ArtifactStore store = ArtifactStore.get(server);
        ArtifactConfig cfg = YPConfig.get().artifacts;
        long now = server.getOverworld().getTime();

        // Enforce player cursor & inventory generation integrity (strip stale generations)
        enforcePlayerInventories(server, store);

        if (!cfg.autoSpawnEnabled) return;
        if (!store.grimoireActive && store.grimoireNextSpawnTick >= 0 && now >= store.grimoireNextSpawnTick) {
            spawnArtifactInWorld(server, true);
        }
        if (!store.gauntletActive && store.gauntletNextSpawnTick >= 0 && now >= store.gauntletNextSpawnTick) {
            spawnArtifactInWorld(server, false);
        }
    }

    public static BlockPos spawnArtifactInWorld(MinecraftServer server, boolean isGrimoire) {
        if (server == null) return null;
        ServerWorld overworld = server.getOverworld();
        ArtifactConfig cfg = YPConfig.get().artifacts;
        ArtifactStore store = ArtifactStore.get(server);

        double angle = overworld.random.nextDouble() * Math.PI * 2.0;
        int radius = cfg.spawnRadiusMin + overworld.random.nextInt(Math.max(1, cfg.spawnRadiusMax - cfg.spawnRadiusMin));
        int x = (int) Math.round(Math.cos(angle) * radius);
        int z = (int) Math.round(Math.sin(angle) * radius);

        overworld.getChunk(x >> 4, z >> 4);
        int y = Math.max(overworld.getBottomY() + 10, overworld.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z));
        BlockPos pos = new BlockPos(x, y, z);

        if (isGrimoire) {
            store.grimoireGeneration++;
            store.grimoireActive = true;
            store.grimoireLastPos = pos;
            store.grimoireNextSpawnTick = -1L;
            placeGrimoirePedestal(overworld, pos, store.grimoireGeneration);
            broadcast(server, Text.literal("The Grimoire of Light has manifested at (" + x + ", " + y + ", " + z + ")!")
                    .formatted(Formatting.YELLOW, Formatting.BOLD));
        } else {
            store.gauntletGeneration++;
            store.gauntletActive = true;
            store.gauntletLastPos = pos;
            store.gauntletNextSpawnTick = -1L;
            placeGauntletVault(overworld, pos, store.gauntletGeneration);
            broadcast(server, Text.literal("The Gauntlet of Darkness vault has surfaced at (" + x + ", " + y + ", " + z + ")!")
                    .formatted(Formatting.DARK_PURPLE, Formatting.BOLD));
        }
        store.markDirty();
        return pos;
    }

    public static void giveToPlayer(ServerPlayerEntity player, boolean isGrimoire) {
        if (player == null || player.getEntityWorld().getServer() == null) return;
        ArtifactStore store = ArtifactStore.get(player.getEntityWorld().getServer());
        ItemStack stack;
        if (isGrimoire) {
            store.grimoireGeneration++;
            store.grimoireActive = true;
            stack = createGrimoire(store.grimoireGeneration);
        } else {
            store.gauntletGeneration++;
            store.gauntletActive = true;
            stack = createGauntlet(store.gauntletGeneration);
        }
        store.markDirty();
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }

    public static void scheduleRespawn(MinecraftServer server, boolean isGrimoire) {
        if (server == null) return;
        ArtifactStore store = ArtifactStore.get(server);
        long delay = YPConfig.get().artifacts.respawnDelayMinutes * 60L * 20L;
        long target = server.getOverworld().getTime() + delay;
        if (isGrimoire) {
            store.grimoireActive = false;
            store.grimoireNextSpawnTick = target;
        } else {
            store.gauntletActive = false;
            store.gauntletNextSpawnTick = target;
        }
        store.markDirty();
    }

    private static void placeGrimoirePedestal(ServerWorld world, BlockPos center, int generation) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                world.setBlockState(center.add(dx, -1, dz),
                        (dx == 0 && dz == 0) ? Blocks.GLOWSTONE.getDefaultState() : Blocks.QUARTZ_BLOCK.getDefaultState());
                world.setBlockState(center.add(dx, 0, dz), Blocks.AIR.getDefaultState());
                world.setBlockState(center.add(dx, 1, dz), Blocks.AIR.getDefaultState());
            }
        }
        world.setBlockState(center, Blocks.CHEST.getDefaultState());
        BlockEntity be = world.getBlockEntity(center);
        if (be instanceof ChestBlockEntity chest) {
            chest.setStack(13, createGrimoire(generation));
            chest.markDirty();
        }
        VfxSystem.lightPillar(world, ParticleTypes.END_ROD, Vec3d.ofCenter(center), 24.0, 32);
        VfxSystem.playSound(world, Vec3d.ofCenter(center), SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.BLOCKS, 1.5f, 1.2f);
    }

    private static void placeGauntletVault(ServerWorld world, BlockPos center, int generation) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean rim = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                world.setBlockState(center.add(dx, -1, dz),
                        rim ? Blocks.OBSIDIAN.getDefaultState() : Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState());
                for (int dy = 0; dy <= 2; dy++) {
                    world.setBlockState(center.add(dx, dy, dz), Blocks.AIR.getDefaultState());
                }
            }
        }
        world.setBlockState(center, Blocks.CHEST.getDefaultState());
        BlockEntity be = world.getBlockEntity(center);
        if (be instanceof ChestBlockEntity chest) {
            chest.setStack(13, createGauntlet(generation));
            chest.markDirty();
        }
        VfxSystem.lightPillar(world, ParticleTypes.PORTAL, Vec3d.ofCenter(center), 24.0, 32);
        VfxSystem.playSound(world, Vec3d.ofCenter(center), SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.BLOCKS, 1.2f, 0.7f);
    }

    private static void enforcePlayerInventories(MinecraftServer server, ArtifactStore store) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            PlayerInventory inv = player.getInventory();
            for (int i = 0; i < inv.size(); i++) {
                ItemStack s = inv.getStack(i);
                if (isStaleGeneration(s, store)) {
                    inv.setStack(i, ItemStack.EMPTY);
                }
            }
            if (player.currentScreenHandler != null && isStaleGeneration(player.currentScreenHandler.getCursorStack(), store)) {
                player.currentScreenHandler.setCursorStack(ItemStack.EMPTY);
            }
            // Strip any artifacts sneaked into Ender Chest
            Inventory ender = player.getEnderChestInventory();
            for (int i = 0; i < ender.size(); i++) {
                ItemStack s = ender.getStack(i);
                if (isArtifact(s)) {
                    ender.setStack(i, ItemStack.EMPTY);
                    if (!isStaleGeneration(s, store) && !inv.insertStack(s)) {
                        player.dropItem(s, false);
                    }
                    player.sendMessage(Text.literal("World Artifacts cannot be kept in Ender Chests!").formatted(Formatting.RED), true);
                }
            }
        }
        // Collect stale dropped artifact entities first to avoid mutating ServerWorld.iterateEntities()
        for (ServerWorld world : server.getWorlds()) {
            java.util.List<ItemEntity> toDiscard = new java.util.ArrayList<>();
            for (Entity entity : world.iterateEntities()) {
                if (entity instanceof ItemEntity item && isStaleGeneration(item.getStack(), store)) {
                    toDiscard.add(item);
                }
            }
            for (ItemEntity stale : toDiscard) {
                if (!stale.isRemoved()) stale.discard();
            }
        }
    }

    private static boolean isStaleGeneration(ItemStack stack, ArtifactStore store) {
        if (isGrimoire(stack)) {
            int gen = getGeneration(stack);
            return store.grimoireGeneration > 0 && gen < store.grimoireGeneration;
        }
        if (isGauntlet(stack)) {
            int gen = getGeneration(stack);
            return store.gauntletGeneration > 0 && gen < store.gauntletGeneration;
        }
        return false;
    }

    private static void broadcast(MinecraftServer server, Text message) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            p.sendMessage(message, false);
        }
    }
}
