package com.yppowers;

import com.yppowers.client.ClientState;
import com.yppowers.client.YPClientNetworking;
import com.yppowers.client.YPKeybinds;
import com.yppowers.client.input.ShadowArcherClientInput;
import com.yppowers.client.render.TimeCloneSkinManager;
import com.yppowers.client.vfx.ClientVfxSystem;
import com.yppowers.core.PowerId;
import com.yppowers.item.ThorMaceHook;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public final class YPPowersClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        YPKeybinds.register();
        ClientVfxSystem.registerParticles();
        YPClientNetworking.registerClientReceivers();

        ThorMaceHook.setClientCanUsePredicate(() -> {
            MinecraftClient client = MinecraftClient.getInstance();
            return ClientState.hasPower(PowerId.THOR)
                    && !ClientState.hud.graceActive()
                    && !ClientState.hud.grimoireSkillsetActive()
                    && ClientState.hud.bleedingTicks() <= 0
                    && (client == null || client.player == null
                    || !ClientState.timeStoppedPlayerIds.contains(client.player.getId()));
        });

        ClientPlayConnectionEvents.INIT.register((handler, client) -> resetClientState());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> resetClientState());

        ClientTickEvents.START_CLIENT_TICK.register(ShadowArcherClientInput::tick);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            YPKeybinds.tick();
            ClientState.tickClient();
            ClientVfxSystem.tick();
        });
    }

    private static void resetClientState() {
        ClientState.reset();
        ClientVfxSystem.reset();
        TimeCloneSkinManager.clear();
    }
}
