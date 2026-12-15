package com.yppowers.power.poseidon;

import com.yppowers.YPPowersMod;
import com.yppowers.config.PowerConfigs;
import com.yppowers.config.YPConfig;
import com.yppowers.core.AbilitySlot;
import com.yppowers.core.AbilitySpec;
import com.yppowers.core.Power;
import com.yppowers.core.PowerId;
import com.yppowers.item.ItemMarkerUtil;
import com.yppowers.mixin.EntityVelocityAccessor;
import com.yppowers.network.YPNetworking;
import com.yppowers.power.timewarper.TimeDomainManager;
import com.yppowers.progression.AwakeningSystem;
import com.yppowers.system.CombatUtil;
import com.yppowers.system.CooldownSystem;
import com.yppowers.system.FreezeSystem;
import com.yppowers.system.SoulboundItemSystem;
import com.yppowers.system.TempBlockSystem;
import com.yppowers.system.TestModeSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.Structure;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Poseidon: water dominance passives (Dolphin's Grace, Water Breathing, Regen V, Haste/Res/Strength,
 * hunger protection, +20% water combat), land penalties, mode-swapping soulbound Trident (G/R), and Tsunami (H).
 * Awakening: Ocean Sink — strips loaded terrain layer-by-layer toward sea level (Overworld only).
 */
public final class PoseidonPower extends Power {
    private static final String CD_SWAP = "poseidon_swap";
    private static final String CD_TSUNAMI = "poseidon_tsunami";
    private static final String TRIDENT_TAG = "poseidon_trident";
    private static final String KEY_RIPTIDE = "YPPoseidonRiptide";
    private static final Identifier MOD_LAND_SLOW = Identifier.of(YPPowersMod.MOD_ID, "poseidon_land_slow");

    // Per-player Ocean Sink tasks (loaded-chunk terrain stripping)
    private static final Map<UUID, SinkTask> SINK_TASKS = new ConcurrentHashMap<>();
    private static final int SINK_COLUMNS_PER_TICK = 512;

    public record ChunkBounds(int minChunkX, int maxChunkX, int minChunkZ, int maxChunkZ) {}

    public static ChunkBounds computeChunkBounds(int centerX, int centerZ, int radius) {
        int r = Math.max(0, radius);
        return new ChunkBounds(
                (centerX - r) >> 4,
                (centerX + r) >> 4,
                (centerZ - r) >> 4,
                (centerZ + r) >> 4
        );
    }

    private static final class ActiveTsunami {
        final UUID ownerId;
        final ServerWorld world;
        final Vec3d origin;
        final double maxRadius;
        final int maxTicks;
        final double damage;
        final int stunTicks;
        int tick;
        final Set<UUID> hitEntities = new HashSet<>();

        ActiveTsunami(UUID ownerId, ServerWorld world, Vec3d origin, double maxRadius, int maxTicks, double damage, int stunTicks) {
            this.ownerId = ownerId;
            this.world = world;
            this.origin = origin;
            this.maxRadius = maxRadius;
            this.maxTicks = maxTicks;
            this.damage = damage;
            this.stunTicks = stunTicks;
        }
    }

    private static final class SinkTask {
        final ServerWorld world;
        final int centerX;
        final int centerZ;
        final int radius;
        final int seaLevel;
        final int startY;
        final List<ChunkPos> chunks;
        int layerY;
        int columnCursor;
        int ticks;
        long removedBlocks;
        BlockPos lastWorkPos;
        boolean terrainComplete;

        SinkTask(ServerWorld world, int centerX, int centerZ, int radius, int seaLevel, int startY, List<ChunkPos> chunks) {
            this.world = world;
            this.centerX = centerX;
            this.centerZ = centerZ;
            this.radius = radius;
            this.seaLevel = seaLevel;
            this.startY = startY;
            this.chunks = chunks;
            this.layerY = startY;
        }
    }

    private final List<ActiveTsunami> activeWaves = new ArrayList<>();

    @Override
    public PowerId id() {
        return PowerId.POSEIDON;
    }

    @Override
    public boolean hasActiveAwakening() {
        return true;
    }

    @Override
    public void onAwakeningActivate(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        if (!world.getRegistryKey().equals(World.OVERWORLD)) {
            player.sendMessage(Text.literal("Ocean Sink can only be used in the Overworld.").formatted(Formatting.RED), true);
            return;
        }
        if (SINK_TASKS.containsKey(player.getUuid())) {
            player.sendMessage(Text.literal("Your Ocean Sink is already in progress.").formatted(Formatting.RED), true);
            return;
        }
        if (!TestModeSystem.isEnabled(player.getUuid())) {
            int cooldown = CooldownSystem.get(world.getServer()).getRemaining(player.getUuid(), awakeningCooldownKey());
            if (cooldown > 0) {
                player.sendMessage(Text.literal("Ocean Sink recharging: " + ((cooldown + 19) / 20) + "s").formatted(Formatting.RED), true);
                return;
            }
        }
        AwakeningSystem.requestDestructiveConfirmation(player, PowerId.POSEIDON, "POSEIDON_SINK",
                "Poseidon Awakening (Ocean Sink) will strip loaded terrain toward sea level!");
        YPNetworking.sendOpenPoseidonConfirm(player);
    }

    @Override
    public void onAwakeningConfirm(ServerPlayerEntity player, String actionId) {
        if ("POSEIDON_SINK".equals(actionId)) {
            startOceanSink(player);
        }
    }

    /** Called by YPNetworking when the client confirms the Poseidon confirmation screen. */
    public void startOceanSink(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        if (!world.getRegistryKey().equals(World.OVERWORLD)) {
            player.sendMessage(Text.literal("Ocean Sink can only be used in the Overworld.").formatted(Formatting.RED), true);
            return;
        }
        if (SINK_TASKS.containsKey(player.getUuid())) {
            player.sendMessage(Text.literal("Your Ocean Sink is already in progress.").formatted(Formatting.RED), true);
            return;
        }

        var cfg = YPConfig.get().awakenings;
        int radius = cfg.poseidonSinkRadius;
        int centerX = player.getBlockPos().getX();
        int centerZ = player.getBlockPos().getZ();
        int seaLevel = world.getSeaLevel();

        List<ChunkPos> loadedChunks = snapshotLoadedChunks(world, centerX, centerZ, radius);
        if (loadedChunks.isEmpty()) {
            player.sendMessage(Text.literal("No loaded terrain was found in Ocean Sink radius.").formatted(Formatting.RED), true);
            return;
        }

        int maxSurfaceY = seaLevel;
        long radiusSq = (long) radius * radius;
        for (ChunkPos cp : loadedChunks) {
            int baseX = cp.x << 4;
            int baseZ = cp.z << 4;
            for (int lx = 0; lx < 16; lx++) {
                int bx = baseX + lx;
                long dx = bx - centerX;
                for (int lz = 0; lz < 16; lz++) {
                    int bz = baseZ + lz;
                    long dz = bz - centerZ;
                    if (dx * dx + dz * dz > radiusSq) continue;
                    int topY = world.getTopY(Heightmap.Type.MOTION_BLOCKING, bx, bz);
                    if (topY > maxSurfaceY) maxSurfaceY = topY;
                }
            }
        }
        int startY = Math.min(maxSurfaceY, world.getTopYInclusive());
        if (startY <= seaLevel) {
            player.sendMessage(Text.literal("No loaded terrain extends above sea level in Ocean Sink radius.").formatted(Formatting.RED), true);
            return;
        }

        if (!TestModeSystem.isEnabled(player.getUuid())) {
            CooldownSystem.get(world.getServer()).setPersistent(player.getUuid(), awakeningCooldownKey(), cfg.poseidonSinkCooldownSeconds * 20);
        }

        SinkTask task = new SinkTask(world, centerX, centerZ, radius, seaLevel, startY, loadedChunks);
        SINK_TASKS.put(player.getUuid(), task);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.PLAYERS, 1.4f, 0.55f);
        VfxSystem.burst(world, ParticleTypes.SPLASH, player.getEntityPos(), 36, 1.2, 0.08);
        player.sendMessage(Text.literal("OCEAN SINK — stripping " + loadedChunks.size() + " loaded chunks toward sea level.")
                .formatted(Formatting.AQUA, Formatting.BOLD), true);
    }

    @Override
    public void onServerTick(MinecraftServer server) {
        if (server == null || com.yppowers.system.GraceSystem.isActive(server)) {
            SINK_TASKS.clear();
            activeWaves.clear();
            return;
        }
        Iterator<Map.Entry<UUID, SinkTask>> it = SINK_TASKS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, SinkTask> entry = it.next();
            UUID id = entry.getKey();
            SinkTask task = entry.getValue();
            ServerPlayerEntity owner = server.getPlayerManager().getPlayer(id);
            if (owner == null || !owner.isAlive()
                    || !owner.getEntityWorld().equals(task.world)
                    || !task.world.getRegistryKey().equals(World.OVERWORLD)) {
                it.remove();
                if (owner != null && owner.isAlive()) {
                    owner.sendMessage(Text.literal("Poseidon's terrain stripping stopped.").formatted(Formatting.YELLOW), true);
                }
                continue;
            }
            tickSink(server, owner, task);
            if (task.terrainComplete) {
                it.remove();
                worldFinish(server, owner, task);
            }
        }
        // Existing tsunami logic
        if (activeWaves.isEmpty()) return;
        Iterator<ActiveTsunami> waveIt = activeWaves.iterator();
        while (waveIt.hasNext()) {
            ActiveTsunami wave = waveIt.next();
            wave.tick++;
            double progress = (double) wave.tick / Math.max(1, wave.maxTicks);
            double radius = Math.max(1.5, wave.maxRadius * progress);
            ServerPlayerEntity owner = server.getPlayerManager().getPlayer(wave.ownerId);

            VfxSystem.ring(wave.world, ParticleTypes.SPLASH, wave.origin.add(0, 0.6, 0), radius, 36, 0.15);
            VfxSystem.ring(wave.world, ParticleTypes.BUBBLE_POP, wave.origin.add(0, 1.5, 0), radius, 24, 0.05);

            if (owner != null && owner.isAlive()) {
                Box box = Box.of(wave.origin, radius * 2.0, 6.0, radius * 2.0);
                for (LivingEntity target : wave.world.getEntitiesByClass(LivingEntity.class, box,
                        e -> !wave.hitEntities.contains(e.getUuid()) && CombatUtil.canHarm(owner, e))) {
                    double dist = target.getEntityPos().distanceTo(wave.origin);
                    if (Math.abs(dist - radius) <= 2.5) {
                        wave.hitEntities.add(target.getUuid());
                        target.damage(wave.world, wave.world.getDamageSources().indirectMagic(owner, owner), (float) wave.damage);
                        Vec3d push = target.getEntityPos().subtract(wave.origin).normalize();
                        target.setVelocity(push.x * 1.4, 0.55, push.z * 1.4);
                        ((EntityVelocityAccessor) target).invokeYppowersScheduleVelocityUpdate();
                        if (wave.stunTicks > 0) {
                            FreezeSystem.freeze(target, FreezeSystem.Source.POSEIDON_TSUNAMI, wave.stunTicks);
                        }
                    }
                }
            }
            if (wave.tick >= wave.maxTicks) waveIt.remove();
        }
    }

    private void tickSink(MinecraftServer server, ServerPlayerEntity player, SinkTask task) {
        task.ticks++;
        if (!task.terrainComplete) {
            int totalColumns = task.chunks.size() * 256;
            int checks = 0;
            int budget = Math.max(512, SINK_COLUMNS_PER_TICK);
            while (checks < budget && task.layerY >= task.seaLevel && task.columnCursor < totalColumns) {
                int cursor = task.columnCursor++;
                checks++;
                ChunkPos chunk = task.chunks.get(cursor >>> 8);
                if (!task.world.isChunkLoaded(chunk.x, chunk.z)) continue;
                int blockX = chunk.x * 16 + (cursor & 15);
                int blockZ = chunk.z * 16 + ((cursor >>> 4) & 15);
                long dx = blockX - task.centerX;
                long dz = blockZ - task.centerZ;
                if (dx * dx + dz * dz > (long) task.radius * task.radius) continue;
                BlockPos pos = new BlockPos(blockX, task.layerY, blockZ);
                if (!task.world.getWorldBorder().contains(pos)) continue;
                BlockState state = task.world.getBlockState(pos);
                if (state.isAir()
                        || state.getFluidState().isIn(FluidTags.WATER)
                        || !TimeDomainManager.mayModifyBlock(task.world, pos)
                        || isProtected(task.world, pos)) {
                    continue;
                }
                if (task.world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL)) {
                    task.removedBlocks++;
                    task.lastWorkPos = pos;
                }
            }
            if (task.columnCursor >= totalColumns) {
                task.columnCursor = 0;
                task.layerY--;
                if (task.layerY < task.seaLevel) {
                    task.terrainComplete = true;
                }
            }
        }

        if (task.lastWorkPos != null && task.ticks % 10 == 0) {
            BlockPos p = task.lastWorkPos;
            task.world.playSound(null, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5,
                    SoundEvents.BLOCK_STONE_BREAK, SoundCategory.BLOCKS, 0.35f, 1.0f);
            VfxSystem.burst(task.world, ParticleTypes.SPLASH, Vec3d.ofCenter(p), 5, 0.35, 0.015);
        }
        if (task.ticks % 200 == 0 && !task.terrainComplete && player.isAlive()) {
            player.sendMessage(Text.literal("Ocean Sink stripping Y=" + task.layerY
                            + " — " + task.removedBlocks + " blocks removed.")
                    .formatted(Formatting.AQUA), true);
        }
    }

    private void worldFinish(MinecraftServer server, ServerPlayerEntity player, SinkTask task) {
        SINK_TASKS.remove(player.getUuid());
        if (player.getEntityWorld() instanceof ServerWorld world) {
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_STONE_BREAK, SoundCategory.BLOCKS, 1.0f, 0.8f);
            VfxSystem.burst(world, ParticleTypes.SPLASH, player.getEntityPos(), 24, 0.8, 0.05);
        }
        player.sendMessage(Text.literal("Ocean Sink complete — " + task.removedBlocks
                        + " blocks removed. Only chunks loaded when it began were affected.")
                .formatted(Formatting.AQUA, Formatting.BOLD), true);
    }

    private static List<ChunkPos> snapshotLoadedChunks(ServerWorld world, int centerX, int centerZ, int radius) {
        List<ChunkPos> result = new ArrayList<>();
        ChunkBounds bounds = computeChunkBounds(centerX, centerZ, radius);
        long radiusSquared = (long) radius * radius;
        for (int cx = bounds.minChunkX(); cx <= bounds.maxChunkX(); cx++) {
            for (int cz = bounds.minChunkZ(); cz <= bounds.maxChunkZ(); cz++) {
                if (!world.isChunkLoaded(cx, cz)) continue;
                int closestX = Math.max(cx * 16, Math.min(centerX, cx * 16 + 15));
                int closestZ = Math.max(cz * 16, Math.min(centerZ, cz * 16 + 15));
                long dx = closestX - centerX;
                long dz = closestZ - centerZ;
                if (dx * dx + dz * dz <= radiusSquared) result.add(new ChunkPos(cx, cz));
            }
        }
        return result;
    }

    private static boolean isProtected(ServerWorld world, BlockPos pos) {
        return TempBlockSystem.isProtectedBlock(world, pos, world.getBlockState(pos));
    }

    @Override
    public void onServerStopped(MinecraftServer server) {
        activeWaves.clear();
        SINK_TASKS.clear();
    }

    @Override
    public void onPlayerTick(ServerPlayerEntity player) {
        EntityAttributeInstance speed = player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server != null && com.yppowers.system.GraceSystem.isActive(server)) {
            if (speed != null && speed.getModifier(MOD_LAND_SLOW) != null) speed.removeModifier(MOD_LAND_SLOW);
            return;
        }
        PowerConfigs.Poseidon cfg = YPConfig.get().powers.poseidon;
        boolean inWater = meetsWaterCondition(player);

        if (inWater) {
            if (speed != null && speed.getModifier(MOD_LAND_SLOW) != null) speed.removeModifier(MOD_LAND_SLOW);
            refreshEffect(player, StatusEffects.WATER_BREATHING, 0);
            refreshEffect(player, StatusEffects.DOLPHINS_GRACE, 0);
            refreshEffect(player, StatusEffects.REGENERATION, cfg.waterRegenerationAmplifier);
            if (cfg.waterBuffsEnabled) {
                refreshEffect(player, StatusEffects.HASTE, cfg.waterHasteAmplifier);
                refreshEffect(player, StatusEffects.RESISTANCE, cfg.waterResistanceAmplifier);
                refreshEffect(player, StatusEffects.STRENGTH, cfg.waterStrengthAmplifier);
            }
        } else {
            if (speed != null && speed.getModifier(MOD_LAND_SLOW) == null) {
                speed.addTemporaryModifier(new EntityAttributeModifier(
                        MOD_LAND_SLOW, -0.10, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
            refreshEffect(player, StatusEffects.WEAKNESS, 0);
        }
    }

    @Override
    public boolean shouldPreventHungerDepletion(ServerPlayerEntity player) {
        return YPConfig.get().powers.poseidon.waterHungerProtectionEnabled && meetsWaterCondition(player);
    }

    @Override
    public float modifyOutgoingDamage(ServerPlayerEntity attacker, Entity target, DamageSource source, float amount) {
        return meetsWaterCondition(attacker) ? amount * 1.20f : amount;
    }

    @Override
    public void onAssign(ServerPlayerEntity player) {
        ensureTrident(player);
    }

    @Override
    public void onJoin(ServerPlayerEntity player) {
        ensureTrident(player);
    }

    @Override
    public void onRespawn(ServerPlayerEntity newPlayer, ServerPlayerEntity oldPlayer) {
        ensureTrident(newPlayer);
    }

    @Override
    public void onDisconnect(ServerPlayerEntity player) {
        SINK_TASKS.remove(player.getUuid());
    }

    @Override
    public void onDeath(ServerPlayerEntity player) {
        SINK_TASKS.remove(player.getUuid());
    }

    @Override
    public void onRemove(ServerPlayerEntity player) {
        EntityAttributeInstance speed = player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(MOD_LAND_SLOW) != null) speed.removeModifier(MOD_LAND_SLOW);
        SINK_TASKS.remove(player.getUuid());
    }

    @Override
    public void onGrimoireSuspend(ServerPlayerEntity player) {
        onRemove(player);
    }

    @Override
    public void onGrimoireResume(ServerPlayerEntity player) {
        ensureTrident(player);
    }

    @Override
    public void onConfigReload(ServerPlayerEntity player) {
        ItemStack existing = SoulboundItemSystem.find(player, PowerId.POSEIDON, TRIDENT_TAG);
        if (!existing.isEmpty()) {
            applyTridentEnchants(player, existing, ItemMarkerUtil.hasFlag(existing, KEY_RIPTIDE));
            player.currentScreenHandler.sendContentUpdates();
        }
    }

    @Override
    public boolean shouldPreventDrop(ServerPlayerEntity player, ItemStack stack) {
        return SoulboundItemSystem.isSoulbound(stack, PowerId.POSEIDON, TRIDENT_TAG);
    }

    private boolean meetsWaterCondition(ServerPlayerEntity player) {
        String mode = YPConfig.get().powers.poseidon.waterCondition;
        return switch (mode) {
            case "SUBMERGED" -> player.isSubmergedInWater();
            case "SWIMMING_OR_SUBMERGED" -> player.isSubmergedInWater() || (player.isSwimming() && player.isTouchingWater());
            default -> player.isTouchingWaterOrRain();
        };
    }

    private boolean hasNearbyWater(ServerPlayerEntity player) {
        if (player.isTouchingWater()) return true;
        if (!(player.getEntityWorld() instanceof ServerWorld world)) return false;
        int r = (int) Math.ceil(YPConfig.get().powers.poseidon.tsunamiSearchRadius);
        BlockPos center = player.getBlockPos();
        int step = r > 16 ? 2 : 1;
        int centerY = center.getY();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int ring = 0; ring <= r; ring += step) {
            if (ring == 0) {
                if (hasWaterAtColumn(world, center.getX(), centerY, center.getZ(), pos)) return true;
                continue;
            }
            for (int dx = -ring; dx <= ring; dx += step) {
                if (hasWaterAtColumn(world, center.getX() + dx, centerY, center.getZ() - ring, pos)) return true;
                if (hasWaterAtColumn(world, center.getX() + dx, centerY, center.getZ() + ring, pos)) return true;
            }
            for (int dz = -ring + step; dz <= ring - step; dz += step) {
                if (hasWaterAtColumn(world, center.getX() - ring, centerY, center.getZ() + dz, pos)) return true;
                if (hasWaterAtColumn(world, center.getX() + ring, centerY, center.getZ() + dz, pos)) return true;
            }
        }
        return false;
    }

    private static boolean hasWaterAtColumn(ServerWorld world, int x, int centerY, int z, BlockPos.Mutable pos) {
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return false;
        for (int dy = -6; dy <= 6; dy += 2) {
            if (world.getBlockState(pos.set(x, centerY + dy, z)).isOf(Blocks.WATER)) return true;
        }
        return false;
    }

    private static void refreshEffect(ServerPlayerEntity player, net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.effect.StatusEffect> effect, int amp) {
        StatusEffectInstance cur = player.getStatusEffect(effect);
        if (cur == null || (cur.getAmplifier() == amp && cur.getDuration() <= 15)) {
            player.addStatusEffect(new StatusEffectInstance(effect, 45, amp, false, false));
        }
    }

    private static ItemStack ensureTrident(ServerPlayerEntity player) {
        ItemStack existing = SoulboundItemSystem.find(player, PowerId.POSEIDON, TRIDENT_TAG);
        if (!existing.isEmpty()) {
            applyTridentEnchants(player, existing, ItemMarkerUtil.hasFlag(existing, KEY_RIPTIDE));
            if (player.currentScreenHandler != null) player.currentScreenHandler.sendContentUpdates();
            return existing;
        }
        if (hasInFlightTrident(player)) return ItemStack.EMPTY;
        ItemStack stack = SoulboundItemSystem.ensureEquippedOrPresent(player, PowerId.POSEIDON, TRIDENT_TAG, () -> {
            ItemStack trident = new ItemStack(Items.TRIDENT);
            trident.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Trident of Poseidon").formatted(Formatting.AQUA, Formatting.BOLD));
            trident.set(DataComponentTypes.UNBREAKABLE, Unit.INSTANCE);
            ItemMarkerUtil.setFlag(trident, KEY_RIPTIDE, true);
            applyTridentEnchants(player, trident, true);
            return trident;
        });
        if (!stack.isEmpty()) {
            applyTridentEnchants(player, stack, ItemMarkerUtil.hasFlag(stack, KEY_RIPTIDE));
            if (player.currentScreenHandler != null) player.currentScreenHandler.sendContentUpdates();
        }
        return stack;
    }

    private static boolean hasInFlightTrident(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        UUID playerId = player.getUuid();
        for (ServerWorld world : server.getWorlds()) {
            for (Entity entity : world.iterateEntities()) {
                if (!(entity instanceof TridentEntity trident) || !trident.isAlive()) continue;
                Entity owner = trident.getOwner();
                if (owner == null || !playerId.equals(owner.getUuid())) continue;
                if (SoulboundItemSystem.isSoulbound(trident.getWeaponStack(), PowerId.POSEIDON, TRIDENT_TAG)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void applyTridentEnchants(ServerPlayerEntity player, ItemStack trident, boolean riptide) {
        trident.set(DataComponentTypes.UNBREAKABLE, Unit.INSTANCE);
        var reg = player.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT);
        trident.set(DataComponentTypes.ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT);
        EnchantmentHelper.apply(trident, builder -> {
            if (riptide) {
                builder.add(reg.getOrThrow(Enchantments.RIPTIDE), 3);
            } else {
                builder.add(reg.getOrThrow(Enchantments.LOYALTY), 3);
                builder.add(reg.getOrThrow(Enchantments.CHANNELING), 1);
            }
            builder.add(reg.getOrThrow(Enchantments.IMPALING), 5);
        });
    }

    @Override
    public List<AbilitySpec> hudAbilities(ServerPlayerEntity player) {
        return List.of(
                AbilitySpec.active(AbilitySlot.PRIMARY, "Trident Mode", CD_SWAP),
                AbilitySpec.active(AbilitySlot.SECONDARY, "Tsunami", CD_TSUNAMI)
        );
    }

    @Override
    public String hudStatusChip(ServerPlayerEntity player) {
        ItemStack trident = SoulboundItemSystem.find(player, PowerId.POSEIDON, TRIDENT_TAG);
        String mode = !trident.isEmpty() && ItemMarkerUtil.hasFlag(trident, KEY_RIPTIDE) ? "Riptide" : "Loyalty";
        return (meetsWaterCondition(player) ? "In Water" : "On Land") + " • " + mode;
    }

    @Override
    public boolean supportsSlot(ServerPlayerEntity player, AbilitySlot slot) {
        return slot == AbilitySlot.PRIMARY || slot == AbilitySlot.SECONDARY;
    }

    @Override
    public double energyCost(ServerPlayerEntity player, AbilitySlot slot) {
        return slot == AbilitySlot.PRIMARY ? 0.0 : super.energyCost(player, slot);
    }

    @Override
    public boolean canActivate(ServerPlayerEntity player, AbilitySlot slot) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        CooldownSystem cds = CooldownSystem.get(server);
        if (slot == AbilitySlot.PRIMARY) {
            return cds.checkReady(player, CD_SWAP, "Trident Swap");
        }
        if (slot == AbilitySlot.SECONDARY) {
            if (!cds.checkReady(player, CD_TSUNAMI, "Tsunami")) return false;
            if (!hasNearbyWater(player)) {
                player.sendMessage(Text.literal("Tsunami requires water nearby!").formatted(Formatting.RED), true);
                return false;
            }
            return true;
        }
        return false;
    }

    @Override
    public void activate(ServerPlayerEntity player, AbilitySlot slot) {
        if (slot == AbilitySlot.PRIMARY) {
            toggleTridentMode(player);
        } else if (slot == AbilitySlot.SECONDARY) {
            launchTsunami(player);
        }
    }

    private void toggleTridentMode(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return;
        ItemStack trident = ensureTrident(player);
        if (trident.isEmpty()) {
            if (hasInFlightTrident(player)) {
                player.sendMessage(Text.literal("Trident of Poseidon is still in flight!").formatted(Formatting.YELLOW), true);
            } else {
                player.sendMessage(Text.literal("Inventory full — could not issue Trident of Poseidon.").formatted(Formatting.YELLOW), true);
            }
            return;
        }
        boolean riptide = !ItemMarkerUtil.hasFlag(trident, KEY_RIPTIDE);
        ItemMarkerUtil.setFlag(trident, KEY_RIPTIDE, riptide);
        applyTridentEnchants(player, trident, riptide);
        CooldownSystem.get(server).set(player.getUuid(), CD_SWAP, YPConfig.get().powers.poseidon.tridentSwapCooldownTicks);
        if (player.getEntityWorld() instanceof ServerWorld world) {
            VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.ITEM_TRIDENT_RETURN, SoundCategory.PLAYERS, 0.9f, riptide ? 1.3f : 0.9f);
        }
        player.sendMessage(Text.literal("Trident Mode: " + (riptide ? "Riptide III" : "Loyalty III + Channeling"))
                .formatted(Formatting.AQUA), true);
    }

    private void launchTsunami(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        PowerConfigs.Poseidon cfg = YPConfig.get().powers.poseidon;
        activeWaves.add(new ActiveTsunami(
                player.getUuid(), world, player.getEntityPos(),
                cfg.tsunamiWaveRadius, cfg.tsunamiWaveDurationTicks, cfg.tsunamiDamage, cfg.tsunamiStunTicks
        ));
        CooldownSystem.get(world.getServer()).set(player.getUuid(), CD_TSUNAMI, cfg.tsunamiCooldownTicks);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, cfg.tsunamiBuffTicks, cfg.tsunamiBuffRegenerationAmplifier, false, true));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, cfg.tsunamiBuffTicks, 1, false, true));
        VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.PLAYERS, 0.9f, 1.2f);
        player.sendMessage(Text.literal("TSUNAMI UNLEASHED!").formatted(Formatting.AQUA, Formatting.BOLD), true);
    }
}
