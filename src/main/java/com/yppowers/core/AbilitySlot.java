package com.yppowers.core;

/** Compact universal ability input slots mapped to the 3-key + Sneak control scheme. */
public enum AbilitySlot {
    PRIMARY(0, "G"),
    PRIMARY_ALT(1, "Shift+G"),
    SECONDARY(2, "H"),
    SECONDARY_ALT(3, "Shift+H"),
    ULTIMATE(4, "V"),
    AWAKENING(5, "Shift+V"),
    DOUBLE_JUMP(6, "2xSpace"),
    CONFIRM_DESTRUCTIVE(7, "F6");

    private final int wireId;
    private final String defaultKeyLabel;

    AbilitySlot(int wireId, String defaultKeyLabel) {
        this.wireId = wireId;
        this.defaultKeyLabel = defaultKeyLabel;
    }

    public int wireId() {
        return wireId;
    }

    public String defaultKeyLabel() {
        return defaultKeyLabel;
    }

    public static AbilitySlot fromWireId(int wireId) {
        for (AbilitySlot slot : values()) {
            if (slot.wireId == wireId) return slot;
        }
        return null;
    }
}
