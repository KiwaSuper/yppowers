package com.yppowers.power.teleportgambit;

import com.yppowers.config.PowerConfigs;
import com.yppowers.config.YPConfig;
import com.yppowers.core.AbilitySlot;
import com.yppowers.core.AbilitySpec;
import com.yppowers.core.Power;
import com.yppowers.core.PowerId;
import com.yppowers.network.YPNetworking;
import com.yppowers.progression.RitualSystem;
import com.yppowers.system.CombatUtil;
import com.yppowers.system.CooldownSystem;
import com.yppowers.system.TempBlockSystem;
import com.yppowers.system.TestModeSystem;
import com.yppowers.system.VfxSystem;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.BlockItem;
import net.minecraft.item.FluidModificationItem;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.Structure;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Teleport Gambit: short-lived forward End Portal Gateway (G) and Pocket Domain Expansion (H). */
public final class TeleportGambitPower extends Power {
    private static final String CD_GATEWAY = "teleport_gambit_gateway";
    private static final String CD_RANDOM_PORTAL = "teleport_gambit_random_portal";
    private static final String CD_STRUCTURE_SEARCH = "teleport_gambit_structure_search";
    private static final int SEARCH_FAILURE_COOLDOWN_TICKS = 20 * 30;

    private record ActiveGateway(ServerWorld world, BlockPos pos, Vec3d lookDir, int expiresAtTick) {}

    private final Map<UUID, ActiveGateway> activeGateways = new HashMap<>();
    private final DomainManager domainManager = new DomainManager();
    private final RandomPortalManager randomPortalManager = new RandomPortalManager();

    public TeleportGambitPower() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient() || !(player instanceof ServerPlayerEntity sp) || world.getServer() == null) {
                return ActionResult.PASS;
            }
            if (!world.getRegistryKey().equals(DomainManager.DOMAIN_KEY)) return ActionResult.PASS;
            if (isBlockOrFluidPlacement(sp.getStackInHand(hand))) {
                sp.sendMessage(Text.literal("Block and fluid placement is disabled inside the Pocket Domain.")
                        .formatted(Formatting.RED), true);
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (world.isClient() || !(player instanceof ServerPlayerEntity sp) || world.getServer() == null) {
                return ActionResult.PASS;
            }
            if (!world.getRegistryKey().equals(DomainManager.DOMAIN_KEY)) return ActionResult.PASS;
            if (isBlockOrFluidPlacement(sp.getStackInHand(hand))) {
                sp.sendMessage(Text.literal("Block and fluid placement is disabled inside the Pocket Domain.")
                        .formatted(Formatting.RED), true);
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });
    }

    private static boolean isBlockOrFluidPlacement(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.getItem() instanceof BlockItem || stack.getItem() instanceof FluidModificationItem;
    }

    @Override
    public PowerId id() {
        return PowerId.GAMBIT;
    }

    @Override
    public boolean hasActiveAwakening() {
        return true;
    }

    @Override
    public void onAwakeningActivate(ServerPlayerEntity player) {
        YPNetworking.sendOpenStructureScreen(player);
    }

    public void teleportToStructure(ServerPlayerEntity player, String requestedStructureId) {
        if (player == null || !(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        var dim = world.getRegistryKey();
        if (dim.equals(DomainManager.DOMAIN_KEY) || dim.equals(com.yppowers.power.timewarper.TimeDomainManager.TIME_DOMAIN_KEY)) {
            player.sendMessage(Text.literal("Structure Warp cannot be used inside a pocket dimension.").formatted(Formatting.RED), true);
            return;
        }
        MinecraftServer server = world.getServer();
        if (com.yppowers.system.EnergySystem.get(server).isBleeding(player.getUuid())) return;
        CooldownSystem cds = CooldownSystem.get(server);
        if (!TestModeSystem.isEnabled(player.getUuid())) {
            if (!cds.checkReady(player, awakeningCooldownKey(), "Structure Teleport")) return;
            if (!cds.checkReady(player, CD_STRUCTURE_SEARCH, "Structure Search")) return;
        }
        Identifier id = Identifier.tryParse(requestedStructureId == null ? "" : requestedStructureId.trim());
        if (id == null) {
            player.sendMessage(Text.literal("Invalid structure ID.").formatted(Formatting.RED), true);
            return;
        }
        var reg = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        var entryOpt = reg.getOptional(net.minecraft.registry.RegistryKey.of(RegistryKeys.STRUCTURE, id));
        if (entryOpt.isEmpty()) {
            player.sendMessage(Text.literal("Unknown structure: " + id).formatted(Formatting.RED), true);
            return;
        }
        if (world.getChunkManager().getStructurePlacementCalculator().getPlacements(entryOpt.get()).isEmpty()) {
            applySearchFailureCooldown(cds, player);
            player.sendMessage(Text.literal("That structure cannot generate in this dimension.").formatted(Formatting.RED), true);
            return;
        }
        cds.set(player.getUuid(), CD_STRUCTURE_SEARCH, YPConfig.get().awakenings.gambitStructureSearchCooldownTicks);
        var found = world.getChunkManager().getChunkGenerator().locateStructure(
                world, RegistryEntryList.of(entryOpt.get()), player.getBlockPos(),
                YPConfig.get().awakenings.gambitStructureSearchChunks, false);
        if (found == null) {
            applySearchFailureCooldown(cds, player);
            player.sendMessage(Text.literal("No " + id.getPath() + " found in this dimension.").formatted(Formatting.YELLOW), true);
            return;
        }
        BlockPos foundPos = found.getFirst();
        if (!world.getWorldBorder().contains(foundPos)) {
            applySearchFailureCooldown(cds, player);
            player.sendMessage(Text.literal("No " + id.getPath() + " inside the world border.").formatted(Formatting.YELLOW), true);
            return;
        }
        BlockPos dest = safeStructureArrival(world, foundPos.getX(), foundPos.getZ(), id.getPath());
        if (dest == null || !world.getWorldBorder().contains(dest)) {
            applySearchFailureCooldown(cds, player);
            player.sendMessage(Text.literal("No safe landing near " + id.getPath() + ".").formatted(Formatting.YELLOW), true);
            return;
        }
        player.stopRiding();
        player.fallDistance = 0.0f;
        player.requestTeleport(dest.getX() + 0.5, dest.getY(), dest.getZ() + 0.5);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 80, 0));
        if (!TestModeSystem.isEnabled(player.getUuid())) {
            cds.setPersistent(player.getUuid(), awakeningCooldownKey(), YPConfig.get().awakenings.gambitStructureCooldownSeconds * 20);
        }
        VfxSystem.shockwave(world, ParticleTypes.PORTAL, ParticleTypes.END_ROD, Vec3d.ofCenter(dest), 4.0, 32);
        VfxSystem.playSound(world, Vec3d.ofCenter(dest), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.3f, 0.9f);
        player.sendMessage(Text.literal("Warped to " + id.getPath() + "!").formatted(Formatting.AQUA, Formatting.BOLD), true);
    }

    private static void applySearchFailureCooldown(CooldownSystem cds, ServerPlayerEntity player) {
        if (TestModeSystem.isEnabled(player.getUuid())) return;
        int ticks = Math.max(YPConfig.get().awakenings.gambitStructureSearchCooldownTicks, SEARCH_FAILURE_COOLDOWN_TICKS);
        cds.set(player.getUuid(), CD_STRUCTURE_SEARCH, ticks);
    }

    private static boolean isOceanStructure(String path) {
        return path != null && (path.contains("monument") || path.contains("ocean_ruin")
                || path.contains("shipwreck") || path.contains("buried_treasure"));
    }

    private static BlockPos safeStructureArrival(ServerWorld world, int x, int z, String structurePath) {
        BlockPos dry = RandomPortalManager.safeArrival(world, x, z);
        if (dry != null) return dry;
        if (!isOceanStructure(structurePath) || world.getRegistryKey() == World.NETHER) return null;
        world.getChunk(x >> 4, z >> 4);
        int topY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
        int minY = Math.max(world.getBottomY() + 1, topY - 64);
        for (int y = Math.min(world.getTopYInclusive() - 2, topY + 4); y >= minY; y--) {
            BlockPos feet = new BlockPos(x, y, z);
            BlockPos head = feet.up();
            BlockPos below = feet.down();
            BlockState atFeet = world.getBlockState(feet);
            BlockState atHead = world.getBlockState(head);
            if (atFeet.isAir() && atHead.isAir()
                    && atFeet.getFluidState().isEmpty() && atHead.getFluidState().isEmpty()
                    && world.getBlockState(below).getFluidState().isIn(FluidTags.WATER)) {
                return feet;
            }
        }
        return null;
    }

    @Override
    public List<AbilitySpec> hudAbilities(ServerPlayerEntity player) {
        return List.of(
                AbilitySpec.active(AbilitySlot.PRIMARY, "Gateway", CD_GATEWAY),
                AbilitySpec.active(AbilitySlot.SECONDARY, "Pocket Domain", DomainManager.CD_DOMAIN),
                AbilitySpec.active(AbilitySlot.ULTIMATE, "Random Portal", CD_RANDOM_PORTAL)
        );
    }

    @Override
    public String hudStatusChip(ServerPlayerEntity player) {
        if (domainManager.isInDomainSession(player.getUuid())) return "IN DOMAIN";
        if (domainManager.isCharging(player.getUuid())) return "Charging Domain...";
        return activeGateways.containsKey(player.getUuid()) ? "Gateway Open" : "";
    }

    @Override
    public boolean supportsSlot(ServerPlayerEntity player, AbilitySlot slot) {
        return slot == AbilitySlot.PRIMARY || slot == AbilitySlot.SECONDARY || slot == AbilitySlot.ULTIMATE;
    }

    @Override
    public boolean canActivate(ServerPlayerEntity player, AbilitySlot slot) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        CooldownSystem cds = CooldownSystem.get(server);
        if (slot == AbilitySlot.PRIMARY) {
            if (!cds.checkReady(player, CD_GATEWAY, "Gateway")) return false;
            return canOpenGateway(player);
        }
        if (slot == AbilitySlot.SECONDARY) {
            if (domainManager.isBusy(player.getUuid())) {
                player.sendMessage(Text.literal("Domain is already active or charging.").formatted(Formatting.YELLOW), true);
                return false;
            }
            if (!domainManager.canBeginCharge(player)) return false;
            return cds.checkReady(player, DomainManager.CD_DOMAIN, "Pocket Domain");
        }
        if (slot == AbilitySlot.ULTIMATE) {
            var dim = player.getEntityWorld().getRegistryKey();
            if (dim.equals(DomainManager.DOMAIN_KEY) || dim.equals(com.yppowers.power.timewarper.TimeDomainManager.TIME_DOMAIN_KEY)) {
                player.sendMessage(Text.literal("Random Portal cannot be opened inside a pocket dimension.").formatted(Formatting.RED), true);
                return false;
            }
            return cds.checkReady(player, CD_RANDOM_PORTAL, "Random Portal");
        }
        return false;
    }

    @Override
    public void activate(ServerPlayerEntity player, AbilitySlot slot) {
        if (slot == AbilitySlot.PRIMARY) openGateway(player);
        else if (slot == AbilitySlot.SECONDARY) domainManager.beginCharge(player);
        else if (slot == AbilitySlot.ULTIMATE) spawnRandomPortal(player);
    }

    private void spawnRandomPortal(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        Vec3d pos = player.getEntityPos().add(CombatUtil.safeLook(player).multiply(2.5));
        randomPortalManager.spawnPortal(player, pos, 200);
        CooldownSystem.get(world.getServer()).set(player.getUuid(), CD_RANDOM_PORTAL, 240);
        player.sendMessage(Text.literal("Opened a Random Gambit Portal!").formatted(Formatting.AQUA), true);
    }

    private static BlockPos resolveGatewayPos(ServerPlayerEntity player, ServerWorld world) {
        Vec3d look = CombatUtil.safeLook(player);
        return BlockPos.ofFloored(player.getEntityPos().add(look.x * 2.0, 0.0, look.z * 2.0));
    }

    private static boolean canOpenGateway(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world)) return false;
        BlockPos portalPos = resolveGatewayPos(player, world);
        if (!world.getBlockState(portalPos).isAir()
                || !com.yppowers.power.timewarper.TimeDomainManager.mayModifyBlock(world, portalPos)
                || TempBlockSystem.isProtectedBlock(world, portalPos, world.getBlockState(portalPos))) {
            player.sendMessage(Text.literal("Cannot place Gateway here!").formatted(Formatting.RED), true);
            return false;
        }
        return true;
    }

    private void openGateway(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        PowerConfigs.TeleportGambit cfg = YPConfig.get().powers.teleportGambit;
        Vec3d look = CombatUtil.safeLook(player);
        BlockPos portalPos = resolveGatewayPos(player, world);

        if (!TempBlockSystem.setTemporary(world, portalPos, Blocks.END_PORTAL.getDefaultState(),
                cfg.gatewayDurationTicks, "gambit_gateway", true, null)) {
            player.sendMessage(Text.literal("Cannot place Gateway here!").formatted(Formatting.RED), true);
            return;
        }

        activeGateways.put(player.getUuid(), new ActiveGateway(
                world, portalPos.toImmutable(), look, world.getServer().getTicks() + cfg.gatewayDurationTicks));
        CooldownSystem.get(world.getServer()).set(player.getUuid(), CD_GATEWAY, cfg.gatewayCooldownTicks);
        VfxSystem.ring(world, ParticleTypes.PORTAL, Vec3d.ofCenter(portalPos), 1.4, 20, 0.1);
        VfxSystem.playSound(world, Vec3d.ofCenter(portalPos), SoundEvents.BLOCK_END_PORTAL_FRAME_FILL, SoundCategory.PLAYERS, 1.0f, 1.2f);
    }

    @Override
    public void onPlayerTick(ServerPlayerEntity player) {
        ActiveGateway gw = activeGateways.get(player.getUuid());
        if (gw == null || player.getEntityWorld().getServer() == null) return;
        if (player.getEntityWorld().getServer().getTicks() >= gw.expiresAtTick()) {
            activeGateways.remove(player.getUuid());
            return;
        }
        if (player.getEntityWorld() == gw.world() && player.getBlockPos().isWithinDistance(gw.pos(), 1.35)) {
            activeGateways.remove(player.getUuid());
            TempBlockSystem.restoreNow(gw.world(), gw.pos());
            RitualSystem.recordDangerEscape(player);
            teleportThroughGateway(player, gw.world(), gw.lookDir());
        }
    }

    private static void teleportThroughGateway(ServerPlayerEntity player, ServerWorld world, Vec3d look) {
        double dist = 25.0 + world.random.nextDouble() * 25.0; // 25–50 blocks forward
        Vec3d horiz = new Vec3d(look.x, 0.0, look.z);
        horiz = horiz.lengthSquared() < 1.0e-4 ? new Vec3d(0, 0, 1) : horiz.normalize();
        var border = world.getWorldBorder();
        double rawX = Math.max(border.getBoundWest() + 4, Math.min(border.getBoundEast() - 4, player.getX() + horiz.x * dist));
        double rawZ = Math.max(border.getBoundNorth() + 4, Math.min(border.getBoundSouth() - 4, player.getZ() + horiz.z * dist));
        BlockPos dest = BlockPos.ofFloored(rawX, player.getY(), rawZ);
        BlockPos safe = findSafeLanding(world, dest);
        if (safe == null) {
            player.sendMessage(Text.literal("Gateway destination blocked — no safe ground.").formatted(Formatting.YELLOW), true);
            return;
        }

        player.requestTeleport(safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 60, 0));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 40, 1));
        VfxSystem.burst(world, ParticleTypes.PORTAL, Vec3d.ofCenter(safe), 30, 0.6, 0.15);
        VfxSystem.playSound(world, Vec3d.ofCenter(safe), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.0f);
    }

    private static BlockPos findSafeLanding(ServerWorld world, BlockPos approx) {
        int maxY = world.getRegistryKey() == net.minecraft.world.World.NETHER ? 118 : world.getTopYInclusive() - 3;
        int startY = Math.max(world.getBottomY() + 2, Math.min(maxY, approx.getY()));
        for (int dy = 0; dy <= 24; dy++) {
            int upY = Math.min(maxY, startY + dy);
            BlockPos up = new BlockPos(approx.getX(), upY, approx.getZ());
            if (RandomPortalManager.isSolidDryStand(world, up)) return up;
            int downY = Math.max(world.getBottomY() + 1, startY - dy);
            BlockPos down = new BlockPos(approx.getX(), downY, approx.getZ());
            if (RandomPortalManager.isSolidDryStand(world, down)) return down;
        }
        return null;
    }

    @Override
    public void onServerTick(MinecraftServer server) {
        if (com.yppowers.system.GraceSystem.isActive(server) && !activeGateways.isEmpty()) {
            for (ActiveGateway gw : activeGateways.values()) {
                TempBlockSystem.restoreNow(gw.world(), gw.pos());
            }
            activeGateways.clear();
        }
        domainManager.serverTick(server);
        randomPortalManager.serverTick(server);
    }

    @Override
    public void onAnyPlayerJoin(ServerPlayerEntity player) {
        domainManager.onAnyPlayerJoin(player);
    }

    @Override
    public void onAnyPlayerDeath(ServerPlayerEntity player) {
        domainManager.onAnyPlayerDeath(player);
    }

    @Override
    public void onAnyPlayerRespawn(ServerPlayerEntity newPlayer, ServerPlayerEntity oldPlayer) {
        domainManager.onAnyPlayerRespawn(newPlayer);
    }

    @Override
    public void onGrimoireSuspend(ServerPlayerEntity player) {
        onDisconnect(player);
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server != null) domainManager.cancelOwnerSession(server, player.getUuid());
    }

    @Override
    public void onDisconnect(ServerPlayerEntity player) {
        ActiveGateway gw = activeGateways.remove(player.getUuid());
        if (gw != null) TempBlockSystem.restoreNow(gw.world(), gw.pos());
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server != null) domainManager.cancelOwnerSession(server, player.getUuid());
    }

    @Override
    public void onRemove(ServerPlayerEntity player) {
        activeGateways.remove(player.getUuid());
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server != null) domainManager.cancelOwnerSession(server, player.getUuid());
    }

    @Override
    public void onServerStopping(MinecraftServer server) {
        domainManager.shutdown(server);
        randomPortalManager.clearAll();
        activeGateways.clear();
    }

    @Override
    public void onServerStopped(MinecraftServer server) {
        domainManager.shutdown(server);
        randomPortalManager.clearAll();
        activeGateways.clear();
    }
}
