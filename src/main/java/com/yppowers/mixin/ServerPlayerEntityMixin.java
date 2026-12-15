package com.yppowers.mixin;

import com.mojang.serialization.DataResult;
import com.yppowers.access.SoulboundPendingAccess;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.Power;
import com.yppowers.core.PowerId;
import com.yppowers.system.SoulboundItemSystem;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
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
import java.util.function.Predicate;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin implements SoulboundPendingAccess {
    @Unique
    private record KeptSlot(int slot, ItemStack stack) {}

    @Unique
    private final List<KeptSlot> yppowers$keptItems = new ArrayList<>();

    @Unique
    private final List<ItemStack> yppowers$pendingRecovery = new ArrayList<>();

    @Unique
    private boolean yppowers$soulboundLoaded = false;

    @Unique
    private static boolean yppowers$isSoulboundOrProtected(ServerPlayerEntity player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (SoulboundItemSystem.isSoulbound(stack)) return true;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        Power power = PlayerDataStore.get(server).getPower(player);
        return power != null && power.shouldPreventDrop(player, stack);
    }

    @Override
    public List<ItemStack> yppowers$getPendingRecovery() {
        yppowers$ensureSoulboundLoaded();
        return yppowers$pendingRecovery;
    }

    @Override
    public void yppowers$syncSoulboundState() {
        yppowers$ensureSoulboundLoaded();
        yppowers$persistSoulbound();
    }

    @Unique
    private void yppowers$ensureSoulboundLoaded() {
        if (yppowers$soulboundLoaded) return;
        yppowers$soulboundLoaded = true;
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return;
        NbtCompound saved = PlayerDataStore.get(server).getSoulboundRecovery(player.getUuid());
        if (saved.isEmpty()) return;
        NbtList pending = saved.getListOrEmpty("Pending");
        for (int i = 0; i < pending.size(); i++) {
            ItemStack stack = yppowers$decodeStack(pending.get(i));
            if (!stack.isEmpty()) yppowers$pendingRecovery.add(stack);
        }
        NbtList kept = saved.getListOrEmpty("Kept");
        for (int i = 0; i < kept.size(); i++) {
            NbtCompound entry = kept.getCompoundOrEmpty(i);
            if (!entry.contains("Item")) continue;
            ItemStack stack = yppowers$decodeStack(entry.get("Item"));
            if (!stack.isEmpty()) {
                yppowers$keptItems.add(new KeptSlot(entry.getInt("Slot", -1), stack));
            }
        }
    }

    @Unique
    private static ItemStack yppowers$decodeStack(NbtElement element) {
        if (element == null) return ItemStack.EMPTY;
        DataResult<ItemStack> result = ItemStack.CODEC.parse(NbtOps.INSTANCE, element);
        return result.result().orElse(ItemStack.EMPTY);
    }

    @Unique
    private static NbtElement yppowers$encodeStack(ItemStack stack) {
        return ItemStack.CODEC.encodeStart(NbtOps.INSTANCE, stack).result().orElse(null);
    }

    @Unique
    private void yppowers$persistSoulbound() {
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return;
        NbtCompound data = new NbtCompound();
        NbtList pending = new NbtList();
        for (ItemStack stack : yppowers$pendingRecovery) {
            if (stack.isEmpty()) continue;
            NbtElement encoded = yppowers$encodeStack(stack);
            if (encoded != null) pending.add(encoded);
        }
        if (!pending.isEmpty()) data.put("Pending", pending);
        NbtList kept = new NbtList();
        for (KeptSlot slot : yppowers$keptItems) {
            if (slot.stack().isEmpty()) continue;
            NbtElement encoded = yppowers$encodeStack(slot.stack());
            if (encoded == null) continue;
            NbtCompound entry = new NbtCompound();
            entry.putInt("Slot", slot.slot());
            entry.put("Item", encoded);
            kept.add(entry);
        }
        if (!kept.isEmpty()) data.put("Kept", kept);
        PlayerDataStore.get(server).setSoulboundRecovery(player.getUuid(), data);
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
        yppowers$ensureSoulboundLoaded();
        ItemStack copy = stack.copy();
        if (!player.getInventory().insertStack(copy) && !copy.isEmpty()) {
            yppowers$pendingRecovery.add(copy);
            yppowers$persistSoulbound();
        }
        if (player.currentScreenHandler != null) {
            player.currentScreenHandler.sendContentUpdates();
        }
        cir.setReturnValue(null);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void yppowers$drainPendingSoulboundRecovery(CallbackInfo ci) {
        if (!yppowers$soulboundLoaded) {
            ServerPlayerEntity p = (ServerPlayerEntity) (Object) this;
            // Avoid loading persistent data for fresh dead players until they are alive again.
            if (!p.isAlive()) return;
            yppowers$ensureSoulboundLoaded();
        }
        if (yppowers$pendingRecovery.isEmpty() && yppowers$keptItems.isEmpty()) return;
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;
        if (!player.isAlive()) return;
        MinecraftServer server = player.getEntityWorld().getServer();
        PowerId currentId = server == null ? null : PlayerDataStore.get(server).getPowerId(player.getUuid());
        boolean changed = false;

        // Recover kept items from a death-screen disconnect/restart once the player is alive again.
        if (!yppowers$keptItems.isEmpty()) {
            List<KeptSlot> keptSnapshot = new ArrayList<>(yppowers$keptItems);
            yppowers$keptItems.clear();
            for (KeptSlot kept : keptSnapshot) {
                ItemStack stack = kept.stack().copy();
                if (stack.isEmpty()) continue;
                if (SoulboundItemSystem.isSoulbound(stack) && !SoulboundItemSystem.isSoulbound(stack, currentId)) {
                    continue;
                }
                if (kept.slot() >= 0 && kept.slot() < player.getInventory().size()
                        && player.getInventory().getStack(kept.slot()).isEmpty()) {
                    player.getInventory().setStack(kept.slot(), stack);
                } else {
                    ItemStack remainder = stack.copy();
                    if (!player.getInventory().insertStack(remainder) && !remainder.isEmpty()) {
                        yppowers$pendingRecovery.add(remainder);
                    }
                }
            }
            changed = true;
        }

        var it = yppowers$pendingRecovery.iterator();
        while (it.hasNext()) {
            ItemStack item = it.next();
            if (item.isEmpty()) {
                it.remove();
                changed = true;
                continue;
            }
            if (SoulboundItemSystem.isSoulbound(item) && !SoulboundItemSystem.isSoulbound(item, currentId)) {
                it.remove();
                changed = true;
                continue;
            }
            if (yppowers$inventoryContainsEquivalent(player, item)) {
                it.remove();
                changed = true;
                continue;
            }
            ItemStack toInsert = item.copy();
            boolean inserted = player.getInventory().insertStack(toInsert);
            if (inserted || toInsert.isEmpty()) {
                it.remove();
                changed = true;
            } else if (toInsert.getCount() < item.getCount()) {
                item.setCount(toInsert.getCount());
                changed = true;
            }
        }
        if (changed) {
            yppowers$persistSoulbound();
            if (player.currentScreenHandler != null) {
                player.currentScreenHandler.sendContentUpdates();
            }
        }
    }

    @Unique
    private static boolean yppowers$inventoryContainsEquivalent(ServerPlayerEntity player, ItemStack stack) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack existing = player.getInventory().getStack(i);
            if (!existing.isEmpty() && ItemStack.areItemsAndComponentsEqual(existing, stack)) {
                return true;
            }
        }
        return false;
    }

    @Inject(method = "onDeath",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/network/ServerPlayerEntity;drop(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/entity/damage/DamageSource;)V"))
    private void yppowers$keepSoulboundItems(DamageSource source, CallbackInfo ci) {
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;
        yppowers$ensureSoulboundLoaded();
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
        yppowers$persistSoulbound();
    }

    @Inject(method = "copyFrom", at = @At("TAIL"))
    private void yppowers$restoreKeptItems(ServerPlayerEntity oldPlayer, boolean alive, CallbackInfo ci) {
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;
        ServerPlayerEntityMixin oldMixin = (ServerPlayerEntityMixin) (Object) oldPlayer;
        oldMixin.yppowers$ensureSoulboundLoaded();
        // The new entity shares the same persistent slot as the old one; treat old runtime state as authoritative.
        this.yppowers$soulboundLoaded = true;
        MinecraftServer server = player.getEntityWorld().getServer();
        PowerId currentId = server == null ? null : PlayerDataStore.get(server).getPowerId(player.getUuid());
        if (!oldMixin.yppowers$pendingRecovery.isEmpty()) {
            for (ItemStack pending : oldMixin.yppowers$pendingRecovery) {
                if (pending.isEmpty()) continue;
                if (SoulboundItemSystem.isSoulbound(pending) && !SoulboundItemSystem.isSoulbound(pending, currentId)) {
                    continue;
                }
                if (yppowers$inventoryContainsEquivalent(player, pending)) continue;
                ItemStack copy = pending.copy();
                if (!player.getInventory().insertStack(copy) && !copy.isEmpty()) {
                    this.yppowers$pendingRecovery.add(copy);
                }
            }
            oldMixin.yppowers$pendingRecovery.clear();
        }
        if (alive) {
            this.yppowers$persistSoulbound();
            return;
        }
        for (KeptSlot kept : oldMixin.yppowers$keptItems) {
            ItemStack stack = kept.stack().copy();
            if (stack.isEmpty()) continue;
            // Only restore soulbound items matching the player's currently assigned power
            if (SoulboundItemSystem.isSoulbound(stack) && !SoulboundItemSystem.isSoulbound(stack, currentId)) {
                continue;
            }
            if (kept.slot() >= 0 && kept.slot() < player.getInventory().size()
                    && player.getInventory().getStack(kept.slot()).isEmpty()) {
                player.getInventory().setStack(kept.slot(), stack);
            } else {
                ItemStack remainder = stack.copy();
                if (!player.getInventory().insertStack(remainder) && !remainder.isEmpty()) {
                    this.yppowers$pendingRecovery.add(remainder);
                }
            }
        }
        oldMixin.yppowers$keptItems.clear();
        this.yppowers$persistSoulbound();
    }
}
