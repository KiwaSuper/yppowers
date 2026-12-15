package com.yppowers.power.iceemperor;

import com.yppowers.config.PowerConfigs;
import com.yppowers.config.YPConfig;
import net.minecraft.util.math.Direction;
import com.yppowers.core.AbilitySlot;
import com.yppowers.core.AbilitySpec;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.Power;
import com.yppowers.core.PowerId;
import com.yppowers.network.YPNetworking;
import com.yppowers.progression.AwakeningSystem;
import com.yppowers.system.CombatUtil;
import com.yppowers.system.CooldownSystem;
import com.yppowers.system.EnergySystem;
import com.yppowers.system.FreezeSystem;
import com.yppowers.system.SummonSystem;
import com.yppowers.system.TempBlockSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.PolarBearEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;
import java.util.UUID;

/**
 * Ice Emperor: Glacial Aura & Ice Trail (R toggle), Absolute Zero (G), Ice Meteor (H),
 * Frost Guard Polar Bears with low-Energy rogue fallback (V), Form Switching (K), and Heat Blast (L).
 */
public final class IceEmperorPower extends Power {
    private static final String CD_ABS_ZERO = "ice_absolute_zero";
    private static final String CD_METEOR = "ice_meteor";
    private static final String CD_GUARDS = "ice_guards";
    private static final String CD_HEAT_LOCKOUT = "ice_heat_blast_lockout";
    private static final String CAT_GUARD = "ice_frost_guard";
    private static final String NBT_ENABLED = "KitEnabled";

    private final IceFormHandler formHandler = new IceFormHandler();

    @Override
    public PowerId id() {
        return PowerId.ICE_EMPEROR;
    }

    @Override
    public boolean hasPassiveAwakening() {
        return true;
    }

    @Override
    public void onAwakeningTick(ServerPlayerEntity player) {
        if (!isKitEnabled(player)) return;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null || com.yppowers.system.GraceSystem.isActive(server)
                || CooldownSystem.get(server).isOnCooldown(player.getUuid(), CD_HEAT_LOCKOUT)) {
            return;
        }
        if (player.getEntityWorld() instanceof ServerWorld world) {
            var below = world.getBlockState(player.getBlockPos().down());
            if (below.isOf(Blocks.ICE) || below.isOf(Blocks.PACKED_ICE) || below.isOf(Blocks.BLUE_ICE) || below.isOf(Blocks.FROSTED_ICE)) {
                StatusEffectInstance res = player.getStatusEffect(StatusEffects.RESISTANCE);
                if (res == null || res.getDuration() <= 10) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 40, 0, false, false));
                }
            }
        }
    }

    @Override
    public List<AbilitySpec> hudAbilities(ServerPlayerEntity player) {
        return List.of(
                AbilitySpec.active(AbilitySlot.PRIMARY, "Absolute Zero", CD_ABS_ZERO),
                AbilitySpec.utility(AbilitySlot.PRIMARY_ALT, "Form"),
                AbilitySpec.active(AbilitySlot.SECONDARY, "Frost Guards", CD_GUARDS),
                AbilitySpec.toggle(AbilitySlot.SECONDARY_ALT, "Glacial Field"),
                AbilitySpec.active(AbilitySlot.ULTIMATE, "Ice Meteor", CD_METEOR),
                AbilitySpec.active(AbilitySlot.AWAKENING, "Heat Blast", CD_HEAT_LOCKOUT)
        );
    }

    @Override
    public String hudStatusChip(ServerPlayerEntity player) {
        String form = YPConfig.get().powers.iceEmperor.formsEnabled ? formHandler.getForm(player).displayName() : "Standard";
        return form + (isKitEnabled(player) ? "" : " (OFF)");
    }

    @Override
    public boolean isToggleActive(ServerPlayerEntity player, AbilitySlot slot) {
        return slot == AbilitySlot.SECONDARY_ALT && isKitEnabled(player);
    }

    @Override
    public boolean supportsSlot(ServerPlayerEntity player, AbilitySlot slot) {
        return slot == AbilitySlot.PRIMARY || slot == AbilitySlot.PRIMARY_ALT
                || slot == AbilitySlot.SECONDARY || slot == AbilitySlot.SECONDARY_ALT
                || slot == AbilitySlot.ULTIMATE || slot == AbilitySlot.AWAKENING;
    }

    @Override
    public boolean handlesOwnEnergy(ServerPlayerEntity player, AbilitySlot slot) {
        return slot == AbilitySlot.SECONDARY || slot == AbilitySlot.AWAKENING;
    }

    @Override
    public double energyCost(ServerPlayerEntity player, AbilitySlot slot) {
        return (slot == AbilitySlot.SECONDARY_ALT || slot == AbilitySlot.PRIMARY_ALT) ? 0.0 : super.energyCost(player, slot);
    }

    @Override
    public int abilityLockoutTicks(ServerPlayerEntity player, AbilitySlot slot) {
        if (slot == AbilitySlot.AWAKENING || slot == AbilitySlot.SECONDARY_ALT) return 0;
        MinecraftServer server = player.getEntityWorld().getServer();
        return server == null ? 0 : CooldownSystem.get(server).getRemaining(player.getUuid(), CD_HEAT_LOCKOUT);
    }

    @Override
    public boolean canActivate(ServerPlayerEntity player, AbilitySlot slot) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        CooldownSystem cds = CooldownSystem.get(server);
        if (slot == AbilitySlot.SECONDARY_ALT || slot == AbilitySlot.PRIMARY_ALT) return true;
        if (!isKitEnabled(player)) {
            player.sendMessage(Text.literal("Ice Emperor is toggled OFF (press Shift+H to enable).").formatted(Formatting.YELLOW), true);
            return false;
        }
        boolean testMode = com.yppowers.system.TestModeSystem.isEnabled(player.getUuid());
        return switch (slot) {
            case PRIMARY -> cds.checkReady(player, CD_ABS_ZERO, "Absolute Zero");
            case ULTIMATE -> cds.checkReady(player, CD_METEOR, "Ice Meteor");
            case SECONDARY -> {
                if (!testMode && EnergySystem.get(server).isBleeding(player.getUuid())) {
                    player.sendMessage(Text.literal("You are Bleeding. Abilities are disabled.").formatted(Formatting.RED), true);
                    yield false;
                }
                yield cds.checkReady(player, CD_GUARDS, "Frost Guards");
            }
            case AWAKENING -> {
                if (!testMode && EnergySystem.get(server).isBleeding(player.getUuid())) {
                    player.sendMessage(Text.literal("You are Bleeding.").formatted(Formatting.RED), true);
                    yield false;
                }
                if (!cds.checkReady(player, CD_HEAT_LOCKOUT, "Heat Blast lockout")) yield false;
                double min = YPConfig.get().powers.iceEmperor.heatBlastMinEnergy;
                if (!testMode && EnergySystem.get(server).getEnergy(player.getUuid()) + 1.0e-6 < min) {
                    player.sendMessage(Text.literal("Heat Blast requires at least " + (int) Math.ceil(min) + " Energy.").formatted(Formatting.RED), true);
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
            case PRIMARY -> castAbsoluteZero(player);
            case ULTIMATE -> castIceMeteor(player);
            case SECONDARY -> summonFrostGuards(player);
            case SECONDARY_ALT -> toggleKit(player);
            case PRIMARY_ALT -> {
                if (!YPConfig.get().powers.iceEmperor.formsEnabled) return;
                IceForm next = formHandler.cycleForm(player);
                player.sendMessage(Text.literal("Ice Emperor Form: " + next.displayName()).formatted(Formatting.AQUA, Formatting.BOLD), true);
            }
            case AWAKENING -> castHeatBlast(player);
            default -> {}
        }
    }

    private void toggleKit(ServerPlayerEntity player) {
        boolean next = !isKitEnabled(player);
        setKitEnabled(player, next);
        boolean active = isFormActive(player);
        if (active) formHandler.applyAttributes(player, formHandler.getForm(player));
        else formHandler.clearAttributes(player);
        formHandler.syncActive(player, active);
        player.sendMessage(Text.literal("Ice Emperor Glacial Field: " + (next ? "ON" : "OFF"))
                .formatted(next ? Formatting.AQUA : Formatting.YELLOW), true);
    }

    private boolean isFormActive(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        return YPConfig.get().powers.iceEmperor.formsEnabled
                && isKitEnabled(player)
                && player.isAlive() && !player.isSpectator()
                && !com.yppowers.system.GraceSystem.isActive(server)
                && !CooldownSystem.get(server).isOnCooldown(player.getUuid(), CD_HEAT_LOCKOUT);
    }

    private void castAbsoluteZero(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        PowerConfigs.IceEmperor cfg = YPConfig.get().powers.iceEmperor;
        double rad = AwakeningSystem.isAwakened(world.getServer(), player.getUuid(), PowerId.ICE_EMPEROR) ? 13.0 : 10.0;
        Box area = player.getBoundingBox().expand(rad);
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, area, e -> CombatUtil.canHarm(player, e))) {
            if (target.getEntityPos().distanceTo(player.getEntityPos()) > rad) continue;
            target.damage(world, world.getDamageSources().indirectMagic(player, player), 4.0f);
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, cfg.freezeDurationTicks + 40, 3));
            FreezeSystem.freeze(target, FreezeSystem.Source.ICE_EMPEROR, cfg.freezeDurationTicks);
            // Temporary unbreakable packed-ice prison around target feet/torso (no Silk Touch dupe)
            BlockPos bp = target.getBlockPos();
            for (int dy = 0; dy <= 1; dy++) {
                placePrisonIce(world, bp.add(1, dy, 0), cfg.freezeDurationTicks);
                placePrisonIce(world, bp.add(-1, dy, 0), cfg.freezeDurationTicks);
                placePrisonIce(world, bp.add(0, dy, 1), cfg.freezeDurationTicks);
                placePrisonIce(world, bp.add(0, dy, -1), cfg.freezeDurationTicks);
            }
        }
        CooldownSystem.get(world.getServer()).set(player.getUuid(), CD_ABS_ZERO, cfg.absoluteZeroCooldownTicks);
        VfxSystem.shockwave(world, "frost", ParticleTypes.SNOWFLAKE, ParticleTypes.CLOUD, player.getEntityPos().add(0, 0.3, 0), rad, 40);
        VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 1.3f, 0.6f);
        player.sendMessage(Text.literal("ABSOLUTE ZERO!").formatted(Formatting.AQUA, Formatting.BOLD), true);
    }

    private void castIceMeteor(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        PowerConfigs.IceEmperor cfg = YPConfig.get().powers.iceEmperor;
        HitResult hit = player.raycast(48.0, 0.0f, false);
        Vec3d impact = hit.getPos();

        double r = cfg.meteorRadius;
        Box box = Box.of(impact, r * 2.0, r * 2.0, r * 2.0);
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, box, e -> CombatUtil.canHarm(player, e))) {
            if (target.getEntityPos().distanceTo(impact) > r) continue;
            target.damage(world, world.getDamageSources().indirectMagic(player, player), (float) cfg.meteorDamage);
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, cfg.meteorEffectDurationTicks, 3));
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, Math.min(80, cfg.meteorEffectDurationTicks), 0));
            FreezeSystem.freeze(target, FreezeSystem.Source.ICE_EMPEROR, Math.min(60, cfg.meteorEffectDurationTicks));
        }

        // Temporary snow/ice patch around impact center
        BlockPos center = BlockPos.ofFloored(impact);
        int iceR = 6;
        for (int dx = -iceR; dx <= iceR; dx++) {
            for (int dz = -iceR; dz <= iceR; dz++) {
                if (dx * dx + dz * dz > iceR * iceR) continue;
                BlockPos ground = center.add(dx, -1, dz);
                if (!world.getBlockState(ground).isAir()) {
                    placeTempIce(world, ground, cfg.meteorIceDurationTicks, "ice_meteor");
                }
            }
        }

        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 200, 1));
        CooldownSystem.get(world.getServer()).set(player.getUuid(), CD_METEOR, cfg.meteorCooldownTicks);
        VfxSystem.flash(world, impact.add(0, 1.0, 0));
        VfxSystem.lightPillar(world, "frost", ParticleTypes.SNOWFLAKE, impact, 24.0, 36);
        VfxSystem.shockwave(world, "frost", ParticleTypes.SNOWFLAKE, ParticleTypes.EXPLOSION, impact.add(0, 0.4, 0), 12.0, 40);
        VfxSystem.playSound(world, impact, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 1.8f, 0.7f);
        player.sendMessage(Text.literal("ICE METEOR IMPACT!").formatted(Formatting.AQUA, Formatting.BOLD), true);
    }

    private void summonFrostGuards(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        MinecraftServer server = world.getServer();
        PowerConfigs.IceEmperor cfg = YPConfig.get().powers.iceEmperor;
        int guardCap = Math.max(2, cfg.guardCount * 2);
        int currentGuards = SummonSystem.countActive(server, player.getUuid(), CAT_GUARD);
        if (currentGuards >= guardCap) {
            player.sendMessage(Text.literal("Active Frost Guard cap reached (" + guardCap + ").").formatted(Formatting.YELLOW), true);
            return;
        }
        int toSpawn = Math.min(cfg.guardCount, guardCap - currentGuards);
        if (toSpawn <= 0) return;
        EnergySystem energy = EnergySystem.get(server);
        double cost = YPConfig.get().energy.defaultTertiaryCost;
        boolean testMode = com.yppowers.system.TestModeSystem.isEnabled(player.getUuid());

        boolean lowEnergy = !testMode && energy.getEnergy(player.getUuid()) + 1.0e-6 < cost;
        if (lowEnergy) {
            energy.drainAll(player);
            player.sendMessage(Text.literal("Insufficient Energy! Weakened Frost Guards answer — they may turn rogue!").formatted(Formatting.YELLOW), true);
        } else if (!testMode) {
            energy.trySpend(player, cost, "Frost Guards");
        }

        for (int i = 0; i < toSpawn; i++) {
            PolarBearEntity bear = EntityType.POLAR_BEAR.create(world, SpawnReason.TRIGGERED);
            if (bear == null) continue;
            boolean rogue = lowEnergy && (world.random.nextDouble() * 100.0 < cfg.guardHostileChancePercent);
            bear.refreshPositionAndAngles(player.getX() + (i == 0 ? 1.5 : -1.5), player.getY(), player.getZ() + 1.5, player.getYaw(), 0.0f);
            bear.setCustomName(Text.literal((rogue ? "Rogue " : "") + "Frost Guard · " + player.getName().getString())
                    .formatted(rogue ? Formatting.RED : Formatting.AQUA));
            bear.setCustomNameVisible(true);
            bear.setPersistent();
            if (lowEnergy) {
                var spd = bear.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
                if (spd != null) spd.setBaseValue(spd.getBaseValue() * cfg.guardLowEnergySpeedMultiplier);
                var atk = bear.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE);
                if (atk != null) atk.setBaseValue(atk.getBaseValue() * cfg.guardLowEnergyDamageMultiplier);
            }
            world.spawnEntity(bear);
            SummonSystem.register(bear, player.getUuid(), CAT_GUARD, 2400, rogue);
            VfxSystem.risingHelix(world, ParticleTypes.SNOWFLAKE, bear.getEntityPos(), 1.2, 2.2, 16);
        }
        CooldownSystem.get(server).set(player.getUuid(), CD_GUARDS, cfg.guardCooldownTicks);
        VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.ENTITY_POLAR_BEAR_WARNING, SoundCategory.PLAYERS, 1.1f, 0.9f);
    }

    private void castHeatBlast(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        MinecraftServer server = world.getServer();
        PowerConfigs.IceEmperor cfg = YPConfig.get().powers.iceEmperor;
        if (!com.yppowers.system.TestModeSystem.isEnabled(player.getUuid())) {
            EnergySystem.get(server).drainAll(player);
            CooldownSystem.get(server).setPersistent(player.getUuid(), CD_HEAT_LOCKOUT, cfg.heatBlastLockoutTicks);
        }

        Box area = player.getBoundingBox().expand(cfg.heatBlastRadius);
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, area, e -> CombatUtil.canHarm(player, e))) {
            if (target.getEntityPos().distanceTo(player.getEntityPos()) > cfg.heatBlastRadius) continue;
            target.setOnFireFor(cfg.heatBlastFireSeconds);
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, cfg.heatBlastSlownessTicks, cfg.heatBlastSlownessAmplifier));
            target.damage(world, world.getDamageSources().indirectMagic(player, player), 6.0f);
        }
        VfxSystem.shockwave(world, ParticleTypes.FLAME, ParticleTypes.LAVA, player.getEntityPos().add(0, 0.5, 0), cfg.heatBlastRadius, 40);
        VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 1.6f, 0.6f);
        int lockSeconds = Math.max(1, cfg.heatBlastLockoutTicks / 20);
        player.sendMessage(Text.literal("HEAT BLAST! All Energy spent — Ice Emperor locked for " + lockSeconds + "s.").formatted(Formatting.GOLD, Formatting.BOLD), true);
    }

    @Override
    public void onAnyMobKilled(ServerWorld world, MobEntity victim, DamageSource source) {
        if (!SummonSystem.hasCategory(victim, CAT_GUARD) || SummonSystem.isRogue(victim)) return;
        UUID ownerId = SummonSystem.getOwnerUuid(victim);
        if (ownerId == null || world.getServer() == null) return;
        ServerPlayerEntity owner = world.getServer().getPlayerManager().getPlayer(ownerId);
        double backlash = YPConfig.get().powers.iceEmperor.guardDeathDamage;
        if (owner != null && owner.isAlive() && backlash > 0.0 && owner.getEntityWorld() instanceof ServerWorld ownerWorld) {
            // Use magic() instead of freeze() so Ice Emperor's own IS_FREEZING immunity doesn't zero backlash!
            owner.damage(ownerWorld, ownerWorld.getDamageSources().magic(), (float) backlash);
            owner.sendMessage(Text.literal("A Frost Guard fell — you feel the chilling backlash!").formatted(Formatting.RED), true);
        }
    }

    @Override
    public float modifyIncomingDamage(ServerPlayerEntity player, DamageSource source, float amount) {
        if (source.isIn(DamageTypeTags.IS_FREEZING)) return 0.0f;
        if (source.isIn(DamageTypeTags.IS_FIRE)) return amount * 1.30f;
        return amount;
    }

    @Override
    public boolean isDamageImmune(ServerPlayerEntity player, DamageSource source) {
        return source.isIn(DamageTypeTags.IS_FREEZING);
    }

    @Override
    public float modifyOutgoingDamage(ServerPlayerEntity attacker, Entity target, DamageSource source, float amount) {
        MinecraftServer lockoutServer = attacker.getEntityWorld().getServer();
        if (lockoutServer != null && CooldownSystem.get(lockoutServer).isOnCooldown(attacker.getUuid(), CD_HEAT_LOCKOUT)) {
            return amount;
        }
        PowerConfigs.IceEmperor cfg = YPConfig.get().powers.iceEmperor;
        float result = amount;
        if (isKitEnabled(attacker) && attacker.getEntityWorld() instanceof ServerWorld world) {
            var below = world.getBlockState(attacker.getBlockPos().down());
            if (below.isOf(Blocks.ICE) || below.isOf(Blocks.PACKED_ICE) || below.isOf(Blocks.BLUE_ICE) || below.isOf(Blocks.FROSTED_ICE)) {
                result *= 1.20f;
            }
        }
        if (cfg.formsEnabled && isKitEnabled(attacker)) {
            IceForm form = formHandler.getForm(attacker);
            if (form == IceForm.ARMOURED) result *= (float) cfg.armouredOutgoingDamageMultiplier;
            else if (form == IceForm.ASSASSIN && CombatUtil.isVanillaMeleeActive(attacker.getUuid())) {
                result *= (float) cfg.assassinMeleeDamageMultiplier;
            }
        }
        return result;
    }

    @Override
    public void onPlayerTick(ServerPlayerEntity player) {
        if (!player.isAlive() || player.isSpectator()) {
            formHandler.clearAttributes(player);
            formHandler.syncActive(player, false);
            return;
        }
        player.setFrozenTicks(0);
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        boolean lockedOrGrace = com.yppowers.system.GraceSystem.isActive(world.getServer())
                || CooldownSystem.get(world.getServer()).isOnCooldown(player.getUuid(), CD_HEAT_LOCKOUT);
        boolean enabled = isKitEnabled(player) && !lockedOrGrace;
        formHandler.tickForm(player, enabled);
        if (!enabled) return;

        // Nether Weakness
        if (world.getRegistryKey() == World.NETHER) {
            StatusEffectInstance weak = player.getStatusEffect(StatusEffects.WEAKNESS);
            if (weak == null || weak.getDuration() <= 10) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 40, 0, false, false));
            }
        }

        PowerConfigs.IceEmperor cfg = YPConfig.get().powers.iceEmperor;
        int tick = world.getServer().getTicks();

        // Sprint packed-ice trail (unbreakable temp block, no Silk Touch dupe)
        if (player.isSprinting() && player.isOnGround() && (formHandler.getForm(player) != IceForm.ASSASSIN || cfg.assassinIceTrailEnabled)) {
            BlockPos under = player.getBlockPos().down();
            var underState = world.getBlockState(under);
            if (underState.isFullCube(world, under) && underState.isSideSolidFullSquare(world, under, Direction.UP)
                    && underState.getFluidState().isEmpty() && !underState.isAir()) {
                placeTempIce(world, under, 80, "ice_trail");
            }
        }

        // Glacial Aura: freeze nearby still source water & extinguish fire every 5 ticks
        if (tick % 5 == 0) {
            int r = (int) Math.ceil(cfg.auraRadius);
            BlockPos center = player.getBlockPos();
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dz * dz > r * r) continue;
                    BlockPos p = center.add(dx, -1, dz);
                    var st = world.getBlockState(p);
                    if (st.isOf(Blocks.WATER) && st.getFluidState().isStill()
                            && com.yppowers.power.timewarper.TimeDomainManager.mayModifyBlock(world, p)) {
                        TempBlockSystem.setTemporary(world, p, Blocks.FROSTED_ICE.getDefaultState(), 100, "ice_aura_water", true, null);
                    }
                    BlockPos above = center.add(dx, 0, dz);
                    if (world.getBlockState(above).isOf(Blocks.FIRE)
                            && com.yppowers.power.timewarper.TimeDomainManager.mayModifyBlock(world, above)) {
                        world.setBlockState(above, Blocks.AIR.getDefaultState());
                    }
                }
            }
        }

        // Glacial Aura frost damage to nearby hostile mobs
        if (tick % Math.max(5, cfg.auraFreezeDamageIntervalTicks) == 0) {
            Box area = player.getBoundingBox().expand(cfg.auraRadius);
            for (LivingEntity mob : world.getEntitiesByClass(LivingEntity.class, area,
                    e -> e instanceof Monster && CombatUtil.canHarm(player, e))) {
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 50, 1));
                mob.damage(world, world.getDamageSources().indirectMagic(player, player), (float) cfg.auraFreezeDamage);
            }
        }
    }

    @Override
    public void onAssign(ServerPlayerEntity player) {
        setKitEnabled(player, true);
        boolean active = isFormActive(player);
        if (active) formHandler.applyAttributes(player, formHandler.getForm(player));
        else formHandler.clearAttributes(player);
        formHandler.syncActive(player, active);
    }

    @Override
    public void onJoin(ServerPlayerEntity player) {
        boolean active = isFormActive(player);
        if (active) formHandler.applyAttributes(player, formHandler.getForm(player));
        else formHandler.clearAttributes(player);
        formHandler.syncActive(player, active);
    }

    @Override
    public void onAnyPlayerJoin(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return;
        PlayerDataStore store = PlayerDataStore.get(server);
        for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
            if (store.hasPower(other, PowerId.ICE_EMPEROR)) {
                boolean active = formHandler.isActiveSynced(other);
                YPNetworking.sendIceEmperorForm(player, other.getUuid().toString(),
                        active ? formHandler.getForm(other).name() : "", active);
            }
        }
    }

    @Override
    public void onRespawn(ServerPlayerEntity newPlayer, ServerPlayerEntity oldPlayer) {
        boolean active = isFormActive(newPlayer);
        if (active) formHandler.applyAttributes(newPlayer, formHandler.getForm(newPlayer));
        else formHandler.clearAttributes(newPlayer);
        formHandler.syncActive(newPlayer, active);
    }

    @Override
    public void onDisconnect(ServerPlayerEntity player) {
        formHandler.clearAttributes(player);
        formHandler.syncActive(player, false);
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server != null) {
            YPNetworking.broadcastIceEmperorForm(server, player, "", false);
        }
    }

    @Override
    public void onGrimoireSuspend(ServerPlayerEntity player) {
        formHandler.clearAttributes(player);
        formHandler.syncActive(player, false);
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server != null) {
            SummonSystem.discardCategory(server, player.getUuid(), CAT_GUARD);
            YPNetworking.broadcastIceEmperorForm(server, player, "", false);
        }
    }

    @Override
    public void onGrimoireResume(ServerPlayerEntity player) {
        boolean active = isFormActive(player);
        if (active) formHandler.applyAttributes(player, formHandler.getForm(player));
        else formHandler.clearAttributes(player);
        formHandler.syncActive(player, active);
    }

    @Override
    public void onRemove(ServerPlayerEntity player) {
        formHandler.clearAttributes(player);
        formHandler.syncActive(player, false);
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server != null) {
            SummonSystem.discardCategory(server, player.getUuid(), CAT_GUARD);
            YPNetworking.broadcastIceEmperorForm(server, player, "", false);
        }
    }

    @Override
    public void onConfigReload(ServerPlayerEntity player) {
        boolean active = isFormActive(player);
        if (active) formHandler.applyAttributes(player, formHandler.getForm(player));
        else formHandler.clearAttributes(player);
        formHandler.syncActive(player, active);
    }

    @Override
    public void onServerStopped(MinecraftServer server) {
        formHandler.clearSyncState();
    }

    private static void placePrisonIce(ServerWorld world, BlockPos pos, int ticks) {
        var state = world.getBlockState(pos);
        if (state.isAir() || state.isReplaceable()) {
            placeTempIce(world, pos, ticks, "ice_prison");
        }
    }

    private static void placeTempIce(ServerWorld world, BlockPos pos, int ticks, String tag) {
        if (!world.getWorldBorder().contains(pos)) return;
        if (!world.isChunkLoaded(pos)) return;
        if (TempBlockSystem.isTracked(world, pos)) return;
        var state = world.getBlockState(pos);
        if (TempBlockSystem.isProtectedBlock(world, pos, state)) return;
        if (com.yppowers.power.timewarper.TimeDomainManager.mayModifyBlock(world, pos)) {
            TempBlockSystem.setTemporary(world, pos, Blocks.PACKED_ICE.getDefaultState(), ticks, tag, true, null);
        }
    }

    private boolean isKitEnabled(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return true;
        return PlayerDataStore.get(server).getPowerNbt(player.getUuid(), PowerId.ICE_EMPEROR).getBoolean(NBT_ENABLED, true);
    }

    private void setKitEnabled(ServerPlayerEntity player, boolean enabled) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return;
        PlayerDataStore store = PlayerDataStore.get(server);
        store.getPowerNbt(player.getUuid(), PowerId.ICE_EMPEROR).putBoolean(NBT_ENABLED, enabled);
        store.markDirty();
    }
}
