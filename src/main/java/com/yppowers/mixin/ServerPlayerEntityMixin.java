package com.yppowers.mixin;

import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.Power;
import com.yppowers.core.PowerId;
import com.yppowers.system.SoulboundItemSystem;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.rule.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin {
    @Unique
    private record KeptSlot(int slot, ItemStack stack) {}

    @Unique
    private final List<KeptSlot> yppowers$keptItems = new ArrayList<>();

    @Unique
    private final List<ItemStack> yppowers$pendingRecovery = new ArrayList<>();

    @Unique
    private static boolean yppowers$isSoulboundOrProtected(ServerPlayerEntity player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (SoulboundItemSystem.isSoulbound(stack)) return true;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        Power power = PlayerDataStore.get(server).getPower(player);
        return power != null && power.shouldPreventDrop(player, stack);
    }

    @Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
    private void yppowers$preventDropSelectedSoulbound(boolean entireStack, CallbackInfo ci) {
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;
        ItemStack main = player.getMainHandStack();
        if (yppowers$isSoulboundOrProtected(player, main)) {
            if (player.currentScreenHandler != null) {
                player.currentScreenHandler.sendContentUpdates();
            }
            ci.cancel();
        }
    }

    @Inject(method = "dropItem(Lnet/minecraft/item/ItemStack;ZZ)Lnet/minecraft/entity/ItemEntity;",
            at = @At("HEAD"), cancellable = true)
    private void yppowers$preventDropSoulbound(ItemStack stack, boolean throwRandomly, boolean retainOwnership,
                                               CallbackInfoReturnable<ItemEntity> cir) {
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;
        if (!player.isAlive() || !yppowers$isSoulboundOrProtected(player, stack)) return;
        ItemStack copy = stack.copy();
        if (!player.getInventory().insertStack(copy)) {
            yppowers$pendingRecovery.add(copy);
        }
        if (player.currentScreenHandler != null) {
            player.currentScreenHandler.sendContentUpdates();
        }
        cir.setReturnValue(null);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void yppowers$drainPendingSoulboundRecovery(CallbackInfo ci) {
        if (yppowers$pendingRecovery.isEmpty()) return;
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;
        if (!player.isAlive()) return;
        MinecraftServer server = player.getEntityWorld().getServer();
        PowerId currentId = server == null ? null : PlayerDataStore.get(server).getPowerId(player.getUuid());
        var it = yppowers$pendingRecovery.iterator();
        boolean changed = false;
        while (it.hasNext()) {
            ItemStack item = it.next();
            if (item.isEmpty()) {
                it.remove();
                continue;
            }
            if (SoulboundItemSystem.isSoulbound(item) && !SoulboundItemSystem.isSoulbound(item, currentId)) {
                it.remove();
                continue;
            }
            if (player.getInventory().insertStack(item)) {
                it.remove();
                changed = true;
            }
        }
        if (changed && player.currentScreenHandler != null) {
            player.currentScreenHandler.sendContentUpdates();
        }
    }

    @Inject(method = "onDeath",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/network/ServerPlayerEntity;drop(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/entity/damage/DamageSource;)V"))
    private void yppowers$keepSoulboundItems(DamageSource source, CallbackInfo ci) {
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;
        yppowers$keptItems.clear();
        var world = player.getEntityWorld();
        MinecraftServer server = world.getServer();
        if (server == null) return;
        if (Boolean.TRUE.equals(world.getGameRules().getValue(GameRules.KEEP_INVENTORY))) {
            return;
        }
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (yppowers$isSoulboundOrProtected(player, stack)) {
                yppowers$keptItems.add(new KeptSlot(i, stack.copy()));
                player.getInventory().setStack(i, ItemStack.EMPTY);
            }
        }
        if (player.currentScreenHandler != null) {
            ItemStack cursor = player.currentScreenHandler.getCursorStack();
            if (yppowers$isSoulboundOrProtected(player, cursor)) {
                yppowers$keptItems.add(new KeptSlot(-1, cursor.copy()));
                player.currentScreenHandler.setCursorStack(ItemStack.EMPTY);
            }
        }
        if (!yppowers$pendingRecovery.isEmpty()) {
            for (ItemStack pending : yppowers$pendingRecovery) {
                if (yppowers$isSoulboundOrProtected(player, pending)) {
                    yppowers$keptItems.add(new KeptSlot(-1, pending.copy()));
                }
            }
            yppowers$pendingRecovery.clear();
        }
    }

    @Inject(method = "copyFrom", at = @At("TAIL"))
    private void yppowers$restoreKeptItems(ServerPlayerEntity oldPlayer, boolean alive, CallbackInfo ci) {
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;
        ServerPlayerEntityMixin oldMixin = (ServerPlayerEntityMixin) (Object) oldPlayer;
        MinecraftServer server = player.getEntityWorld().getServer();
        PowerId currentId = server == null ? null : PlayerDataStore.get(server).getPowerId(player.getUuid());
        if (!oldMixin.yppowers$pendingRecovery.isEmpty()) {
            for (ItemStack pending : oldMixin.yppowers$pendingRecovery) {
                if (pending.isEmpty()) continue;
                if (SoulboundItemSystem.isSoulbound(pending) && !SoulboundItemSystem.isSoulbound(pending, currentId)) {
                    continue;
                }
                if (!player.getInventory().insertStack(pending.copy())) {
                    this.yppowers$pendingRecovery.add(pending.copy());
                }
            }
            oldMixin.yppowers$pendingRecovery.clear();
        }
        if (alive) return;
        for (KeptSlot kept : oldMixin.yppowers$keptItems) {
            ItemStack stack = kept.stack();
            // Only restore soulbound items matching the player's currently assigned power
            if (SoulboundItemSystem.isSoulbound(stack) && !SoulboundItemSystem.isSoulbound(stack, currentId)) {
                continue;
            }
            if (kept.slot() >= 0 && kept.slot() < player.getInventory().size()
                    && player.getInventory().getStack(kept.slot()).isEmpty()) {
                player.getInventory().setStack(kept.slot(), stack);
            } else if (!player.getInventory().insertStack(stack)) {
                this.yppowers$pendingRecovery.add(stack);
            }
        }
        oldMixin.yppowers$keptItems.clear();
    }
}
