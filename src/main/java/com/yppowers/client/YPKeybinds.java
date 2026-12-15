package com.yppowers.client;

import com.yppowers.YPPowersMod;
import com.yppowers.core.AbilitySlot;
import com.yppowers.core.PowerId;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import net.minecraft.world.GameMode;
import org.lwjgl.glfw.GLFW;

/**
 * Compact 5-keybind controller mapping G/H/V + Sneak variants, 2xSpace double-jump, F6 confirmation, and U menu.
 */
@Environment(EnvType.CLIENT)
public final class YPKeybinds {
    private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(Identifier.of(YPPowersMod.MOD_ID, "powers"));
    private static KeyBinding KEY_PRIMARY;
    private static KeyBinding KEY_SECONDARY;
    private static KeyBinding KEY_ULTIMATE;
    private static KeyBinding KEY_CONFIRM_DESTRUCTIVE;
    private static KeyBinding KEY_GUIDE;
    private static long lastJumpPressMs;
    private static boolean lastJumpPressed;

    private YPKeybinds() {}

    public static void register() {
        KEY_PRIMARY = reg("key.yppowers.primary", GLFW.GLFW_KEY_G);
        KEY_SECONDARY = reg("key.yppowers.secondary", GLFW.GLFW_KEY_H);
        KEY_ULTIMATE = reg("key.yppowers.ultimate", GLFW.GLFW_KEY_V);
        KEY_CONFIRM_DESTRUCTIVE = reg("key.yppowers.confirm_terrain", GLFW.GLFW_KEY_F6);
        KEY_GUIDE = reg("key.yppowers.power_menu", GLFW.GLFW_KEY_U);
    }

    private static KeyBinding reg(String translationKey, int glfwKey) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(translationKey, InputUtil.Type.KEYSYM, glfwKey, CATEGORY));
    }

    /** Returns the player's actual bound key label for {@code slot}, shortened cleanly for HUD pills. */
    public static String getBoundKeyLabel(AbilitySlot slot) {
        if (slot == null) return "?";
        if (slot == AbilitySlot.DOUBLE_JUMP) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.options != null && client.options.jumpKey != null) {
                return "2x" + compactKeyName(client.options.jumpKey.getBoundKeyLocalizedText().getString());
            }
            return "2xSpace";
        }
        String sneak = sneakLabel();
        return switch (slot) {
            case PRIMARY -> labelOf(KEY_PRIMARY, "G");
            case PRIMARY_ALT -> sneak + "+" + labelOf(KEY_PRIMARY, "G");
            case SECONDARY -> labelOf(KEY_SECONDARY, "H");
            case SECONDARY_ALT -> sneak + "+" + labelOf(KEY_SECONDARY, "H");
            case ULTIMATE -> labelOf(KEY_ULTIMATE, "V");
            case AWAKENING -> sneak + "+" + labelOf(KEY_ULTIMATE, "V");
            case CONFIRM_DESTRUCTIVE -> labelOf(KEY_CONFIRM_DESTRUCTIVE, "F6");
            default -> slot.defaultKeyLabel();
        };
    }

    private static String sneakLabel() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.options != null && client.options.sneakKey != null
                && !client.options.sneakKey.isUnbound()) {
            return compactKeyName(client.options.sneakKey.getBoundKeyLocalizedText().getString());
        }
        return "Shift";
    }

    private static String labelOf(KeyBinding kb, String fallback) {
        if (kb == null || kb.isUnbound()) return fallback;
        return compactKeyName(kb.getBoundKeyLocalizedText().getString());
    }

    private static String compactKeyName(String raw) {
        if (raw == null || raw.isBlank()) return "?";
        String s = raw.trim();
        return switch (s) {
            case "Left Shift" -> "LShift";
            case "Right Shift" -> "RShift";
            case "Left Control" -> "LCtrl";
            case "Right Control" -> "RCtrl";
            case "Left Alt" -> "LAlt";
            case "Right Alt" -> "RAlt";
            case "Left Button" -> "LMB";
            case "Right Button" -> "RMB";
            case "Middle Button" -> "MMB";
            default -> s.startsWith("Button ") ? "MB" + s.substring("Button ".length()) : s;
        };
    }

    public static void tick() {
        MinecraftClient client = MinecraftClient.getInstance();
        boolean active = client.player != null && client.world != null && client.currentScreen == null;
        if (!active) {
            lastJumpPressMs = 0L;
            lastJumpPressed = client.options != null && client.options.jumpKey != null
                    && client.options.jumpKey.isPressed();
            drain(KEY_PRIMARY);
            drain(KEY_SECONDARY);
            drain(KEY_ULTIMATE);
            drain(KEY_CONFIRM_DESTRUCTIVE);
            drain(KEY_GUIDE);
            return;
        }

        while (KEY_GUIDE.wasPressed()) {
            YPClientNetworking.openGuideScreen();
            return;
        }

        GameMode gameMode = client.interactionManager == null ? null
                : client.interactionManager.getCurrentGameMode();
        boolean canSkyDoubleJump = ClientState.hasPower(PowerId.BOOTS_SKY)
                && !ClientState.hud.grimoireSkillsetActive()
                && gameMode != null && gameMode.isSurvivalLike();
        boolean jumpDown = client.options.jumpKey.isPressed();
        if (canSkyDoubleJump && jumpDown && !lastJumpPressed) {
            long now = System.currentTimeMillis();
            if (lastJumpPressMs != 0L && now - lastJumpPressMs <= 350L) {
                YPClientNetworking.sendTrigger(AbilitySlot.DOUBLE_JUMP);
                lastJumpPressMs = 0L;
            } else {
                lastJumpPressMs = now;
            }
        } else if (!canSkyDoubleJump) {
            lastJumpPressMs = 0L;
        }
        lastJumpPressed = jumpDown;

        boolean sneaking = client.player.isSneaking();
        while (KEY_PRIMARY.wasPressed()) {
            YPClientNetworking.sendTrigger(sneaking ? AbilitySlot.PRIMARY_ALT : AbilitySlot.PRIMARY);
        }
        while (KEY_SECONDARY.wasPressed()) {
            YPClientNetworking.sendTrigger(sneaking ? AbilitySlot.SECONDARY_ALT : AbilitySlot.SECONDARY);
        }
        while (KEY_ULTIMATE.wasPressed()) {
            if (sneaking) {
                YPClientNetworking.sendTrigger(AbilitySlot.AWAKENING);
            } else if (ClientState.hasPower(PowerId.SHADOW_ARCHER) && !ClientState.hud.grimoireSkillsetActive()) {
                YPClientNetworking.openMorphScreen();
            } else {
                YPClientNetworking.sendTrigger(AbilitySlot.ULTIMATE);
            }
        }
        while (KEY_CONFIRM_DESTRUCTIVE.wasPressed()) {
            YPClientNetworking.sendTrigger(AbilitySlot.CONFIRM_DESTRUCTIVE);
        }
    }

    private static void drain(KeyBinding key) {
        if (key != null) {
            while (key.wasPressed()) {}
        }
    }
}
