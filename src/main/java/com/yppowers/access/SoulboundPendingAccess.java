package com.yppowers.access;

import net.minecraft.item.ItemStack;

import java.util.List;

/** Mixin access exposing soulbound recovery state to {@code SoulboundItemSystem}. */
public interface SoulboundPendingAccess {
    List<ItemStack> yppowers$getPendingRecovery();

    void yppowers$syncSoulboundState();
}
