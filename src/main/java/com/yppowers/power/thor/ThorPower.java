package com.yppowers.power.thor;

import com.yppowers.config.PowerConfigs;
import com.yppowers.config.YPConfig;
import com.yppowers.core.AbilitySpec;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.Power;
import com.yppowers.core.PowerId;
import com.yppowers.item.ItemMarkerUtil;
import com.yppowers.item.ThorMaceHook;
import com.yppowers.progression.AwakeningSystem;
import com.yppowers.system.CombatUtil;
import com.yppowers.system.CooldownSystem;
import com.yppowers.system.EnergySystem;
import com.yppowers.system.GraceSystem;
import com.yppowers.system.SoulboundItemSystem;
import com.yppowers.system.TestModeSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Unit;
import net.minecraft.util.math.Box;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Thor: Unbreakable soulbound mace with hold-right-click Riptide III anywhere,
 * lightning on melee hit, lightning immunity, and permanent Speed II.
 */
public final class ThorPower extends Power {
    public static final String MACE_FLAG = "YPThorMace";
    private static final String SOULBOUND_TAG = "thor_mace";
    private static final int SPEED_AMPLIFIER = 1;
    private static final long LIGHTNING_HIT_COOLDOWN_TICKS = 10L;

    private final Map<UUID, Long> lastLightningHitTick = new HashMap<>();

    @Override
    public PowerId id() {
        return PowerId.THOR;
    }

    @Override
    public boolean hasActiveAwakening() {
        return true;
    }

    @Override
    public void onAwakeningActivate(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        var cfg = YPConfig.get().awakenings;
        Box area = player.getBoundingBox().expand(24.0);
        List<LivingEntity> targets = world.getEntitiesByClass(LivingEntity.class, area, e -> CombatUtil.canHarm(player, e));
        int strikes = Math.max(1, cfg.thorStormStrikes);

        if (targets.isEmpty()) {
            for (int i = 0; i < 4; i++) {
                double ang = (Math.PI * 0.5) * i;
                spawnCosmeticBolt(world, player.getX() + Math.cos(ang) * 5.0, player.getY(), player.getZ() + Math.sin(ang) * 5.0);
            }
        } else {
            for (int i = 0; i < strikes; i++) {
                LivingEntity t = targets.get(i % targets.size());
                if (!t.isAlive()) continue;
                spawnCosmeticBolt(world, t.getX(), t.getY(), t.getZ());
                int savedRegen = t.timeUntilRegen;
                t.timeUntilRegen = 0;
                try {
                    t.damage(world, world.getDamageSources().indirectMagic(player, player), (float) cfg.thorStormDamage);
                } finally {
                    if (t.isAlive()) {
                        t.timeUntilRegen = Math.max(t.timeUntilRegen, savedRegen);
                    }
                }
                VfxSystem.burst(world, ParticleTypes.ELECTRIC_SPARK, t.getEntityPos().add(0, 1.0, 0), 16, 0.5, 0.12);
            }
        }
        if (!TestModeSystem.isEnabled(player.getUuid())) {
            CooldownSystem.get(world.getServer()).setPersistent(player.getUuid(), awakeningCooldownKey(), cfg.thorCooldownSeconds * 20);
        }
        VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.WEATHER, 1.8f, 0.85f);
        player.sendMessage(Text.literal("STORMBREAKER CALL!").formatted(Formatting.GOLD, Formatting.BOLD), true);
    }

    private static void spawnCosmeticBolt(ServerWorld world, double x, double y, double z) {
        LightningEntity lightning = EntityType.LIGHTNING_BOLT.create(world, SpawnReason.TRIGGERED);
        if (lightning != null) {
            lightning.setCosmetic(true);
            lightning.refreshPositionAfterTeleport(x, y, z);
            world.spawnEntity(lightning);
        }
    }

    @Override
    public List<AbilitySpec> hudAbilities(ServerPlayerEntity player) {
        return List.of();
    }

    @Override
    public String hudStatusChip(ServerPlayerEntity player) {
        return "Riptide Mace • Speed II";
    }

    @Override
    public void onAssign(ServerPlayerEntity player) {
        ensureMace(player);
        ensureSpeed(player);
    }

    @Override
    public void onJoin(ServerPlayerEntity player) {
        ensureMace(player);
        ensureSpeed(player);
    }

    @Override
    public void onRespawn(ServerPlayerEntity newPlayer, ServerPlayerEntity oldPlayer) {
        ensureMace(newPlayer);
        ensureSpeed(newPlayer);
    }

    @Override
    public void onPlayerTick(ServerPlayerEntity player) {
        ensureSpeed(player);
    }

    @Override
    public void onRemove(ServerPlayerEntity player) {
        lastLightningHitTick.remove(player.getUuid());
        removeManagedSpeed(player);
    }

    @Override
    public void onDisconnect(ServerPlayerEntity player) {
        lastLightningHitTick.remove(player.getUuid());
    }

    @Override
    public void onGrimoireSuspend(ServerPlayerEntity player) {
        lastLightningHitTick.remove(player.getUuid());
        removeManagedSpeed(player);
    }

    @Override
    public void onGrimoireResume(ServerPlayerEntity player) {
        ensureMace(player);
        ensureSpeed(player);
    }

    @Override
    public void onConfigReload(ServerPlayerEntity player) {
        ItemStack existing = SoulboundItemSystem.find(player, PowerId.THOR, SOULBOUND_TAG);
        if (!existing.isEmpty()) {
            applyEnchantments(player, existing);
            player.currentScreenHandler.sendContentUpdates();
        }
    }

    @Override
    public void onServerStopped(MinecraftServer server) {
        lastLightningHitTick.clear();
    }

    @Override
    public boolean isLightningImmune(ServerPlayerEntity player) {
        return true;
    }

    @Override
    public boolean shouldPreventDrop(ServerPlayerEntity player, ItemStack stack) {
        return ThorMaceHook.isThorMace(stack);
    }

    @Override
    public void onDeath(ServerPlayerEntity player) {
        if (player.getAttacker() instanceof ServerPlayerEntity killer && killer != player) {
            AwakeningSystem.grantAdvancement(player, "balright_bro");
        }
    }

    @Override
    public void onAttack(ServerPlayerEntity attacker, Entity target) {
        if (!YPConfig.get().powers.thor.lightningOnHit) return;
        if (!ThorMaceHook.isThorMace(attacker.getMainHandStack())) return;
        if (!(target instanceof LivingEntity living) || !CombatUtil.canHarm(attacker, living)) return;
        if (!(attacker.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        MinecraftServer server = world.getServer();
        if (EnergySystem.get(server).isBleeding(attacker.getUuid())) return;
        if (isLightningImmune(living, server)) return;

        long now = server.getTicks();
        Long prev = lastLightningHitTick.get(attacker.getUuid());
        if (prev != null && now - prev < LIGHTNING_HIT_COOLDOWN_TICKS) return;
        lastLightningHitTick.put(attacker.getUuid(), now);

        spawnCosmeticBolt(world, living.getX(), living.getY(), living.getZ());
        float dmg = AwakeningSystem.isAwakened(server, attacker.getUuid(), PowerId.THOR) ? 6.5f : 5.0f;
        int savedRegen = living.timeUntilRegen;
        living.timeUntilRegen = 0;
        try {
            living.damage(world, world.getDamageSources().indirectMagic(attacker, attacker), dmg);
        } finally {
            if (living.isAlive()) {
                living.timeUntilRegen = Math.max(living.timeUntilRegen, savedRegen);
            }
        }
        VfxSystem.burst(world, "spark", ParticleTypes.ELECTRIC_SPARK, living.getEntityPos().add(0, 1.0, 0), 14, 0.5, 0.15);
    }

    private void ensureMace(ServerPlayerEntity player) {
        ItemStack stack = SoulboundItemSystem.ensureEquippedOrPresent(player, PowerId.THOR, SOULBOUND_TAG, () -> {
            ItemStack mace = new ItemStack(Items.MACE);
            ItemMarkerUtil.setFlag(mace, MACE_FLAG, true);
            applyEnchantments(player, mace);
            return mace;
        });
        if (!stack.isEmpty()) {
            applyEnchantments(player, stack);
            player.currentScreenHandler.sendContentUpdates();
        }
    }

    private static void applyEnchantments(ServerPlayerEntity player, ItemStack mace) {
        PowerConfigs.Thor cfg = YPConfig.get().powers.thor;
        ItemMarkerUtil.setFlag(mace, MACE_FLAG, true);
        mace.remove(DataComponentTypes.CUSTOM_NAME);
        mace.set(DataComponentTypes.UNBREAKABLE, Unit.INSTANCE);
        mace.setDamage(0);

        var reg = player.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT);
        mace.set(DataComponentTypes.ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT);
        EnchantmentHelper.apply(mace, builder -> {
            if (cfg.maceDensityLevel > 0) builder.add(reg.getOrThrow(Enchantments.DENSITY), cfg.maceDensityLevel);
            if (cfg.maceWindBurstLevel > 0) builder.add(reg.getOrThrow(Enchantments.WIND_BURST), cfg.maceWindBurstLevel);
            if (cfg.maceFireAspectLevel > 0) builder.add(reg.getOrThrow(Enchantments.FIRE_ASPECT), cfg.maceFireAspectLevel);
            builder.add(reg.getOrThrow(Enchantments.VANISHING_CURSE), 1);
            builder.add(reg.getOrThrow(Enchantments.MENDING), 1);
            if (cfg.maceUnbreakingLevel > 0) builder.add(reg.getOrThrow(Enchantments.UNBREAKING), cfg.maceUnbreakingLevel);
        });
    }

    private static void ensureSpeed(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server != null && GraceSystem.isActive(server)) {
            removeManagedSpeed(player);
            return;
        }
        StatusEffectInstance current = player.getStatusEffect(StatusEffects.SPEED);
        if (current == null || current.getAmplifier() < SPEED_AMPLIFIER) {
            player.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.SPEED, StatusEffectInstance.INFINITE, SPEED_AMPLIFIER, false, false, true));
        }
    }

    private static boolean isLightningImmune(LivingEntity target, MinecraftServer server) {
        if (!(target instanceof ServerPlayerEntity sp) || server == null || GraceSystem.isActive(server)) return false;
        Power power = PlayerDataStore.get(server).getPower(sp);
        return power != null && power.isLightningImmune(sp);
    }

    private static void removeManagedSpeed(ServerPlayerEntity player) {
        StatusEffectInstance current = player.getStatusEffect(StatusEffects.SPEED);
        if (current != null && current.getDuration() == StatusEffectInstance.INFINITE
                && current.getAmplifier() == SPEED_AMPLIFIER) {
            player.removeStatusEffect(StatusEffects.SPEED);
        }
    }
}
