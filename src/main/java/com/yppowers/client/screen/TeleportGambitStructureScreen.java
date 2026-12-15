package com.yppowers.client.screen;

import com.yppowers.client.YPClientNetworking;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Clean structure selector UI for Teleport Gambit's Structure Teleport Awakening. */
@Environment(EnvType.CLIENT)
public final class TeleportGambitStructureScreen extends Screen {
    private record StructureChoice(String label, String id) {}

    private static final StructureChoice[] CHOICES = {
            new StructureChoice("Village (Plains)", "minecraft:village_plains"),
            new StructureChoice("Stronghold", "minecraft:stronghold"),
            new StructureChoice("Nether Fortress", "minecraft:fortress"),
            new StructureChoice("Bastion Remnant", "minecraft:bastion_remnant"),
            new StructureChoice("Ancient City", "minecraft:ancient_city"),
            new StructureChoice("Trial Chambers", "minecraft:trial_chambers"),
            new StructureChoice("End City", "minecraft:end_city"),
            new StructureChoice("Woodland Mansion", "minecraft:mansion"),
            new StructureChoice("Ocean Monument", "minecraft:monument"),
            new StructureChoice("Pillager Outpost", "minecraft:pillager_outpost"),
            new StructureChoice("Desert Pyramid", "minecraft:desert_pyramid"),
            new StructureChoice("Jungle Pyramid", "minecraft:jungle_pyramid")
    };

    public TeleportGambitStructureScreen() {
        super(Text.literal("Teleport Gambit — Structure Warp"));
    }

    @Override
    protected void init() {
        super.init();
        int panelW = 320;
        int left = (this.width - panelW) / 2;
        int top = Math.max(20, (this.height - 210) / 2);

        int colW = 152;
        for (int i = 0; i < CHOICES.length; i++) {
            StructureChoice choice = CHOICES[i];
            int col = i % 2;
            int row = i / 2;
            this.addDrawableChild(ButtonWidget.builder(Text.literal(choice.label()), b -> {
                YPClientNetworking.sendStructureTeleport(choice.id());
                this.close();
            }).dimensions(left + col * (colW + 16), top + 28 + row * 24, colW, 20).build());
        }

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), b -> this.close())
                .dimensions((this.width - 90) / 2, top + 180, 90, 20).build());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x99060A14);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int panelW = 340;
        int left = (this.width - panelW) / 2;
        int top = Math.max(20, (this.height - 210) / 2);
        context.fill(left, top, left + panelW, top + 210, 0xDD101622);
        context.fill(left, top, left + panelW, top + 2, 0xFF49E6D8);
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, "Select Destination Structure", this.width / 2, top + 10, 0xFF49E6D8);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
