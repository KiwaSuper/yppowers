package com.yppowers.mixin;

import com.yppowers.artifact.GrimoireSystem;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.Power;
import com.yppowers.system.AllianceSystem;
import com.yppowers.system.CombatUtil;
import com.yppowers.system.FreezeSystem;
import com.yppowers.system.GraceSystem;
import net.minecraft.component.type.BlocksAttacksComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {
    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void yppowers$preAttack(Entity target, CallbackInfo ci) {
        if (!(((Object) this) instanceof ServerPlayerEntity player)) return;
        if (FreezeSystem.isFrozen(player)) {
            ci.cancel();
            return;
        }
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return;

        if (!GraceSystem.isActive(server) && !GrimoireSystem.isSkillsetActive(player)) {
            Power power = PlayerDataStore.get(server).getPower(player);
            if (power != null && power.onPreAttack(player, target)) {
                ci.cancel();
                return;
            }
        }

        if (target instanceof ServerPlayerEntity targetPlayer) {
            if (GraceSystem.isActive(server)) {
                GraceSystem.notifyPvpBlocked(player);
                ci.cancel();
                return;
            }
            if (AllianceSystem.get(server).isAlly(player, targetPlayer)) {
                ci.cancel();
                return;
            }
        } else if (CombatUtil.isFriendlyMinion(player, target)) {
            ci.cancel();
            return;
        }

        CombatUtil.beginVanillaMelee(player.getUuid());
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void yppowers$afterAttack(Entity target, CallbackInfo ci) {
        if (!(((Object) this) instanceof ServerPlayerEntity player)) return;
        boolean wasMelee = CombatUtil.isVanillaMeleeActive(player.getUuid());
        boolean hitLanded = CombatUtil.didVanillaMeleeHitLand(player.getUuid());
        CombatUtil.endVanillaMelee();
        if (!wasMelee || !hitLanded) return;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null || GraceSystem.isActive(server) || GrimoireSystem.isSkillsetActive(player)) return;
        Power power = PlayerDataStore.get(server).getPower(player);
        if (power != null) power.onAttack(player, target);
    }

    @Redirect(method = "takeShieldHit",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/component/type/BlocksAttacksComponent;applyShieldCooldown(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/entity/LivingEntity;FLnet/minecraft/item/ItemStack;)V"))
    private void yppowers$preventShieldDisable(BlocksAttacksComponent component, ServerWorld world, LivingEntity user,
                                               float disableSeconds, ItemStack stack) {
        if ((Object) this instanceof ServerPlayerEntity player) {
            MinecraftServer server = player.getEntityWorld().getServer();
            if (server != null && !GraceSystem.isActive(server) && !GrimoireSystem.isSkillsetActive(player)) {
                Power power = PlayerDataStore.get(server).getPower(player);
                if (power != null && power.shouldPreventShieldDisable(player)) {
                    return;
                }
            }
        }
        component.applyShieldCooldown(world, user, disableSeconds, stack);
    }
}
