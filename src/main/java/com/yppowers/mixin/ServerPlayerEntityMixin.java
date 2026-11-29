package com.yppowers.mixin;

import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.Power;
import com.yppowers.core.PowerId;
import com.yppowers.system.FreezeSystem;
import com.yppowers.system.SoulboundItemSystem;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin {
    @Unique
    private final List<ItemStack> yppowers$keptItems = new ArrayList<>();

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void yppowers$freezeTick(CallbackInfo ci) {
        if (FreezeSystem.isFrozen((ServerPlayerEntity) (Object) this)) {
            ci.cancel();
        }
    }

    @Inject(method = "onDeath", at = @At("HEAD"))
    private void yppowers$keepSoulboundItems(DamageSource source, CallbackInfo ci) {
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;
        yppowers$keptItems.clear();
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return;
        Power power = PlayerDataStore.get(server).getPower(player);
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.isEmpty()) continue;
            if (SoulboundItemSystem.isSoulbound(stack) || (power != null && power.shouldPreventDrop(player, stack))) {
                yppowers$keptItems.add(stack.copy());
                player.getInventory().setStack(i, ItemStack.EMPTY);
            }
        }
        if (player.currentScreenHandler != null) {
            ItemStack cursor = player.currentScreenHandler.getCursorStack();
            if (!cursor.isEmpty() && (SoulboundItemSystem.isSoulbound(cursor)
                    || (power != null && power.shouldPreventDrop(player, cursor)))) {
                yppowers$keptItems.add(cursor.copy());
                player.currentScreenHandler.setCursorStack(ItemStack.EMPTY);
            }
        }
    }

    @Inject(method = "copyFrom", at = @At("TAIL"))
    private void yppowers$restoreKeptItems(ServerPlayerEntity oldPlayer, boolean alive, CallbackInfo ci) {
        if (alive) return;
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;
        ServerPlayerEntityMixin oldMixin = (ServerPlayerEntityMixin) (Object) oldPlayer;
        MinecraftServer server = player.getEntityWorld().getServer();
        PowerId currentId = server == null ? null : PlayerDataStore.get(server).getPowerId(player.getUuid());
        for (ItemStack stack : oldMixin.yppowers$keptItems) {
            // Only restore soulbound items matching the player's currently assigned power
            if (SoulboundItemSystem.isSoulbound(stack) && !SoulboundItemSystem.isSoulbound(stack, currentId)) {
                continue;
            }
            player.getInventory().insertStack(stack);
        }
        oldMixin.yppowers$keptItems.clear();
    }
}
