package com.yppowers.power.firegod;

import com.yppowers.config.PowerConfigs;
import com.yppowers.config.YPConfig;
import com.yppowers.core.AbilitySlot;
import com.yppowers.core.AbilitySpec;
import com.yppowers.core.Power;
import com.yppowers.core.PowerId;
import com.yppowers.item.ItemMarkerUtil;
import com.yppowers.power.timewarper.TimeDomainManager;
import com.yppowers.system.CombatUtil;
import com.yppowers.system.CooldownSystem;
import com.yppowers.system.FlightSystem;
import com.yppowers.system.GraceSystem;
import com.yppowers.system.SoulboundItemSystem;
import com.yppowers.system.SummonSystem;
import com.yppowers.system.TempBlockSystem;
import com.yppowers.system.TestModeSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.AbstractPiglinEntity;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.GhastEntity;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.entity.mob.ZoglinEntity;
import net.minecraft.entity.mob.ZombifiedPiglinEntity;
import net.minecraft.entity.projectile.ExplosiveProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fire God: full fire/lava immunity, clear lava vision (client), Nether mob truce,
 * infinite-fuel soulbound Blaze Rod, Ghast Cannon (G), Ember Guard Blaze (H), Cinder Sentinel (V),
 * and Wither Ascendance Awakening (P) with Skull Volley (I).
 */
public final class FireGodPower extends Power {
    private static final String CD_CANNON = "fire_god_cannon";
    private static final String CD_BLAZE = "fire_god_blaze";
    private static final String CD_WITHER = "fire_god_wither";
    private static final String CD_SKULL = "fire_god_wither_skull";
    private static final String EMBER_TAG = "fire_god_ember";
    private static final String CAT_BLAZE = "fire_god_blaze";
    private static final String CAT_WITHER = "fire_god_wither";

    private static final Map<UUID, Integer> WITHER_FORM_TICKS = new ConcurrentHashMap<>();

    public static boolean isWitherForm(UUID playerId) {
        return playerId != null && WITHER_FORM_TICKS.getOrDefault(playerId, 0) > 0;
    }

    @Override
    public PowerId id() {
        return PowerId.FIRE_GOD;
    }

    @Override
    public boolean hasActiveAwakening() {
        return true;
    }

    @Override
    public List<AbilitySpec> hudAbilities(ServerPlayerEntity player) {
        if (isWitherForm(player.getUuid())) {
            return List.of(
                    AbilitySpec.active(AbilitySlot.PRIMARY, "Wither Skull", CD_SKULL),
                    AbilitySpec.active(AbilitySlot.PRIMARY_ALT, "Ghast Cannon", CD_CANNON),
                    AbilitySpec.active(AbilitySlot.SECONDARY, "Ember Guard", CD_BLAZE),
                    AbilitySpec.active(AbilitySlot.SECONDARY_ALT, "Cinder Sentinel", CD_WITHER)
            );
        }
        return List.of(
                AbilitySpec.active(AbilitySlot.PRIMARY, "Ghast Cannon", CD_CANNON),
                AbilitySpec.active(AbilitySlot.SECONDARY, "Ember Guard", CD_BLAZE),
                AbilitySpec.active(AbilitySlot.SECONDARY_ALT, "Cinder Sentinel", CD_WITHER)
        );
    }

    @Override
    public String hudStatusChip(ServerPlayerEntity player) {
        int wt = WITHER_FORM_TICKS.getOrDefault(player.getUuid(), 0);
        if (wt > 0) return "WITHER FORM " + CooldownSystem.formatSeconds(wt);
        return "Fire Immune";
    }

    @Override
    public boolean supportsSlot(ServerPlayerEntity player, AbilitySlot slot) {
        return slot == AbilitySlot.PRIMARY || slot == AbilitySlot.PRIMARY_ALT
                || slot == AbilitySlot.SECONDARY || slot == AbilitySlot.SECONDARY_ALT;
    }

    @Override
    public double energyCost(ServerPlayerEntity player, AbilitySlot slot) {
        PowerConfigs.FireGod cfg = YPConfig.get().powers.fireGod;
        return switch (slot) {
            case PRIMARY -> isWitherForm(player.getUuid()) ? 0.0 : super.energyCost(player, slot);
            case PRIMARY_ALT -> YPConfig.get().energy.defaultPrimaryCost;
            case SECONDARY -> cfg.blazeEnergyCost;
            case SECONDARY_ALT -> cfg.witherSkeletonEnergyCost;
            default -> super.energyCost(player, slot);
        };
    }

    @Override
    public boolean canActivate(ServerPlayerEntity player, AbilitySlot slot) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        CooldownSystem cds = CooldownSystem.get(server);
        PowerConfigs.FireGod cfg = YPConfig.get().powers.fireGod;

        return switch (slot) {
            case PRIMARY -> isWitherForm(player.getUuid())
                    ? cds.checkReady(player, CD_SKULL, "Wither Skull")
                    : cds.checkReady(player, CD_CANNON, "Ghast Cannon");
            case PRIMARY_ALT -> cds.checkReady(player, CD_CANNON, "Ghast Cannon");
            case SECONDARY -> {
                if (!cds.checkReady(player, CD_BLAZE, "Ember Guard")) yield false;
                if (SummonSystem.countActive(server, player.getUuid(), CAT_BLAZE) >= cfg.blazeMaxActive) {
                    player.sendMessage(Text.literal("Active Ember Guard limit reached.").formatted(Formatting.YELLOW), true);
                    yield false;
                }
                yield true;
            }
            case SECONDARY_ALT -> {
                if (!cds.checkReady(player, CD_WITHER, "Cinder Sentinel")) yield false;
                if (SummonSystem.countActive(server, player.getUuid(), CAT_WITHER) >= cfg.witherSkeletonMaxActive) {
                    player.sendMessage(Text.literal("Active Cinder Sentinel limit reached.").formatted(Formatting.YELLOW), true);
                    yield false;
                }
                yield true;
            }
            default -> false;
        };
    }

    @Override
    public void activate(ServerPlayerEntity player, AbilitySlot slot) {
        switch (slot) {
            case PRIMARY -> {
                if (isWitherForm(player.getUuid())) fireWitherSkull(player);
                else fireGhastCannon(player);
            }
            case PRIMARY_ALT -> fireGhastCannon(player);
            case SECONDARY -> summonMinion(player, true);
            case SECONDARY_ALT -> summonMinion(player, false);
            default -> {}
        }
    }

    @Override
    public void onAwakeningActivate(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        int durTicks = YPConfig.get().awakenings.witherAscendanceDurationSeconds * 20;
        int cdTicks = YPConfig.get().awakenings.witherAscendanceCooldownSeconds * 20;
        WITHER_FORM_TICKS.put(player.getUuid(), durTicks);
        FlightSystem.grant(player, FlightSystem.Source.WITHER_ASCENDANCE);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 30, 1, false, false));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 30, 2, false, false));
        if (!TestModeSystem.isEnabled(player.getUuid())) {
            CooldownSystem.get(world.getServer()).setPersistent(player.getUuid(), awakeningCooldownKey(), cdTicks);
        }
        VfxSystem.shockwave(world, "foxfire", ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.FLAME, player.getEntityPos().add(0, 0.5, 0), 5.0, 36);
        VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.PLAYERS, 1.3f, 0.85f);
        player.sendMessage(Text.literal("WITHER ASCENDANCE! Fly & press G for Wither Skulls!").formatted(Formatting.GOLD, Formatting.BOLD), true);
    }

    private void fireWitherSkull(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        Vec3d look = CombatUtil.safeLook(player);
        WitherAscendanceSkullEntity skull = new WitherAscendanceSkullEntity(world, player, look.multiply(0.15));
        skull.setPosition(player.getX() + look.x * 1.4, player.getEyeY() - 0.1 + look.y * 1.4, player.getZ() + look.z * 1.4);
        skull.setVelocity(look.multiply(2.0));
        world.spawnEntity(skull);
        CooldownSystem.get(world.getServer()).set(player.getUuid(), CD_SKULL, YPConfig.get().awakenings.witherSkullCooldownTicks);
        VfxSystem.burst(world, ParticleTypes.SOUL_FIRE_FLAME, player.getEyePos().add(look), 10, 0.3, 0.06);
        VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.ENTITY_WITHER_SHOOT, SoundCategory.PLAYERS, 1.0f, 1.0f);
    }

    private void endWitherForm(ServerPlayerEntity player) {
        if (WITHER_FORM_TICKS.remove(player.getUuid()) != null) {
            FlightSystem.revoke(player, FlightSystem.Source.WITHER_ASCENDANCE);
            StatusEffectInstance res = player.getStatusEffect(StatusEffects.RESISTANCE);
            if (res != null && res.getAmplifier() == 1 && res.getDuration() <= 30) {
                player.removeStatusEffect(StatusEffects.RESISTANCE);
            }
            StatusEffectInstance abs = player.getStatusEffect(StatusEffects.ABSORPTION);
            if (abs != null && abs.getAmplifier() == 2 && abs.getDuration() <= 30) {
                player.removeStatusEffect(StatusEffects.ABSORPTION);
            }
        }
    }

    private static final class GhastCannonProjectile extends ExplosiveProjectileEntity {
        GhastCannonProjectile(World world, LivingEntity owner, Vec3d velocity) {
            super(EntityType.FIREBALL, owner, velocity, world);
        }

        @Override
        protected void onEntityHit(EntityHitResult entityHitResult) {
            if (!(this.getEntityWorld() instanceof ServerWorld world)) return;
            if (world.getServer() == null || GraceSystem.isActive(world.getServer())
                    || !(this.getOwner() instanceof ServerPlayerEntity sp)
                    || !sp.isAlive() || sp.isSpectator()) {
                this.discard();
                return;
            }
            Entity hit = entityHitResult.getEntity();
            if (!CombatUtil.canHarm(sp, hit)) {
                this.discard();
                return;
            }
            detonateGhastCannon(world, this, hit);
        }

        @Override
        protected void onBlockHit(BlockHitResult blockHitResult) {
            if (!(this.getEntityWorld() instanceof ServerWorld world)) return;
            if (world.getServer() == null || GraceSystem.isActive(world.getServer())
                    || !(this.getOwner() instanceof ServerPlayerEntity sp)
                    || !sp.isAlive() || sp.isSpectator()) {
                this.discard();
                return;
            }
            detonateGhastCannon(world, this, null);
        }

        @Override
        public boolean shouldSave() {
            return false;
        }
    }

    private void fireGhastCannon(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        Vec3d look = CombatUtil.safeLook(player);
        GhastCannonProjectile fireball = new GhastCannonProjectile(world, player, look.multiply(0.1));
        fireball.setPosition(player.getX() + look.x * 1.5, player.getEyeY() - 0.1 + look.y * 1.5, player.getZ() + look.z * 1.5);
        fireball.setVelocity(look.multiply(1.8));
        world.spawnEntity(fireball);

        CooldownSystem.get(world.getServer()).set(player.getUuid(), CD_CANNON, YPConfig.get().powers.fireGod.cannonCooldownTicks);
        VfxSystem.burst(world, ParticleTypes.FLAME, player.getEyePos().add(look.multiply(1.2)), 16, 0.35, 0.08);
        VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.ENTITY_GHAST_SHOOT, SoundCategory.PLAYERS, 1.0f, 1.0f);
    }

    private static void detonateGhastCannon(ServerWorld world, ExplosiveProjectileEntity fireball, Entity directHit) {
        if (fireball.isRemoved()) return;
        if (world.getServer() == null || GraceSystem.isActive(world.getServer())
                || !(fireball.getOwner() instanceof ServerPlayerEntity sp)
                || !sp.isAlive() || sp.isSpectator()) {
            fireball.discard();
            return;
        }
        Vec3d pos = fireball.getEntityPos();
        if (directHit instanceof LivingEntity living && CombatUtil.canHarm(sp, living)) {
            living.damage(world, world.getDamageSources().indirectMagic(fireball, sp), 8.0f);
            living.setOnFireFor(5);
        }
        Box area = fireball.getBoundingBox().expand(3.5);
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            if (target == directHit || !CombatUtil.canHarm(sp, target)) continue;
            if (target.getEntityPos().distanceTo(pos) > 3.5) continue;
            target.damage(world, world.getDamageSources().indirectMagic(fireball, sp), 5.5f);
            target.setOnFireFor(4);
        }
        BlockPos center = BlockPos.ofFloored(pos);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx * dx + dy * dy + dz * dz > 2) continue;
                    BlockPos p = center.add(dx, dy, dz);
                    if (!world.getWorldBorder().contains(p)) continue;
                    if (!TimeDomainManager.mayModifyBlock(world, p)) continue;
                    var st = world.getBlockState(p);
                    if (!st.isAir() && !TempBlockSystem.isProtectedBlock(world, p, st) && st.getHardness(world, p) >= 0.0f && st.getHardness(world, p) <= 4.0f) {
                        world.setBlockState(p, Blocks.AIR.getDefaultState(), 3);
                    }
                }
            }
        }
        VfxSystem.burst(world, ParticleTypes.EXPLOSION, pos, 2, 0.4, 0.0);
        VfxSystem.burst(world, ParticleTypes.FLAME, pos, 18, 0.8, 0.1);
        VfxSystem.playSound(world, pos, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 1.3f, 0.9f);
        fireball.discard();
    }

    private void summonMinion(ServerPlayerEntity player, boolean isBlaze) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        PowerConfigs.FireGod cfg = YPConfig.get().powers.fireGod;
        MobEntity mob = isBlaze
                ? EntityType.BLAZE.create(world, SpawnReason.TRIGGERED)
                : EntityType.WITHER_SKELETON.create(world, SpawnReason.TRIGGERED);
        if (mob == null) return;

        String name = isBlaze ? "Ember Guard" : "Cinder Sentinel";
        double hp = isBlaze ? cfg.blazeMaxHealth : cfg.witherSkeletonMaxHealth;
        double dmg = isBlaze ? cfg.blazeAttackDamage : cfg.witherSkeletonAttackDamage;
        int life = isBlaze ? cfg.blazeLifespanTicks : cfg.witherSkeletonLifespanTicks;

        mob.refreshPositionAndAngles(player.getX() + 1.2, player.getY() + 0.4, player.getZ() + 1.2, player.getYaw(), 0.0f);
        mob.setCustomName(Text.literal(name + " · " + player.getName().getString())
                .formatted(isBlaze ? Formatting.GOLD : Formatting.DARK_GRAY));
        mob.setCustomNameVisible(true);
        mob.setPersistent();
        if (mob.getAttributeInstance(EntityAttributes.MAX_HEALTH) != null) {
            mob.getAttributeInstance(EntityAttributes.MAX_HEALTH).setBaseValue(hp);
        }
        mob.setHealth((float) hp);
        if (mob.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE) != null) {
            mob.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE).setBaseValue(dmg);
        }
        world.spawnEntity(mob);

        SummonSystem.register(mob, player.getUuid(), isBlaze ? CAT_BLAZE : CAT_WITHER, life, false);
        CooldownSystem.get(world.getServer()).set(player.getUuid(),
                isBlaze ? CD_BLAZE : CD_WITHER,
                isBlaze ? cfg.blazeCooldownTicks : cfg.witherSkeletonCooldownTicks);

        VfxSystem.risingHelix(world, isBlaze ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME, mob.getEntityPos(), 1.1, 2.4, 18);
        VfxSystem.playSound(world, mob.getEntityPos(),
                isBlaze ? SoundEvents.ENTITY_BLAZE_AMBIENT : SoundEvents.ENTITY_WITHER_SKELETON_AMBIENT,
                SoundCategory.PLAYERS, 0.9f, isBlaze ? 1.2f : 0.85f);
    }

    @Override
    public void onPlayerTick(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server != null && GraceSystem.isActive(server)) {
            if (WITHER_FORM_TICKS.containsKey(player.getUuid())) {
                endWitherForm(player);
            }
            return;
        }
        if (player.isOnFire()) player.extinguish();
        StatusEffectInstance fireRes = player.getStatusEffect(StatusEffects.FIRE_RESISTANCE);
        if (fireRes == null || (fireRes.getAmplifier() == 0 && fireRes.getDuration() <= 10)) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 40, 0, false, false));
        }

        Integer wt = WITHER_FORM_TICKS.get(player.getUuid());
        if (wt != null) {
            if (server == null || !player.isAlive()) {
                endWitherForm(player);
                return;
            }
            if (wt <= 1) {
                endWitherForm(player);
                player.sendMessage(Text.literal("Wither Ascendance ended.").formatted(Formatting.GRAY), true);
            } else {
                WITHER_FORM_TICKS.put(player.getUuid(), wt - 1);
                StatusEffectInstance res = player.getStatusEffect(StatusEffects.RESISTANCE);
                if (res == null || res.getAmplifier() < 1
                        || (res.getAmplifier() == 1 && res.getDuration() <= 10)) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 30, 1, false, false));
                }
                StatusEffectInstance abs = player.getStatusEffect(StatusEffects.ABSORPTION);
                if (abs == null || abs.getAmplifier() < 2
                        || (abs.getAmplifier() == 2 && abs.getDuration() <= 10)) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 30, 2, false, false));
                }
                if (wt % 5 == 0 && player.getEntityWorld() instanceof ServerWorld world) {
                    VfxSystem.burst(world, ParticleTypes.SOUL_FIRE_FLAME, player.getEntityPos().add(0, 1.0, 0), 4, 0.5, 0.02);
                }
            }
        }
    }

    @Override
    public void onDisconnect(ServerPlayerEntity player) {
        endWitherForm(player);
    }

    @Override
    public void onDeath(ServerPlayerEntity player) {
        endWitherForm(player);
    }

    private record FurnaceEmberLoc(net.minecraft.registry.RegistryKey<net.minecraft.world.World> worldKey, BlockPos pos) {}
    public static final String KEY_EMBER_OWNER = "YPOwnerUuid";
    private static final String NBT_FURNACE_EMBERS = "FurnaceEmbers";

    private static String furnaceLocKey(FurnaceEmberLoc loc) {
        return loc.worldKey().getValue() + "|" + loc.pos().getX() + "|" + loc.pos().getY() + "|" + loc.pos().getZ();
    }

    private static FurnaceEmberLoc parseFurnaceLoc(String key) {
        String[] parts = key.split("\\|");
        if (parts.length != 4) return null;
        try {
            Identifier dim = Identifier.of(parts[0]);
            var worldKey = net.minecraft.registry.RegistryKey.of(RegistryKeys.WORLD, dim);
            return new FurnaceEmberLoc(worldKey,
                    new BlockPos(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3])));
        } catch (RuntimeException ex) {
            return null;
        }
    }

    public static void recordFurnaceEmber(ItemStack stack, net.minecraft.block.entity.AbstractFurnaceBlockEntity furnace) {
        if (stack == null || furnace == null || !(furnace.getWorld() instanceof ServerWorld sw)) return;
        String raw = ItemMarkerUtil.getString(stack, KEY_EMBER_OWNER, "");
        if (raw == null || raw.isEmpty()) return;
        MinecraftServer server = sw.getServer();
        if (server == null) return;
        try {
            UUID ownerId = UUID.fromString(raw);
            FurnaceEmberLoc loc = new FurnaceEmberLoc(sw.getRegistryKey(), furnace.getPos().toImmutable());
            String locKey = furnaceLocKey(loc);
            var store = com.yppowers.core.PlayerDataStore.get(server);
            NbtCompound nbt = store.getPowerNbt(ownerId, PowerId.FIRE_GOD);
            NbtCompound embers = nbt.getCompoundOrEmpty(NBT_FURNACE_EMBERS);
            if (!embers.getBoolean(locKey, false)) {
                embers.putBoolean(locKey, true);
                nbt.put(NBT_FURNACE_EMBERS, embers);
                store.markDirty();
            }
        } catch (IllegalArgumentException ignored) {}
    }

    public static boolean isOrphanedFurnaceEmber(ServerWorld world, ItemStack fuel) {
        if (world == null || world.getServer() == null || !ItemMarkerUtil.hasFlag(fuel, "YPInfiniteFuel")) return false;
        String raw = ItemMarkerUtil.getString(fuel, KEY_EMBER_OWNER, "");
        if (raw == null || raw.isEmpty()) return false;
        UUID ownerId;
        try {
            ownerId = UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            return true;
        }
        MinecraftServer server = world.getServer();
        if (com.yppowers.core.PlayerDataStore.get(server).getPowerId(ownerId) != PowerId.FIRE_GOD) {
            return true;
        }
        ServerPlayerEntity owner = server.getPlayerManager().getPlayer(ownerId);
        // Offline owners cannot be validated safely; leave their furnace copies untouched.
        return owner != null && SoulboundItemSystem.find(owner, PowerId.FIRE_GOD, EMBER_TAG).isEmpty();
    }

    private static void clearFurnaceEmber(MinecraftServer server, UUID ownerId) {
        if (server == null) return;
        var store = com.yppowers.core.PlayerDataStore.get(server);
        NbtCompound nbt = store.getPowerNbt(ownerId, PowerId.FIRE_GOD);
        NbtCompound embers = nbt.getCompoundOrEmpty(NBT_FURNACE_EMBERS);
        if (embers.isEmpty()) return;
        String ownerStr = ownerId.toString();
        NbtCompound remaining = new NbtCompound();
        for (String key : embers.getKeys()) {
            FurnaceEmberLoc loc = parseFurnaceLoc(key);
            if (loc == null) continue;
            ServerWorld world = server.getWorld(loc.worldKey());
            if (world == null) continue;
            if (!world.isChunkLoaded(loc.pos())) {
                remaining.putBoolean(key, true);
                continue;
            }
            if (world.getBlockEntity(loc.pos()) instanceof net.minecraft.block.entity.AbstractFurnaceBlockEntity furnace) {
                boolean changed = false;
                for (int i = 0; i < furnace.size(); i++) {
                    ItemStack s = furnace.getStack(i);
                    if (!s.isEmpty() && ItemMarkerUtil.hasFlag(s, "YPInfiniteFuel")) {
                        String tagOwner = ItemMarkerUtil.getString(s, KEY_EMBER_OWNER, "");
                        if (tagOwner.isEmpty() || ownerStr.equals(tagOwner)) {
                            furnace.setStack(i, ItemStack.EMPTY);
                            changed = true;
                        }
                    }
                }
                if (changed) furnace.markDirty();
            }
        }
        if (remaining.isEmpty()) nbt.remove(NBT_FURNACE_EMBERS);
        else nbt.put(NBT_FURNACE_EMBERS, remaining);
        store.markDirty();
    }

    @Override
    public void onServerStopped(MinecraftServer server) {
        WITHER_FORM_TICKS.clear();
    }

    @Override
    public boolean isFireImmune(ServerPlayerEntity player) {
        return true;
    }

    @Override
    public boolean shouldMobIgnore(ServerPlayerEntity player, MobEntity mob) {
        return mob instanceof BlazeEntity
                || mob instanceof GhastEntity
                || mob instanceof MagmaCubeEntity
                || mob instanceof WitherSkeletonEntity
                || mob instanceof AbstractPiglinEntity
                || mob instanceof ZombifiedPiglinEntity
                || mob instanceof HoglinEntity
                || mob instanceof ZoglinEntity;
    }

    @Override
    public void onAssign(ServerPlayerEntity player) {
        ensureEmber(player);
    }

    @Override
    public void onJoin(ServerPlayerEntity player) {
        ensureEmber(player);
    }

    @Override
    public void onRespawn(ServerPlayerEntity newPlayer, ServerPlayerEntity oldPlayer) {
        ensureEmber(newPlayer);
    }

    @Override
    public void onRemove(ServerPlayerEntity player) {
        endWitherForm(player);
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server != null) {
            clearFurnaceEmber(server, player.getUuid());
            SummonSystem.discardCategory(server, player.getUuid(), CAT_BLAZE);
            SummonSystem.discardCategory(server, player.getUuid(), CAT_WITHER);
        }
    }

    @Override
    public boolean shouldPreventDrop(ServerPlayerEntity player, ItemStack stack) {
        return SoulboundItemSystem.isSoulbound(stack, PowerId.FIRE_GOD, EMBER_TAG);
    }

    private static void ensureEmber(ServerPlayerEntity player) {
        ItemStack existing = SoulboundItemSystem.find(player, PowerId.FIRE_GOD, EMBER_TAG);
        ItemStack ember = SoulboundItemSystem.ensureEquippedOrPresent(player, PowerId.FIRE_GOD, EMBER_TAG, () -> {
            ItemStack rod = new ItemStack(Items.BLAZE_ROD);
            rod.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Ember of the Undying Flame").formatted(Formatting.GOLD, Formatting.BOLD));
            ItemMarkerUtil.setFlag(rod, "YPInfiniteFuel", true);
            ItemMarkerUtil.setString(rod, KEY_EMBER_OWNER, player.getUuid().toString());
            return rod;
        });
        if (!ember.isEmpty()) {
            ItemMarkerUtil.setString(ember, KEY_EMBER_OWNER, player.getUuid().toString());
            if (existing.isEmpty()) {
                clearFurnaceEmber(player.getEntityWorld().getServer(), player.getUuid());
            }
        }
    }
}
