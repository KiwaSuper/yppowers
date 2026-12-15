package com.yppowers.artifact;

import com.yppowers.config.ArtifactConfig;
import com.yppowers.config.YPConfig;
import com.yppowers.system.AllianceSystem;
import com.yppowers.system.CombatUtil;
import com.yppowers.system.GraceSystem;
import com.yppowers.system.SummonSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;

/**
 * Clean Gauntlet of Darkness subsystem:
 * - Passive Darkness aura marks nearby monsters as Blackened, buffing them and preventing them from targeting the bearer or allies.
 * - Grants outgoing melee damage bonus while carried in hand.
 */
public final class GauntletSystem {
    public static final String BLACKENED_MOB_TAG = "yppowers_gauntlet_darkness_blackened";

    private GauntletSystem() {}

    public static boolean hasGauntlet(ServerPlayerEntity player) {
        if (player == null) return false;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (ArtifactSpawnSystem.isGauntlet(stack) && ArtifactSpawnSystem.isCurrentGeneration(server, stack)) return true;
        }
        return false;
    }

    public static boolean isHoldingGauntlet(ServerPlayerEntity player) {
        if (player == null) return false;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        ItemStack main = player.getMainHandStack();
        ItemStack off = player.getOffHandStack();
        return (ArtifactSpawnSystem.isGauntlet(main) && ArtifactSpawnSystem.isCurrentGeneration(server, main))
                || (ArtifactSpawnSystem.isGauntlet(off) && ArtifactSpawnSystem.isCurrentGeneration(server, off));
    }

    public static boolean isBlackened(MobEntity mob) {
        return mob != null && mob.getCommandTags().contains(BLACKENED_MOB_TAG);
    }

    public static boolean shouldMobIgnoreBearer(ServerPlayerEntity player, MobEntity mob) {
        if (player == null || mob == null || !isBlackened(mob)) return false;
        if (hasGauntlet(player)) return true;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        AllianceSystem alliances = AllianceSystem.get(server);
        for (ServerPlayerEntity bearer : server.getPlayerManager().getPlayerList()) {
            if (hasGauntlet(bearer) && alliances.isAlly(bearer, player)) return true;
        }
        return false;
    }

    public static float modifyOutgoingDamage(ServerPlayerEntity attacker, float amount) {
        if (attacker == null || !CombatUtil.isVanillaMeleeActive(attacker.getUuid())) return amount;
        if (!isHoldingGauntlet(attacker)) return amount;
        return (float) (amount * YPConfig.get().artifacts.gauntletDamageBonusMultiplier);
    }

    public static void serverTick(MinecraftServer server) {
        if (server == null || server.getTicks() % 10 != 0) return;
        ArtifactConfig cfg = YPConfig.get().artifacts;
        boolean grace = GraceSystem.isActive(server);
        double r = cfg.gauntletInfluenceRadius;

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!player.isAlive() || player.isSpectator() || !hasGauntlet(player)) continue;
            if (!(player.getEntityWorld() instanceof ServerWorld world)) continue;

            VfxSystem.burst(world, "soul", ParticleTypes.SMOKE, player.getEntityPos().add(0, 0.9, 0), 3, 0.4, 0.02);
            if (grace) continue;

            Box box = player.getBoundingBox().expand(r);
            int affected = 0;
            for (MobEntity mob : world.getEntitiesByClass(MobEntity.class, box,
                    m -> m.isAlive() && m instanceof Monster && SummonSystem.getOwnerUuid(m) == null)) {
                if (affected >= cfg.gauntletMaxBlackenedMobsPerTick) break;
                if (mob.squaredDistanceTo(player) > r * r) continue;
                mob.addCommandTag(BLACKENED_MOB_TAG);
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 60, 0, false, false));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 60, 0, false, false));
                if (mob.getTarget() instanceof ServerPlayerEntity target && shouldMobIgnoreBearer(target, mob)) {
                    mob.setTarget(null);
                }
                affected++;
            }
        }
    }
}
