package com.yppowers.power.shadowarcher;

import com.yppowers.config.PowerConfigs;
import com.yppowers.config.YPConfig;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.PowerId;
import com.yppowers.mixin.EntityVelocityAccessor;
import com.yppowers.mixin.PersistentProjectileDamageAccessor;
import com.yppowers.mixin.PersistentProjectilePierceInvoker;
import com.yppowers.system.CombatUtil;
import com.yppowers.system.EnergySystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Manages Shadow Archer's unlockable special arrows, Split Shot, Homing, TNT, Lightning, Ice Prison, and Railshot. */
final class SpecialArrowHandler {
    private static final String NBT_ARROWS = "UnlockedArrows";
    private static final String TAG_PREFIX = "yppowers_arrow_";
    private static final String TAG_CHILD = "yppowers_arrow_child";

    private static final class RailshotCharge {
        int stacks;
        int decayTicks;
    }

    private final Map<UUID, ArrowType> selectedArrow = new HashMap<>();
    private final Map<UUID, Boolean> specialArrowsEnabled = new HashMap<>();
    private final Map<UUID, Integer> bowModeIndex = new HashMap<>();
    private final Map<UUID, UUID> latestArrowId = new HashMap<>();
    private final Map<UUID, ServerWorld> latestArrowWorld = new HashMap<>();
    private final Map<UUID, RailshotCharge> railshotCharge = new HashMap<>();
    private final Map<UUID, ServerWorld> homingArrows = new HashMap<>();

    String cycleBowMode(ServerPlayerEntity player) {
        int next = (bowModeIndex.getOrDefault(player.getUuid(), 0) + 1) % 3;
        bowModeIndex.put(player.getUuid(), next);
        return switch (next) {
            case 1 -> "Punch II";
            case 2 -> "Flame";
            default -> "Power V";
        };
    }

    boolean isSpecialArrowsEnabled(UUID playerId) {
        return specialArrowsEnabled.getOrDefault(playerId, true);
    }

    boolean toggleSpecialArrows(ServerPlayerEntity player) {
        boolean next = !isSpecialArrowsEnabled(player.getUuid());
        specialArrowsEnabled.put(player.getUuid(), next);
        player.sendMessage(Text.literal("Special Arrows: " + (next ? "ON" : "OFF"))
                .formatted(next ? Formatting.LIGHT_PURPLE : Formatting.GRAY), true);
        return next;
    }

    boolean canSwapWithLatestArrow(ServerPlayerEntity player) {
        if (player == null) return false;
        UUID arrowId = latestArrowId.get(player.getUuid());
        ServerWorld arrowWorld = latestArrowWorld.get(player.getUuid());
        if (arrowId == null || arrowWorld == null) {
            player.sendMessage(Text.literal("No recent arrow to swap with!").formatted(Formatting.YELLOW), true);
            return false;
        }
        Entity arrow = arrowWorld.getEntity(arrowId);
        if (arrow == null || arrow.isRemoved() || arrowWorld != player.getEntityWorld()) {
            latestArrowId.remove(player.getUuid());
            latestArrowWorld.remove(player.getUuid());
            player.sendMessage(Text.literal("Latest arrow is no longer in this world.").formatted(Formatting.YELLOW), true);
            return false;
        }
        Vec3d aPos = arrow.getEntityPos();
        double halfWidth = player.getWidth() / 2.0;
        double height = player.getHeight();
        Box destBox = new Box(
                aPos.x - halfWidth, aPos.y, aPos.z - halfWidth,
                aPos.x + halfWidth, aPos.y + height, aPos.z + halfWidth);
        if (!arrowWorld.getWorldBorder().contains(destBox)
                || !arrowWorld.isBlockSpaceEmpty(player, destBox)) {
            player.sendMessage(Text.literal("Arrow Swap destination is obstructed!").formatted(Formatting.RED), true);
            return false;
        }
        return true;
    }

    boolean swapWithLatestArrow(ServerPlayerEntity player) {
        if (!canSwapWithLatestArrow(player)) return false;
        UUID arrowId = latestArrowId.get(player.getUuid());
        ServerWorld arrowWorld = latestArrowWorld.get(player.getUuid());
        Entity arrow = arrowWorld.getEntity(arrowId);
        if (arrow == null) return false;
        Vec3d pPos = player.getEntityPos();
        Vec3d aPos = arrow.getEntityPos();
        player.requestTeleport(aPos.x, aPos.y, aPos.z);
        player.fallDistance = 0.0f;
        player.setVelocity(Vec3d.ZERO);
        ((EntityVelocityAccessor) player).invokeYppowersScheduleVelocityUpdate();
        arrow.refreshPositionAndAngles(pPos.x, pPos.y, pPos.z, arrow.getYaw(), arrow.getPitch());
        arrow.setVelocity(Vec3d.ZERO);
        latestArrowId.remove(player.getUuid());
        latestArrowWorld.remove(player.getUuid());
        VfxSystem.beam(arrowWorld, ParticleTypes.PORTAL, pPos.add(0, 1.0, 0), aPos, 18);
        VfxSystem.playSound(arrowWorld, aPos, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.3f);
        return true;
    }

    ArrowType getSelected(ServerPlayerEntity player) {
        return selectedArrow.getOrDefault(player.getUuid(), ArrowType.SPLIT_SHOT);
    }

    Set<ArrowType> getUnlocked(ServerPlayerEntity player) {
        Set<ArrowType> set = EnumSet.of(ArrowType.SPLIT_SHOT);
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return set;
        NbtList list = PlayerDataStore.get(server).getPowerNbt(player.getUuid(), PowerId.SHADOW_ARCHER).getListOrEmpty(NBT_ARROWS);
        for (int i = 0; i < list.size(); i++) {
            try {
                set.add(ArrowType.valueOf(list.getString(i, "")));
            } catch (IllegalArgumentException ignored) {}
        }
        return set;
    }

    private void unlock(ServerPlayerEntity player, ArrowType type) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null || type == null) return;
        PlayerDataStore store = PlayerDataStore.get(server);
        NbtCompound nbt = store.getPowerNbt(player.getUuid(), PowerId.SHADOW_ARCHER);
        NbtList list = nbt.getListOrEmpty(NBT_ARROWS);
        for (int i = 0; i < list.size(); i++) {
            if (type.name().equals(list.getString(i, ""))) return;
        }
        list.add(NbtString.of(type.name()));
        nbt.put(NBT_ARROWS, list);
        store.markDirty();
    }

    void checkInventoryUnlocks(ServerPlayerEntity player) {
        int arrowCount = countItem(player, Items.ARROW);
        if (arrowCount < 8) return;
        Set<ArrowType> unlocked = getUnlocked(player);
        for (ArrowType type : ArrowType.values()) {
            if (unlocked.contains(type) || type.unlockCatalyst() == null) continue;
            if (countItem(player, type.unlockCatalyst()) >= 1) {
                unlock(player, type);
                player.sendMessage(Text.literal("Unlocked Special Arrow: " + type.displayName() + "!").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), false);
            }
        }
    }

    void cycleArrow(ServerPlayerEntity player) {
        checkInventoryUnlocks(player);
        List<ArrowType> unlocked = new ArrayList<>(getUnlocked(player));
        ArrowType current = getSelected(player);
        int idx = unlocked.indexOf(current);
        ArrowType next = unlocked.get((idx + 1) % unlocked.size());
        selectedArrow.put(player.getUuid(), next);
        if (next != ArrowType.RAILSHOT) railshotCharge.remove(player.getUuid());
        player.sendMessage(Text.literal("Arrow Type: " + next.displayName()).formatted(Formatting.LIGHT_PURPLE), true);
    }

    boolean onArrowSpawned(ServerWorld world, PersistentProjectileEntity arrow) {
        // Never modify or delete thrown Tridents or child arrows!
        if (!(arrow instanceof ArrowEntity) || arrow.getCommandTags().contains(TAG_CHILD)) return true;
        if (!(arrow.getOwner() instanceof ServerPlayerEntity shooter) || world.getServer() == null) return true;
        if (!PlayerDataStore.get(world.getServer()).hasPower(shooter, PowerId.SHADOW_ARCHER)) return true;
        if (com.yppowers.system.GraceSystem.isActive(world.getServer())
                || com.yppowers.artifact.GrimoireSystem.isSkillsetActive(shooter)
                || EnergySystem.get(world.getServer()).isBleeding(shooter.getUuid())) {
            return true;
        }

        // Apply dynamic Bow Mode (without mutating/duping bow ItemStack enchantments!)
        int mode = bowModeIndex.getOrDefault(shooter.getUuid(), 0);
        if (mode == 0) {
            PersistentProjectileDamageAccessor dmgAcc = (PersistentProjectileDamageAccessor) arrow;
            dmgAcc.setYppowersDamage(dmgAcc.getYppowersDamage() * 1.20);
        } else if (mode == 1) {
            arrow.addCommandTag("yppowers:bow_punch2");
        } else if (mode == 2) {
            arrow.setOnFireFor(6);
        }

        latestArrowId.put(shooter.getUuid(), arrow.getUuid());
        latestArrowWorld.put(shooter.getUuid(), world);
        if (!isSpecialArrowsEnabled(shooter.getUuid())) return true;

        ArrowType type = getSelected(shooter);
        double cost = com.yppowers.system.TestModeSystem.isEnabled(shooter.getUuid())
                ? 0.0 : YPConfig.get().powers.shadowArcher.specialArrowEnergyCost;
        if (cost > 0.0 && !EnergySystem.get(world.getServer()).trySpend(shooter, cost, type.displayName())) {
            return true; // fire normal arrow instead of deleting player's arrow
        }

        arrow.addCommandTag(TAG_PREFIX + type.name());
        switch (type) {
            case SPLIT_SHOT -> spawnSplitChildren(world, shooter, arrow);
            case HOMING -> homingArrows.put(arrow.getUuid(), world);
            case RAILSHOT -> applyRailshotBoost(shooter, arrow);
            default -> {}
        }
        return true;
    }

    private static void spawnSplitChildren(ServerWorld world, ServerPlayerEntity shooter, PersistentProjectileEntity parent) {
        Vec3d vel = parent.getVelocity();
        double parentDamage = ((PersistentProjectileDamageAccessor) parent).getYppowersDamage();
        int parentFireTicks = parent.getFireTicks();
        double[] angles = {-10.0, 10.0};
        for (double deg : angles) {
            ArrowEntity child = new ArrowEntity(world, shooter, new ItemStack(Items.ARROW), null);
            child.setPosition(parent.getX(), parent.getY(), parent.getZ());
            child.setVelocity(vel.rotateY((float) Math.toRadians(deg)));
            ((PersistentProjectileDamageAccessor) child).setYppowersDamage(parentDamage);
            child.setFireTicks(parentFireTicks);
            child.addCommandTag(TAG_CHILD);
            child.pickupType = PersistentProjectileEntity.PickupPermission.CREATIVE_ONLY;
            world.spawnEntity(child);
        }
    }

    private void applyRailshotBoost(ServerPlayerEntity shooter, PersistentProjectileEntity arrow) {
        PowerConfigs.ShadowArcher cfg = YPConfig.get().powers.shadowArcher;
        RailshotCharge rc = railshotCharge.computeIfAbsent(shooter.getUuid(), ignored -> new RailshotCharge());
        rc.stacks = Math.min(10, rc.stacks + 1);
        rc.decayTicks = cfg.railshotChargeDecayTicks;

        double speedMult = 1.0 + rc.stacks * cfg.railshotSpeedMultiplierPerCharge;
        double dmgMult = 1.0 + rc.stacks * cfg.railshotDamageMultiplierPerCharge;
        arrow.setVelocity(arrow.getVelocity().multiply(speedMult));
        PersistentProjectileDamageAccessor dmgAcc = (PersistentProjectileDamageAccessor) arrow;
        dmgAcc.setYppowersDamage(dmgAcc.getYppowersDamage() * dmgMult);
        ((PersistentProjectilePierceInvoker) arrow).invokeYppowersSetPierceLevel((byte) Math.min(5, 1 + rc.stacks / 2));
        arrow.setNoGravity(true);
    }

    boolean onProjectileCollision(ProjectileEntity projectile, HitResult hit) {
        if (!(projectile.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return false;
        if (projectile.getCommandTags().contains("yppowers:bow_punch2")
                && hit instanceof net.minecraft.util.hit.EntityHitResult ehr
                && ehr.getEntity() instanceof LivingEntity living
                && projectile.getOwner() instanceof ServerPlayerEntity shooter
                && !com.yppowers.system.GraceSystem.isActive(world.getServer())
                && CombatUtil.canHarm(shooter, living)) {
            double resist = Math.max(0.0, 1.0 - living.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.KNOCKBACK_RESISTANCE));
            Vec3d horiz = projectile.getVelocity().multiply(1.0, 0.0, 1.0);
            if (horiz.lengthSquared() > 1.0e-6) {
                Vec3d impulse = horiz.normalize().multiply(2.0 * 0.6 * resist);
                living.addVelocity(impulse.x, 0.1, impulse.z);
                ((com.yppowers.mixin.EntityVelocityAccessor) living).invokeYppowersScheduleVelocityUpdate();
            }
        }
        ArrowType type = readArrowTag(projectile);
        if (type == null) return false;
        homingArrows.remove(projectile.getUuid());
        if (com.yppowers.system.GraceSystem.isActive(world.getServer())) {
            projectile.discard();
            return true;
        }

        ServerPlayerEntity owner = projectile.getOwner() instanceof ServerPlayerEntity sp ? sp : null;
        if (owner == null) {
            projectile.discard();
            return true;
        }
        Vec3d pos = hit.getPos();

        switch (type) {
            case TNT -> {
                Box area = Box.of(pos, 7.0, 7.0, 7.0);
                for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, area, e -> CombatUtil.canHarm(owner, e))) {
                    if (target.getEntityPos().distanceTo(pos) <= 3.5) {
                        target.damage(world, world.getDamageSources().indirectMagic(projectile, owner), 6.5f);
                    }
                }
                VfxSystem.flash(world, pos);
                VfxSystem.playSound(world, pos, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 1.3f, 1.0f);
                projectile.discard();
                return true;
            }
            case LIGHTNING -> {
                LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world, SpawnReason.TRIGGERED);
                if (bolt != null) {
                    bolt.setCosmetic(true);
                    bolt.refreshPositionAfterTeleport(pos.x, pos.y, pos.z);
                    world.spawnEntity(bolt);
                }
                Box area = Box.of(pos, 6.0, 6.0, 6.0);
                for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, area, e -> CombatUtil.canHarm(owner, e))) {
                    if (target.getEntityPos().distanceTo(pos) > 3.0) continue;
                    if (isLightningImmune(target, world)) continue;
                    target.damage(world, world.getDamageSources().indirectMagic(projectile, owner), 7.0f);
                }
                projectile.discard();
                return true;
            }
            case ICE_PRISON -> {
                Box area = Box.of(pos, 7.0, 7.0, 7.0);
                for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, area, x -> CombatUtil.canHarm(owner, x))) {
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 1));
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 80, 0));
                }
                VfxSystem.shockwave(world, ParticleTypes.SNOWFLAKE, ParticleTypes.CLOUD, pos, 3.5, 22);
                VfxSystem.playSound(world, pos, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 1.0f, 0.8f);
                projectile.discard();
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    void serverTick(MinecraftServer server) {
        Iterator<Map.Entry<UUID, RailshotCharge>> rIt = railshotCharge.entrySet().iterator();
        while (rIt.hasNext()) {
            RailshotCharge rc = rIt.next().getValue();
            if (--rc.decayTicks <= 0) rIt.remove();
        }

        if (com.yppowers.system.GraceSystem.isActive(server)) {
            homingArrows.clear();
            return;
        }
        if (homingArrows.isEmpty()) return;
        PlayerDataStore store = PlayerDataStore.get(server);
        Iterator<Map.Entry<UUID, ServerWorld>> hIt = homingArrows.entrySet().iterator();
        while (hIt.hasNext()) {
            Map.Entry<UUID, ServerWorld> entry = hIt.next();
            Entity e = entry.getValue().getEntity(entry.getKey());
            if (!(e instanceof PersistentProjectileEntity arrow) || !arrow.isAlive() || arrow.isOnGround()) {
                hIt.remove();
                continue;
            }
            if (!(arrow.getOwner() instanceof ServerPlayerEntity owner) || !owner.isAlive() || owner.isRemoved()
                    || !store.hasPower(owner, PowerId.SHADOW_ARCHER)) {
                hIt.remove();
                continue;
            }
            LivingEntity target = findNearestToArrow(entry.getValue(), arrow, owner, 35.0);
            if (target != null) {
                Vec3d desired = target.getBoundingBox().getCenter().subtract(arrow.getEntityPos()).normalize();
                double speed = Math.max(1.2, arrow.getVelocity().length());
                Vec3d blended = arrow.getVelocity().normalize().multiply(0.75).add(desired.multiply(0.25)).normalize().multiply(speed);
                arrow.setVelocity(blended);
                ((EntityVelocityAccessor) arrow).invokeYppowersScheduleVelocityUpdate();
                VfxSystem.burst(entry.getValue(), ParticleTypes.END_ROD, arrow.getEntityPos(), 1, 0.05, 0.0);
            }
        }
    }

    private static boolean isLightningImmune(LivingEntity target, ServerWorld world) {
        if (!(target instanceof ServerPlayerEntity sp)) return false;
        MinecraftServer server = world.getServer();
        if (server == null || com.yppowers.system.GraceSystem.isActive(server)) return false;
        var power = PlayerDataStore.get(server).getPower(sp);
        return power != null && power.isLightningImmune(sp);
    }

    private static LivingEntity findNearestToArrow(ServerWorld world, Entity arrow, ServerPlayerEntity owner, double radius) {
        Box box = arrow.getBoundingBox().expand(radius);
        LivingEntity best = null;
        double bestSq = radius * radius;
        for (LivingEntity cand : world.getEntitiesByClass(LivingEntity.class, box, x -> CombatUtil.canHarm(owner, x))) {
            double dSq = cand.squaredDistanceTo(arrow);
            if (dSq < bestSq) {
                bestSq = dSq;
                best = cand;
            }
        }
        return best;
    }

    private static ArrowType readArrowTag(ProjectileEntity proj) {
        for (String tag : proj.getCommandTags()) {
            if (tag.startsWith(TAG_PREFIX)) {
                try {
                    return ArrowType.valueOf(tag.substring(TAG_PREFIX.length()));
                } catch (IllegalArgumentException ignored) {}
            }
        }
        return null;
    }

    private static int countItem(ServerPlayerEntity player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (s.isOf(item)) total += s.getCount();
        }
        return total;
    }

    void clearPlayer(UUID uuid) {
        selectedArrow.remove(uuid);
        specialArrowsEnabled.remove(uuid);
        bowModeIndex.remove(uuid);
        latestArrowId.remove(uuid);
        latestArrowWorld.remove(uuid);
        railshotCharge.remove(uuid);
    }

    void clearAll() {
        selectedArrow.clear();
        specialArrowsEnabled.clear();
        bowModeIndex.clear();
        latestArrowId.clear();
        latestArrowWorld.clear();
        railshotCharge.clear();
        homingArrows.clear();
    }
}
