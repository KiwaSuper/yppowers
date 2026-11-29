package com.yppowers.mixin;

import com.yppowers.artifact.GauntletSystem;
import com.yppowers.artifact.GrimoireSystem;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.Power;
import com.yppowers.system.AllianceSystem;
import com.yppowers.system.CombatTagSystem;
import com.yppowers.system.CombatUtil;
import com.yppowers.system.FreezeSystem;
import com.yppowers.system.GraceSystem;
import com.yppowers.system.SummonSystem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayDeque;
import java.util.Deque;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Unique
    private static final ThreadLocal<Deque<DamageSource>> YPPOWERS_SOURCE_STACK =
            ThreadLocal.withInitial(ArrayDeque::new);

    @Unique
    private Power yppowers$getActivePower() {
        if (((Object) this) instanceof ServerPlayerEntity player && player.getEntityWorld().getServer() != null) {
            if (GrimoireSystem.isSkillsetActive(player)) return null;
            return PlayerDataStore.get(player.getEntityWorld().getServer()).getPower(player);
        }
        return null;
    }

    @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private void yppowers$preDamage(ServerWorld world, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity target = (LivingEntity) (Object) this;
        MinecraftServer server = world.getServer();

        if (FreezeSystem.shouldResetHurtInvulnerability(target)) {
            target.timeUntilRegen = 0;
            target.hurtTime = 0;
            target.maxHurtTime = 0;
        }

        // Defensive elemental immunities cancel completely (no hurt flash, knockback, or aggro)
        if (target instanceof ServerPlayerEntity targetPlayer && server != null) {
            Power defenderPower = yppowers$getActivePower();
            if (defenderPower != null) {
                boolean isLightning = source.isOf(DamageTypes.LIGHTNING_BOLT)
                        || source.isIn(DamageTypeTags.IS_LIGHTNING)
                        || source.getAttacker() instanceof LightningEntity
                        || source.getSource() instanceof LightningEntity;
                if (isLightning && defenderPower.isLightningImmune(targetPlayer)) {
                    cir.setReturnValue(false);
                    return;
                }
                if (!GraceSystem.isActive(server) && defenderPower.isFireImmune(targetPlayer)
                        && source.isIn(DamageTypeTags.IS_FIRE)) {
                    cir.setReturnValue(false);
                    return;
                }
            }
        }

        ServerPlayerEntity resolvedAttacker = server == null ? null : CombatTagSystem.resolvePlayerAttacker(server, source);

        // Grace period protection for PvP and summoned mobs
        if (target instanceof ServerPlayerEntity targetPlayer && server != null && GraceSystem.isActive(server)) {
            if (resolvedAttacker != null && resolvedAttacker != targetPlayer) {
                GraceSystem.notifyPvpBlocked(resolvedAttacker);
                cir.setReturnValue(false);
                return;
            }
            if (source.getAttacker() instanceof MobEntity mob && SummonSystem.getOwnerUuid(mob) != null) {
                cir.setReturnValue(false);
                return;
            }
        }

        // Ally PvP & friendly-minion cancellation (covers melee, projectiles, abilities, lightning channelers)
        if (server != null && !GraceSystem.isActive(server)) {
            if (target instanceof ServerPlayerEntity targetPlayer) {
                if (resolvedAttacker != null && resolvedAttacker != targetPlayer
                        && AllianceSystem.get(server).isAlly(resolvedAttacker, targetPlayer)) {
                    cir.setReturnValue(false);
                    return;
                }
                if (source.getAttacker() != null && CombatUtil.isFriendlyMinion(targetPlayer, source.getAttacker())) {
                    cir.setReturnValue(false);
                    return;
                }
            } else if (resolvedAttacker != null && CombatUtil.isFriendlyMinion(resolvedAttacker, target)) {
                cir.setReturnValue(false);
                return;
            }
        }

        YPPOWERS_SOURCE_STACK.get().push(source);
    }

    @Inject(method = "damage", at = @At("RETURN"))
    private void yppowers$postDamage(ServerWorld world, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        Deque<DamageSource> stack = YPPOWERS_SOURCE_STACK.get();
        if (!stack.isEmpty()) stack.pop();
        if (Boolean.TRUE.equals(cir.getReturnValue()) && ((Object) this) instanceof ServerPlayerEntity victim) {
            ServerPlayerEntity attacker = CombatTagSystem.resolvePlayerAttacker(world.getServer(), source);
            if (attacker != null && attacker != victim) {
                CombatTagSystem.tagPvp(attacker, victim);
            }
        }
    }

    @ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true)
    private float yppowers$modifyDamage(float amount) {
        LivingEntity target = (LivingEntity) (Object) this;
        if (target.getEntityWorld().isClient()) return amount;
        Deque<DamageSource> stack = YPPOWERS_SOURCE_STACK.get();
        DamageSource source = stack.peek();
        if (source == null) return amount;

        MinecraftServer server = target.getEntityWorld().getServer();
        if (server == null || GraceSystem.isActive(server)) {
            return Math.max(0.0f, amount);
        }

        Entity attackerEntity = source.getAttacker();
        if (attackerEntity instanceof ServerPlayerEntity attacker) {
            amount = GauntletSystem.modifyOutgoingDamage(attacker, amount);
            if (!GrimoireSystem.isSkillsetActive(attacker)) {
                Power attackerPower = PlayerDataStore.get(server).getPower(attacker);
                if (attackerPower != null) {
                    amount = attackerPower.modifyOutgoingDamage(attacker, target, source, amount);
                }
            }
        }

        if (target instanceof ServerPlayerEntity player && player.isAlive()) {
            Power defenderPower = yppowers$getActivePower();
            if (defenderPower != null) {
                amount = defenderPower.modifyIncomingDamage(player, source, amount);
            }
        }

        return Math.max(0.0f, amount);
    }

    @Inject(method = "modifyAppliedDamage(Lnet/minecraft/entity/damage/DamageSource;F)F",
            at = @At("RETURN"), cancellable = true)
    private void yppowers$modifyPostMitigation(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        if (!(((Object) this) instanceof ServerPlayerEntity player)) return;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null || GraceSystem.isActive(server)) return;
        Power power = yppowers$getActivePower();
        if (power == null) return;
        float current = Math.max(0.0f, cir.getReturnValue());
        float modified = Math.max(0.0f, power.modifyPostMitigationDamage(player, source, current));
        if (Float.compare(modified, current) != 0) {
            cir.setReturnValue(modified);
        }
    }

    @ModifyVariable(method = "handleFallDamage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float yppowers$modifyFallMultiplier(float damageMultiplier) {
        if (((Object) this) instanceof ServerPlayerEntity player
                && !GraceSystem.isActive(player.getEntityWorld().getServer())) {
            Power power = yppowers$getActivePower();
            if (power != null) return power.modifyFallDamageMultiplier(player, damageMultiplier);
        }
        return damageMultiplier;
    }

    @Inject(method = "handleFallDamage", at = @At("HEAD"), cancellable = true)
    private void yppowers$handleFallDamage(double fallDistance, float damageMultiplier, DamageSource damageSource,
                                           CallbackInfoReturnable<Boolean> cir) {
        if (((Object) this) instanceof ServerPlayerEntity player
                && !GraceSystem.isActive(player.getEntityWorld().getServer())) {
            Power power = yppowers$getActivePower();
            if (power != null && power.cancelFallDamage(player, (float) fallDistance, damageMultiplier)) {
                cir.setReturnValue(false);
            }
        }
    }

    @Inject(method = "jump", at = @At("TAIL"))
    private void yppowers$onJump(CallbackInfo ci) {
        if (((Object) this) instanceof ServerPlayerEntity player
                && !GraceSystem.isActive(player.getEntityWorld().getServer())) {
            Power power = yppowers$getActivePower();
            if (power != null) power.onJump(player);
        }
    }
}
