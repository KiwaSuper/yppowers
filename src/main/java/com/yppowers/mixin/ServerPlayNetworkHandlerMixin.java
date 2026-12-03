package com.yppowers.mixin;

import com.yppowers.system.FreezeSystem;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerPlayNetworkHandlerMixin {
    @Shadow public ServerPlayerEntity player;

    @Shadow
    public abstract void requestTeleport(double x, double y, double z, float yaw, float pitch);

    @Inject(method = "onPlayerMove",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/network/NetworkThreadUtils;forceMainThread(Lnet/minecraft/network/packet/Packet;Lnet/minecraft/network/listener/PacketListener;Lnet/minecraft/server/world/ServerWorld;)V",
                    shift = At.Shift.AFTER),
            cancellable = true)
    private void yppowers$lockFrozenPlayerMovement(PlayerMoveC2SPacket packet, CallbackInfo ci) {
        if (this.player == null || !FreezeSystem.isFrozen(this.player)) return;
        FreezeSystem.FrozenAnchor anchor = FreezeSystem.getAnchor(this.player.getUuid());
        if (anchor != null && this.player.getEntityWorld().getRegistryKey().equals(anchor.worldKey())) {
            double px = packet.getX(this.player.getX());
            double py = packet.getY(this.player.getY());
            double pz = packet.getZ(this.player.getZ());
            double dx = px - anchor.x();
            double dy = py - anchor.y();
            double dz = pz - anchor.z();
            if (dx * dx + dy * dy + dz * dz > 0.0025) {
                this.requestTeleport(anchor.x(), anchor.y(), anchor.z(), anchor.yaw(), anchor.pitch());
            }
        }
        ci.cancel();
    }
}
