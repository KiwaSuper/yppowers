package com.yppowers.power.timewarper;

import com.yppowers.YPPowersMod;
import com.yppowers.config.YPConfig;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.PowerId;
import com.yppowers.power.teleportgambit.DomainManager;
import com.yppowers.system.CooldownSystem;
import com.yppowers.system.TestModeSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Set;
import java.util.UUID;

/**
 * Clean manager for Time Warper's private dimension ({@code yppowers:time_domain}).
 * Each Time Warper receives a dedicated isolated platform slot with persisted return coordinates.
 */
public final class TimeDomainManager {
    public static final RegistryKey<World> TIME_DOMAIN_KEY = RegistryKey.of(
            RegistryKeys.WORLD, Identifier.of(YPPowersMod.MOD_ID, "time_domain"));
    public static final String CD_TIME_DOMAIN = "awakening:time_warper";
    private static final int PLATFORM_Y = 64;
    private static final int PLATFORM_RADIUS = 12;

    private TimeDomainManager() {}

    public static boolean isInTimeDomain(ServerPlayerEntity player) {
        return player != null && player.getEntityWorld().getRegistryKey().equals(TIME_DOMAIN_KEY);
    }

    /** Protects both {@code yppowers:time_domain} foundation and {@code yppowers:tg_domain} Pocket Domain arena. */
    public static boolean mayModifyBlock(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) return false;
        if (!world.getWorldBorder().contains(pos)) return false;
        if (pos.getY() < world.getBottomY() || pos.getY() > world.getTopYInclusive()) return false;
        if (world.getRegistryKey().equals(DomainManager.DOMAIN_KEY)) {
            return false; // Protect entire Pocket Domain arena from griefing or resource farming
        }
        if (world.getRegistryKey().equals(TIME_DOMAIN_KEY)) {
            if (pos.getY() <= PLATFORM_Y) return false;
        }
        BlockState state = world.getBlockState(pos);
        return !state.isOf(Blocks.BEDROCK) && !state.isOf(Blocks.END_PORTAL) && !state.isOf(Blocks.END_PORTAL_FRAME);
    }

    public static void toggleDomain(ServerPlayerEntity player) {
        if (player == null || !(player.getEntityWorld() instanceof ServerWorld currentWorld)) return;
        MinecraftServer server = currentWorld.getServer();
        if (server == null) return;

        // Cross-domain guard: never jump directly between Gambit Pocket Domain and Time Domain
        if (currentWorld.getRegistryKey().equals(DomainManager.DOMAIN_KEY)) {
            player.sendMessage(Text.literal("Cannot open Time Domain inside Teleport Gambit's Pocket Domain.")
                    .formatted(Formatting.RED), true);
            return;
        }

        if (isInTimeDomain(player)) {
            exitDomain(player, server);
            return;
        }

        CooldownSystem cds = CooldownSystem.get(server);
        if (!TestModeSystem.isEnabled(player.getUuid()) && !cds.checkReady(player, CD_TIME_DOMAIN, "Time Domain")) {
            return;
        }

        ServerWorld domainWorld = server.getWorld(TIME_DOMAIN_KEY);
        if (domainWorld == null) {
            player.sendMessage(Text.literal("Time Domain dimension is unavailable.").formatted(Formatting.RED), true);
            return;
        }

        saveReturnPoint(server, player);
        BlockPos platformCenter = platformCenterFor(player.getUuid());
        ensurePlatform(domainWorld, platformCenter);

        VfxSystem.burst(currentWorld, ParticleTypes.REVERSE_PORTAL, player.getEntityPos().add(0, 1.0, 0), 28, 0.7, 0.12);
        player.teleport(domainWorld, platformCenter.getX() + 0.5, PLATFORM_Y + 1.0, platformCenter.getZ() + 0.5,
                Set.of(), player.getYaw(), player.getPitch(), true);
        VfxSystem.shockwave(domainWorld, ParticleTypes.PORTAL, ParticleTypes.END_ROD,
                Vec3d.ofCenter(platformCenter.up()), 4.5, 28);
        VfxSystem.playSound(domainWorld, Vec3d.ofCenter(platformCenter.up()),
                SoundEvents.BLOCK_END_PORTAL_SPAWN, SoundCategory.PLAYERS, 1.0f, 1.3f);

        int cdTicks = YPConfig.get().awakenings.timeDomainCooldownSeconds * 20;
        if (!TestModeSystem.isEnabled(player.getUuid())) {
            cds.setPersistent(player.getUuid(), CD_TIME_DOMAIN, cdTicks);
        }
        player.sendMessage(Text.literal("Entered your private Time Domain.").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), true);
    }

    public static void exitDomain(ServerPlayerEntity player, MinecraftServer server) {
        if (player == null || server == null) return;
        PlayerDataStore store = PlayerDataStore.get(server);
        NbtCompound nbt = store.getPowerNbt(player.getUuid(), PowerId.TIME_WARPER);
        ServerWorld dest = server.getOverworld();
        double rx = dest.getSpawnPoint().getPos().getX() + 0.5;
        double ry = dest.getSpawnPoint().getPos().getY() + 1.0;
        double rz = dest.getSpawnPoint().getPos().getZ() + 0.5;

        if (nbt.contains("TD_RetDim")) {
            Identifier dimId = Identifier.tryParse(nbt.getString("TD_RetDim", ""));
            if (dimId != null) {
                ServerWorld saved = server.getWorld(RegistryKey.of(RegistryKeys.WORLD, dimId));
                if (saved != null && !saved.getRegistryKey().equals(TIME_DOMAIN_KEY)
                        && !saved.getRegistryKey().equals(DomainManager.DOMAIN_KEY)) {
                    dest = saved;
                    rx = nbt.getDouble("TD_RetX", rx);
                    ry = nbt.getDouble("TD_RetY", ry);
                    rz = nbt.getDouble("TD_RetZ", rz);
                }
            }
        }

        player.teleport(dest, rx, ry, rz, Set.of(), player.getYaw(), player.getPitch(), true);
        VfxSystem.burst(dest, ParticleTypes.PORTAL, player.getEntityPos().add(0, 1.0, 0), 24, 0.6, 0.1);
        VfxSystem.playSound(dest, player.getEntityPos(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.0f);
        player.sendMessage(Text.literal("Returned from Time Domain.").formatted(Formatting.LIGHT_PURPLE), true);
    }

    public static BlockPos platformCenterFor(UUID playerId) {
        int slot = Math.floorMod(playerId.hashCode(), 4096);
        int gx = (slot % 64) * 256;
        int gz = (slot / 64) * 256;
        return new BlockPos(gx, PLATFORM_Y, gz);
    }

    private static void ensurePlatform(ServerWorld world, BlockPos center) {
        // Only construct platform on first visit so player chests/builds on y > PLATFORM_Y are never overwritten!
        if (world.getBlockState(center.down()).isOf(Blocks.BEDROCK)) {
            return;
        }
        for (int dx = -PLATFORM_RADIUS; dx <= PLATFORM_RADIUS; dx++) {
            for (int dz = -PLATFORM_RADIUS; dz <= PLATFORM_RADIUS; dz++) {
                boolean rim = Math.abs(dx) == PLATFORM_RADIUS || Math.abs(dz) == PLATFORM_RADIUS;
                BlockState floor = rim ? Blocks.AMETHYST_BLOCK.getDefaultState() : Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState();
                world.setBlockState(center.add(dx, -1, dz), Blocks.BEDROCK.getDefaultState(), 2);
                world.setBlockState(center.add(dx, 0, dz), floor, 2);
                for (int dy = 1; dy <= 4; dy++) {
                    BlockPos air = center.add(dx, dy, dz);
                    if (!world.getBlockState(air).isAir()) {
                        world.setBlockState(air, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }
    }

    private static void saveReturnPoint(MinecraftServer server, ServerPlayerEntity player) {
        PlayerDataStore store = PlayerDataStore.get(server);
        NbtCompound nbt = store.getPowerNbt(player.getUuid(), PowerId.TIME_WARPER);
        nbt.putString("TD_RetDim", player.getEntityWorld().getRegistryKey().getValue().toString());
        nbt.putDouble("TD_RetX", player.getX());
        nbt.putDouble("TD_RetY", player.getY());
        nbt.putDouble("TD_RetZ", player.getZ());
        store.markDirty();
    }
}
