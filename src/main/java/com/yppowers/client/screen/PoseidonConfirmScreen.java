package com.yppowers.client.screen;

import com.yppowers.client.YPClientNetworking;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Clean confirmation dialog before triggering Poseidon's Ocean Sink Awakening. */
@Environment(EnvType.CLIENT)
public final class PoseidonConfirmScreen extends Screen {
    private boolean responded = false;

    public PoseidonConfirmScreen() {
        super(Text.literal("Poseidon Awakening — Ocean Sink"));
    }

    @Override
    protected void init() {
        super.init();
        int cx = this.width / 2;
        int cy = this.height / 2;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Confirm Ocean Sink"), b -> {
            this.responded = true;
            YPClientNetworking.sendPoseidonConfirm(true);
            this.close();
        }).dimensions(cx - 115, cy + 16, 110, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), b -> {
            this.responded = true;
            YPClientNetworking.sendPoseidonConfirm(false);
            this.close();
        }).dimensions(cx + 5, cy + 16, 110, 20).build());
    }

    @Override
    public void close() {
        if (!this.responded) {
            this.responded = true;
            YPClientNetworking.sendPoseidonConfirm(false);
        }
        super.close();
    }

    @Override
    public void removed() {
        if (!this.responded) {
            this.responded = true;
            YPClientNetworking.sendPoseidonConfirm(false);
        }
        super.removed();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x99060A14);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int cx = this.width / 2;
        int cy = this.height / 2;
        context.fill(cx - 140, cy - 48, cx + 140, cy + 48, 0xDD0E1828);
        context.fill(cx - 140, cy - 48, cx + 140, cy - 46, 0xFF33B5FF);
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, "Unleash Ocean Sink?", cx, cy - 34, 0xFF33B5FF);
        context.drawCenteredTextWithShadow(this.textRenderer, "This strips loaded Overworld terrain above sea level.", cx, cy - 16, 0xFFDCE8F5);
        context.drawCenteredTextWithShadow(this.textRenderer, "(Protected blocks & containers stay safe.)", cx, cy - 2, 0xFF88A4C0);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
