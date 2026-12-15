package com.yppowers.mixin;

import com.yppowers.access.FreezeNetworkAccess;
import com.yppowers.system.FreezeSystem;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.VehicleMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.VehicleMoveS2CPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerPlayNetworkHandlerMixin implements FreezeNetworkAccess {

    @Shadow public ServerPlayerEntity player;
    @Shadow private Vec3d requestedTeleportPos;
    @Shadow private boolean floating;
    @Shadow private int floatingTicks;
    @Shadow private boolean vehicleFloating;
    @Shadow private int vehicleFloatingTicks;

    @Shadow
    public abstract void requestTeleport(double x, double y, double z, float yaw, float pitch);

    @Override
    public boolean yppowers$hasPendingTeleport() {
        return this.requestedTeleportPos != null;
    }

    @Override
    public void yppowers$clearFloatingTicks() {
        this.floating = false;
        this.floatingTicks = 0;
        this.vehicleFloating = false;
        this.vehicleFloatingTicks = 0;
    }

    @Inject(method = "onPlayerMove",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/network/NetworkThreadUtils;forceMainThread(Lnet/minecraft/network/packet/Packet;Lnet/minecraft/network/listener/PacketListener;Lnet/minecraft/server/world/ServerWorld;)V",
                    shift = At.Shift.AFTER),
            cancellable = true)
    private void yppowers$lockFrozenPlayerMovement(PlayerMoveC2SPacket packet, CallbackInfo ci) {
        if (this.player == null || !FreezeSystem.isMovementLocked(this.player)) return;
        this.yppowers$clearFloatingTicks();
        FreezeSystem.FrozenAnchor anchor = FreezeSystem.getAnchor(this.player.getUuid());
        if (anchor != null
                && !this.player.hasVehicle()
                && this.player.isAlive()
                && this.player.getEntityWorld().getRegistryKey().equals(anchor.worldKey())
                && this.requestedTeleportPos == null) {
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

    @Inject(method = "onVehicleMove",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/network/NetworkThreadUtils;forceMainThread(Lnet/minecraft/network/packet/Packet;Lnet/minecraft/network/listener/PacketListener;Lnet/minecraft/server/world/ServerWorld;)V",
                    shift = At.Shift.AFTER),
            cancellable = true)
    private void yppowers$lockFrozenVehicleMovement(VehicleMoveC2SPacket packet, CallbackInfo ci) {
        if (this.player == null || !FreezeSystem.isMovementLocked(this.player)) return;
        this.yppowers$clearFloatingTicks();
        Entity root = this.player.getRootVehicle();
        if (root != null && root != this.player && root.getControllingPassenger() == this.player) {
            root.setVelocity(Vec3d.ZERO);
            FreezeSystem.FrozenAnchor anchor = FreezeSystem.getAnchor(this.player.getUuid());
            if (anchor != null && this.player.getEntityWorld().getRegistryKey().equals(anchor.worldKey())) {
                root.refreshPositionAndAngles(anchor.x(), anchor.y(), anchor.z(), root.getYaw(), root.getPitch());
                ((ServerPlayNetworkHandler) (Object) this).sendPacket(VehicleMoveS2CPacket.fromVehicle(root));
            }
        }
        ci.cancel();
    }
}
