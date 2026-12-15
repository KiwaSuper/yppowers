package com.yppowers.power.teleportgambit;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Builds and maintains the floating arena platform inside {@code yppowers:tg_domain}. */
final class DomainPlatformBuilder {
    static final int FLOOR_Y = 64;
    static final int ARENA_RADIUS = 42;

    private DomainPlatformBuilder() {}

    static void ensureArenaBuilt(ServerWorld domainWorld) {
        ensureArenaBuilt(domainWorld, 0, 0);
    }

    static void ensureArenaBuilt(ServerWorld domainWorld, int centerX, int centerZ) {
        if (domainWorld == null) return;
        int rSq = ARENA_RADIUS * ARENA_RADIUS;
        int innerSq = (ARENA_RADIUS - 2) * (ARENA_RADIUS - 2);
        var obsidian = Blocks.OBSIDIAN.getDefaultState();
        var cryingObsidian = Blocks.CRYING_OBSIDIAN.getDefaultState();
        var quartz = Blocks.QUARTZ_BLOCK.getDefaultState();
        var deepslateTiles = Blocks.DEEPSLATE_TILES.getDefaultState();
        var bedrock = Blocks.BEDROCK.getDefaultState();
        var air = Blocks.AIR.getDefaultState();
        for (int dx = -ARENA_RADIUS; dx <= ARENA_RADIUS; dx++) {
            for (int dz = -ARENA_RADIUS; dz <= ARENA_RADIUS; dz++) {
                int dSq = dx * dx + dz * dz;
                if (dSq > rSq) continue;
                BlockPos floor = new BlockPos(centerX + dx, FLOOR_Y, centerZ + dz);
                if (dSq >= innerSq) {
                    if (domainWorld.getBlockState(floor) != obsidian) {
                        domainWorld.setBlockState(floor, obsidian, 2);
                    }
                    BlockPos rim = floor.up();
                    if (domainWorld.getBlockState(rim) != cryingObsidian) {
                        domainWorld.setBlockState(rim, cryingObsidian, 2);
                    }
                } else {
                    var desired = ((dx == 0 && dz == 0) || (Math.abs(dx) % 8 == 0 && Math.abs(dz) % 8 == 0))
                            ? quartz : deepslateTiles;
                    if (domainWorld.getBlockState(floor) != desired) {
                        domainWorld.setBlockState(floor, desired, 2);
                    }
                    for (int y = 1; y <= 12; y++) {
                        BlockPos interior = floor.up(y);
                        if (!domainWorld.getBlockState(interior).isAir()) {
                            domainWorld.setBlockState(interior, air, 3);
                        }
                    }
                }
                BlockPos base = floor.down();
                if (domainWorld.getBlockState(base) != bedrock) {
                    domainWorld.setBlockState(base, bedrock, 2);
                }
            }
        }
    }
}
