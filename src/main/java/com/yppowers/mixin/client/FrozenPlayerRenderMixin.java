package com.yppowers.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.yppowers.client.ClientState;
import com.yppowers.client.render.FrozenRenderContext;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(LivingEntityRenderer.class)
public abstract class FrozenPlayerRenderMixin {
    @WrapMethod(method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V")
    private void yppowers$wrapFrozenContext(LivingEntityRenderState state, MatrixStack matrices,
                                            OrderedRenderCommandQueue queue, CameraRenderState cameraState,
                                            Operation<Void> original) {
        boolean frozen = state instanceof PlayerEntityRenderState ps && ClientState.timeStoppedPlayerIds.contains(ps.id);
        FrozenRenderContext.pushFrozen(frozen);
        try {
            original.call(state, matrices, queue, cameraState);
        } finally {
            FrozenRenderContext.popFrozen();
        }
    }

    @Inject(method = "getMixColor(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;)I",
            at = @At("RETURN"), cancellable = true)
    private void yppowers$tintFrozenBody(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
        if (state instanceof PlayerEntityRenderState ps && ClientState.timeStoppedPlayerIds.contains(ps.id)) {
            cir.setReturnValue(FrozenPlayerFeatureTintMixin.tintFrozen(cir.getReturnValue()));
        }
    }
}
