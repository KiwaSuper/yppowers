package com.yppowers.mixin;

import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.Power;
import net.minecraft.entity.player.HungerManager;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HungerManager.class)
public abstract class HungerManagerMixin {
    @Shadow private float exhaustion;

    @Inject(method = "update", at = @At("HEAD"))
    private void yppowers$preventHungerDepletionHead(ServerPlayerEntity player, CallbackInfo ci) {
        if (yppowers$shouldFreezeHunger(player)) {
            this.exhaustion = 0.0f;
        }
    }

    @Inject(method = "update", at = @At("TAIL"))
    private void yppowers$preventHungerDepletionTail(ServerPlayerEntity player, CallbackInfo ci) {
        if (yppowers$shouldFreezeHunger(player)) {
            this.exhaustion = 0.0f;
        }
    }

    private static boolean yppowers$shouldFreezeHunger(ServerPlayerEntity player) {
        if (player == null || player.getEntityWorld().getServer() == null) return false;
        if (com.yppowers.system.GraceSystem.isActive(player.getEntityWorld().getServer())) return false;
        if (com.yppowers.artifact.GrimoireSystem.isSkillsetActive(player)) return false;
        Power power = PlayerDataStore.get(player.getEntityWorld().getServer()).getPower(player);
        return power != null && power.shouldPreventHungerDepletion(player);
    }
}
