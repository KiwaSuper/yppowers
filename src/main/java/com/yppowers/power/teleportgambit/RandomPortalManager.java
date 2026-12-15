package com.yppowers.power.teleportgambit;

import com.yppowers.system.VfxSystem;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Clean particle-only Random Portal manager for Teleport Gambit.
 * Never places real Beacon blocks (preventing Beacon duplication exploits).
 */
public final class RandomPortalManager {
    private static final class ActivePortal {
        final UUID ownerId;
        final ServerWorld world;
        final Vec3d center;
        int ticksRemaining;
        long lastAttemptTick = -1000L;

        ActivePortal(UUID ownerId, ServerWorld world, Vec3d center, int ticksRemaining) {
            this.ownerId = ownerId;
            this.world = world;
            this.center = center;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private final List<ActivePortal> portals = new ArrayList<>();

    public void spawnPortal(ServerPlayerEntity owner, Vec3d center, int durationTicks) {
        if (owner == null || !(owner.getEntityWorld() instanceof ServerWorld world)) return;
        portals.add(new ActivePortal(owner.getUuid(), world, center, Math.max(40, durationTicks)));
        VfxSystem.ring(world, ParticleTypes.PORTAL, center.add(0, 0.3, 0), 1.6, 24, 0.12);
        VfxSystem.playSound(world, center, SoundEvents.BLOCK_PORTAL_TRIGGER, SoundCategory.PLAYERS, 0.9f, 1.3f);
    }

    public void serverTick(MinecraftServer server) {
        if (portals.isEmpty() || server == null) return;
        if (com.yppowers.system.GraceSystem.isActive(server)) {
            portals.clear();
            return;
        }
        Iterator<ActivePortal> it = portals.iterator();
        while (it.hasNext()) {
            ActivePortal p = it.next();
            p.ticksRemaining--;
            if (p.ticksRemaining <= 0) {
                it.remove();
                continue;
            }
            if (p.ticksRemaining % 4 == 0) {
                VfxSystem.ring(p.world, ParticleTypes.PORTAL, p.center.add(0, 0.4, 0), 1.4, 14, 0.08);
                VfxSystem.burst(p.world, ParticleTypes.END_ROD, p.center.add(0, 1.0, 0), 2, 0.3, 0.03);
            }
            for (ServerPlayerEntity player : p.world.getPlayers()) {
                if (player.isSpectator() || !player.isAlive() || player.isCreative()) continue;
                if (player.getEntityPos().squaredDistanceTo(p.center) <= 2.25) {
                    if (server.getTicks() - p.lastAttemptTick < 10) break;
                    p.lastAttemptTick = server.getTicks();
                    if (teleportRandomly(player, p.world)) {
                        it.remove();
                    }
                    break;
                }
            }
        }
    }

    public static boolean teleportRandomly(ServerPlayerEntity player, ServerWorld world) {
        var dim = world.getRegistryKey();
        if (dim.equals(DomainManager.DOMAIN_KEY) || dim.equals(com.yppowers.power.timewarper.TimeDomainManager.TIME_DOMAIN_KEY)) {
            return false;
        }
        BlockPos target = null;
        var border = world.getWorldBorder();
        for (int attempt = 0; attempt < 8 && target == null; attempt++) {
            double angle = world.random.nextDouble() * Math.PI * 2.0;
            double dist = 80.0 + world.random.nextDouble() * 320.0;
            int tx = (int) Math.round(Math.max(border.getBoundWest() + 8, Math.min(border.getBoundEast() - 8, player.getX() + Math.cos(angle) * dist)));
            int tz = (int) Math.round(Math.max(border.getBoundNorth() + 8, Math.min(border.getBoundSouth() - 8, player.getZ() + Math.sin(angle) * dist)));
            target = safeArrival(world, tx, tz);
        }
        if (target == null) {
            player.sendMessage(Text.literal("Portal fizzled — no safe solid ground found!").formatted(Formatting.YELLOW), true);
            return false;
        }
        player.stopRiding();
        player.fallDistance = 0.0f;
        player.setVelocity(Vec3d.ZERO);
        ((com.yppowers.mixin.EntityVelocityAccessor) player).invokeYppowersScheduleVelocityUpdate();
        player.requestTeleport(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 80, 0));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 40, 1));
        VfxSystem.burst(world, ParticleTypes.PORTAL, Vec3d.ofCenter(target), 32, 0.7, 0.15);
        VfxSystem.playSound(world, Vec3d.ofCenter(target), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.1f, 1.0f);
        player.sendMessage(Text.literal("Warped through a Random Gambit Portal!").formatted(Formatting.AQUA), true);
        return true;
    }

    /** Nether-roof-safe, solid-non-fluid landing finder shared with Structure Teleport. */
    public static BlockPos safeArrival(ServerWorld world, int x, int z) {
        world.getChunk(x >> 4, z >> 4);
        if (world.getRegistryKey() == World.NETHER) {
            for (int y = 118; y >= 32; y--) {
                BlockPos feet = new BlockPos(x, y, z);
                if (isSolidDryStand(world, feet)) return feet;
            }
            return null;
        }
        int topY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (topY <= world.getBottomY() + 1) return null; // avoid End void drop
        BlockPos feet = new BlockPos(x, topY, z);
        return isSolidDryStand(world, feet) ? feet : (isSolidDryStand(world, feet.up()) ? feet.up() : null);
    }

    public static boolean isSolidDryStand(ServerWorld world, BlockPos feet) {
        var floor = world.getBlockState(feet.down());
        var atFeet = world.getBlockState(feet);
        var atHead = world.getBlockState(feet.up());
        return floor.isSolidBlock(world, feet.down())
                && floor.getFluidState().isEmpty()
                && !floor.isOf(net.minecraft.block.Blocks.MAGMA_BLOCK)
                && atFeet.getCollisionShape(world, feet).isEmpty() && atFeet.getFluidState().isEmpty()
                && atHead.getCollisionShape(world, feet.up()).isEmpty() && atHead.getFluidState().isEmpty();
    }

    public void clearAll() {
        portals.clear();
    }
}
