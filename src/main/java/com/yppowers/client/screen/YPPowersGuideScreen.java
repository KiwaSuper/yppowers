package com.yppowers.client.screen;

import com.yppowers.client.ClientState;
import com.yppowers.client.YPClientNetworking;
import com.yppowers.client.YPKeybinds;
import com.yppowers.config.HudConfig;
import com.yppowers.config.YPConfig;
import com.yppowers.core.AbilitySlot;
import com.yppowers.core.PowerId;
import com.yppowers.network.HudSnapshot;
import com.yppowers.system.CooldownSystem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * Clean 3-tab Power Menu (default key: U, or {@code /yp guide}):
 * 1. Power & Rituals: current power, live Ritual progress, Awakening status/cooldown, Grimoire status & quick actions.
 * 2. Powers Guide (17): browse all 17 powers, passives, moves, and Awakenings with dynamic rebound key labels.
 * 3. HUD Settings: live-adjust HUD visibility, anchor corner (BOTTOM_RIGHT default), and X/Y offsets with live preview.
 */
@Environment(EnvType.CLIENT)
public final class YPPowersGuideScreen extends Screen {
    private enum Tab { POWER_RITUALS, GUIDE, HUD_SETTINGS }

    private static final String[] ANCHORS = {"TOP_LEFT", "TOP_RIGHT", "TOP_CENTER", "BOTTOM_LEFT", "BOTTOM_RIGHT"};
    private static final int SIDEBAR_PER_PAGE = 9;

    private record GuideLine(OrderedText text, int color, boolean shadow, int advance, int indent) {}
    private static final int GUIDE_DETAIL_SCROLL_STEP = 18;

    private Tab activeTab = Tab.POWER_RITUALS;
    private PowerId selectedPower;
    private int sidebarPage = 0;
    private int guideScroll = 0;

    public YPPowersGuideScreen() {
        super(Text.literal("YP Powers — Power Menu"));
        PowerId assigned = ClientState.currentPower();
        this.selectedPower = assigned != null ? assigned : PowerId.DIVINITY;
        this.sidebarPage = this.selectedPower.ordinal() / SIDEBAR_PER_PAGE;
    }

    @Override
    protected void init() {
        super.init();
        this.clearChildren();

        int panelW = Math.min(490, this.width - 24);
        int left = (this.width - panelW) / 2;
        int top = Math.max(18, (this.height - 256) / 2);

        int tabW = Math.min(120, Math.max(56, (panelW - 68) / 3));
        ButtonWidget ritualTab = ButtonWidget.builder(Text.literal("Power & Rituals"), b -> {
            this.activeTab = Tab.POWER_RITUALS;
            this.clearAndInit();
        }).dimensions(left, top, tabW, 20).build();
        ritualTab.active = this.activeTab != Tab.POWER_RITUALS;
        this.addDrawableChild(ritualTab);

        ButtonWidget guideTab = ButtonWidget.builder(Text.literal("Powers Guide (17)"), b -> {
            this.activeTab = Tab.GUIDE;
            this.clearAndInit();
        }).dimensions(left + tabW + 4, top, tabW, 20).build();
        guideTab.active = this.activeTab != Tab.GUIDE;
        this.addDrawableChild(guideTab);

        ButtonWidget hudTab = ButtonWidget.builder(Text.literal("HUD Settings"), b -> {
            this.activeTab = Tab.HUD_SETTINGS;
            this.clearAndInit();
        }).dimensions(left + (tabW + 4) * 2, top, tabW, 20).build();
        hudTab.active = this.activeTab != Tab.HUD_SETTINGS;
        this.addDrawableChild(hudTab);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Close"), b -> this.close())
                .dimensions(left + panelW - 56, top, 56, 20).build());

        switch (this.activeTab) {
            case POWER_RITUALS -> initRitualsTab(left, top + 30, panelW);
            case GUIDE -> initGuideSidebar(left, top + 28);
            case HUD_SETTINGS -> initHudControls(left, top + 30, panelW);
        }
    }

    private void initRitualsTab(int left, int startY, int panelW) {
        PowerId assigned = ClientState.currentPower();
        int btnY = startY + 168;
        if (assigned == null || ClientState.hud.grimoireSkillsetActive()) return;

        int nextX = left + 10;
        int availW = Math.max(100, panelW - 20);
        boolean showAwake = ClientState.hud.hasActiveAwakening() && !ClientState.hud.grimoireSkillsetActive();
        if (showAwake) {
            String label = ClientState.hud.awakeningUnlocked()
                    ? "Activate Awakening [" + YPKeybinds.getBoundKeyLabel(AbilitySlot.AWAKENING) + "]"
                    : "Awakening Locked";
            int btnW = Math.min(190, (availW - 8) / 2 + 16);
            ButtonWidget awakeBtn = ButtonWidget.builder(Text.literal(label), b -> {
                YPClientNetworking.sendTrigger(AbilitySlot.AWAKENING);
                this.close();
            }).dimensions(nextX, btnY, btnW, 20).build();
            awakeBtn.active = ClientState.hud.awakeningUnlocked();
            this.addDrawableChild(awakeBtn);
            nextX += btnW + 8;
            availW -= btnW + 8;
        }

        int secW = Math.min(150, Math.max(80, availW));
        if (assigned == PowerId.SHADOW_ARCHER) {
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Open Morph Selector"), b -> YPClientNetworking.openMorphScreen())
                    .dimensions(nextX, btnY, secW, 20).build());
        } else if (assigned == PowerId.ICE_EMPEROR) {
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Cycle Ice Form"), b -> {
                YPClientNetworking.sendTrigger(AbilitySlot.PRIMARY_ALT);
                this.close();
            }).dimensions(nextX, btnY, secW, 20).build());
        } else if (assigned == PowerId.SPIRIT_CHANNELER) {
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Cycle Spirit"), b -> {
                YPClientNetworking.sendTrigger(AbilitySlot.PRIMARY_ALT);
                this.close();
            }).dimensions(nextX, btnY, secW, 20).build());
        } else if (assigned == PowerId.TIME_WARPER) {
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Switch Form"), b -> {
                YPClientNetworking.sendTrigger(AbilitySlot.PRIMARY_ALT);
                this.close();
            }).dimensions(nextX, btnY, secW, 20).build());
        }
    }

    private void initGuideSidebar(int left, int startY) {
        PowerId[] all = PowerId.values();
        PowerId assigned = ClientState.currentPower();
        int maxPage = (all.length - 1) / SIDEBAR_PER_PAGE;
        if (sidebarPage > maxPage) sidebarPage = maxPage;

        int start = sidebarPage * SIDEBAR_PER_PAGE;
        int end = Math.min(all.length, start + SIDEBAR_PER_PAGE);
        for (int i = start; i < end; i++) {
            PowerId id = all[i];
            int row = i - start;
            String label = (id == assigned ? "* " : "") + id.displayName();
            ButtonWidget btn = ButtonWidget.builder(Text.literal(label), b -> {
                this.selectedPower = id;
                this.guideScroll = 0;
                this.clearAndInit();
            }).dimensions(left, startY + row * 21, 134, 19).build();
            btn.active = (id != this.selectedPower);
            this.addDrawableChild(btn);
        }

        int navY = startY + SIDEBAR_PER_PAGE * 21 + 4;
        ButtonWidget prev = ButtonWidget.builder(Text.literal("< Prev"), b -> {
            if (sidebarPage > 0) {
                sidebarPage--;
                this.clearAndInit();
            }
        }).dimensions(left, navY, 64, 18).build();
        prev.active = sidebarPage > 0;
        this.addDrawableChild(prev);

        ButtonWidget next = ButtonWidget.builder(Text.literal("Next >"), b -> {
            if (sidebarPage < maxPage) {
                sidebarPage++;
                this.clearAndInit();
            }
        }).dimensions(left + 70, navY, 64, 18).build();
        next.active = sidebarPage < maxPage;
        this.addDrawableChild(next);
    }

    private void initHudControls(int left, int startY, int panelW) {
        HudConfig cfg = YPConfig.get().hud;
        int colW = (panelW - 12) / 2;

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Energy Bar: " + (cfg.showEnergyBar ? "ON" : "OFF")), b -> {
                    cfg.showEnergyBar = !cfg.showEnergyBar;
                    YPConfig.save();
                    this.clearAndInit();
                }).dimensions(left, startY, colW, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Power & Cooldown Panel: " + (cfg.showPowerPanel ? "ON" : "OFF")), b -> {
                    cfg.showPowerPanel = !cfg.showPowerPanel;
                    YPConfig.save();
                    this.clearAndInit();
                }).dimensions(left + colW + 12, startY, colW, 20).build());

        int anchorY = startY + 38;
        int btnW = (panelW - (ANCHORS.length - 1) * 4) / ANCHORS.length;
        for (int i = 0; i < ANCHORS.length; i++) {
            String anchor = ANCHORS[i];
            ButtonWidget btn = ButtonWidget.builder(Text.literal(anchor.replace('_', ' ')), b -> {
                cfg.anchor = anchor;
                cfg.validate();
                YPConfig.save();
                this.clearAndInit();
            }).dimensions(left + i * (btnW + 4), anchorY, btnW, 20).build();
            btn.active = !anchor.equals(cfg.anchor);
            this.addDrawableChild(btn);
        }

        int offXY = anchorY + 40;
        addOffsetRow(left, offXY, () -> cfg.offsetX, v -> {
            cfg.offsetX = Math.max(0, Math.min(2000, v));
            YPConfig.save();
            this.clearAndInit();
        });

        int offYY = offXY + 28;
        addOffsetRow(left, offYY, () -> cfg.offsetY, v -> {
            cfg.offsetY = Math.max(0, Math.min(2000, v));
            YPConfig.save();
            this.clearAndInit();
        });

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Reset HUD Defaults"), b -> {
            cfg.showEnergyBar = true;
            cfg.showPowerPanel = true;
            cfg.anchor = "BOTTOM_RIGHT";
            cfg.offsetX = 8;
            cfg.offsetY = 8;
            YPConfig.save();
            this.clearAndInit();
        }).dimensions(left, offYY + 36, 150, 20).build());
    }

    private void addOffsetRow(int left, int y, java.util.function.IntSupplier getter, java.util.function.IntConsumer setter) {
        this.addDrawableChild(ButtonWidget.builder(Text.literal("-10"), b -> setter.accept(getter.getAsInt() - 10))
                .dimensions(left + 110, y, 36, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("-2"), b -> setter.accept(getter.getAsInt() - 2))
                .dimensions(left + 150, y, 30, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("+2"), b -> setter.accept(getter.getAsInt() + 2))
                .dimensions(left + 184, y, 30, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("+10"), b -> setter.accept(getter.getAsInt() + 10))
                .dimensions(left + 218, y, 36, 20).build());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Skip vanilla blur/darkening so the HUD Settings live preview stays crisp.
        context.fill(0, 0, this.width, this.height, this.activeTab == Tab.HUD_SETTINGS ? 0x440A0A12 : 0x990A0A12);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int panelW = Math.min(490, this.width - 24);
        int left = (this.width - panelW) / 2;
        int top = Math.max(18, (this.height - 256) / 2);
        int panelH = 250;

        context.fill(left - 8, top - 8, left + panelW + 8, top + panelH + 8, 0xCC12121C);
        context.fill(left - 8, top - 8, left + panelW + 8, top - 6, 0xFF6B5CE7);

        if (this.activeTab == Tab.POWER_RITUALS) {
            PowerId assigned = ClientState.currentPower();
            int accent = assigned != null ? assigned.accentColor() : 0xFF6B5CE7;
            int ry = top + 30;
            int rh = panelH - 36;
            context.fill(left, ry, left + panelW, ry + rh, 0xAA0C0C14);
            context.fill(left, ry, left + 3, ry + rh, accent);
        }

        super.render(context, mouseX, mouseY, delta);

        switch (this.activeTab) {
            case POWER_RITUALS -> renderRitualsTab(context, left, top + 30, panelW, panelH - 36);
            case GUIDE -> renderPowerDetail(context, left + 144, top + 28, panelW - 144, panelH - 32);
            case HUD_SETTINGS -> renderHudTabLabels(context, left, top + 30);
        }
    }

    private void renderRitualsTab(DrawContext context, int x, int y, int w, int h) {
        HudSnapshot snap = ClientState.hud;
        PowerId assigned = ClientState.currentPower();
        int accent = assigned != null ? assigned.accentColor() : 0xFF6B5CE7;

        int cy = y + 10;
        String title = assigned != null ? "Assigned Power: " + assigned.displayName() : "No Power Assigned";
        context.drawText(this.textRenderer, title, x + 12, cy, accent, true);
        cy += 18;

        context.drawText(this.textRenderer, String.format("Energy: %.0f / %.0f", snap.energy(), snap.maxEnergy()), x + 12, cy, 0xFFD0C4E8, true);
        cy += 16;

        String ritualText = snap.ritualSummary().isBlank() ? "No active ritual." : snap.ritualSummary();
        context.drawText(this.textRenderer, "Ritual Trial:", x + 12, cy, 0xFFFFD566, true);
        cy += 12;
        for (OrderedText line : this.textRenderer.wrapLines(Text.literal(ritualText), w - 24)) {
            context.drawText(this.textRenderer, line, x + 14, cy, 0xFFEAEAF5, false);
            cy += 11;
        }
        cy += 8;

        String awakeStatus = !snap.awakeningUnlocked()
                ? "LOCKED (Complete Ritual or press Awakening with Grimoire)"
                : (!snap.hasActiveAwakening()
                ? "UNLOCKED (PASSIVE)"
                : (snap.awakeningCooldownTicks() > 0
                ? "UNLOCKED — Cooldown: " + CooldownSystem.formatSeconds(snap.awakeningCooldownTicks())
                : "UNLOCKED & READY [" + YPKeybinds.getBoundKeyLabel(AbilitySlot.AWAKENING) + "]"));
        int awakeColor = !snap.awakeningUnlocked() ? 0xFFFF8866 : (snap.awakeningCooldownTicks() > 0 ? 0xFFFFCC66 : 0xFF66FF99);
        for (OrderedText line : this.textRenderer.wrapLines(Text.literal("Awakening: " + awakeStatus), w - 24)) {
            context.drawText(this.textRenderer, line, x + 12, cy, awakeColor, true);
            cy += 11;
        }
        cy += 5;

        String grimoireStatus = snap.grimoireSkillsetActive()
                ? "ACTIVE (Normal power abilities locked; press " + YPKeybinds.getBoundKeyLabel(AbilitySlot.AWAKENING) + " to exit)"
                : "Inactive (hold Grimoire & press " + YPKeybinds.getBoundKeyLabel(AbilitySlot.AWAKENING) + ")";
        for (OrderedText line : this.textRenderer.wrapLines(Text.literal("Grimoire of Light: " + grimoireStatus), w - 24)) {
            context.drawText(this.textRenderer, line, x + 12, cy, 0xFFFFE066, true);
            cy += 11;
        }
        cy += 5;

        if (snap.graceActive()) {
            context.drawText(this.textRenderer, "GRACE PERIOD ACTIVE — Abilities & PvP are paused.", x + 12, cy, 0xFFFFD54F, true);
        }
    }

    private void renderHudTabLabels(DrawContext context, int left, int startY) {
        HudConfig cfg = YPConfig.get().hud;
        context.drawText(this.textRenderer, "HUD Anchor (changes preview live behind this window):", left, startY + 26, 0xFFCCCCDD, true);
        context.drawText(this.textRenderer, "Offset X: " + cfg.offsetX + " px", left, startY + 84, 0xFFE6E6F2, true);
        context.drawText(this.textRenderer, "Offset Y: " + cfg.offsetY + " px", left, startY + 112, 0xFFE6E6F2, true);
        context.drawText(this.textRenderer, "Settings save automatically to config/yppowers.json.", left, startY + 178, 0xFF8899AA, true);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (this.activeTab == Tab.GUIDE) {
            int panelW = Math.min(490, this.width - 24);
            int left = (this.width - panelW) / 2;
            int top = Math.max(18, (this.height - 256) / 2);
            int detailX = left + 144;
            int detailY = top + 28;
            int detailW = Math.max(1, panelW - 144);
            int detailH = 250 - 32;
            if (mouseX >= detailX && mouseX <= left + panelW
                    && mouseY >= detailY && mouseY <= detailY + detailH) {
                int maxScroll = Math.max(0, this.guideContentHeight(this.selectedPower, detailW) - this.guideVisibleHeight(detailH));
                int delta = (int) Math.round(verticalAmount * GUIDE_DETAIL_SCROLL_STEP);
                this.guideScroll = Math.max(0, Math.min(maxScroll, this.guideScroll - delta));
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private int guideWrapWidth(int paneWidth) {
        return Math.max(32, paneWidth - 18);
    }

    private int guideVisibleHeight(int paneHeight) {
        return Math.max(1, paneHeight - 12);
    }

    private int guideContentHeight(PowerId powerId, int paneWidth) {
        List<GuideLine> lines = buildGuideLines(powerId, this.guideWrapWidth(paneWidth));
        int height = 0;
        for (GuideLine line : lines) height += line.advance();
        return height + 4;
    }

    private List<GuideLine> buildGuideLines(PowerId powerId, int wrapWidth) {
        List<GuideLine> lines = new ArrayList<>();
        PowerGuideData.PowerEntry entry = PowerGuideData.get(powerId);
        if (entry == null) return lines;
        int accent = powerId.accentColor();

        String header = powerId.displayName() + "  (" + powerId.id() + ")";
        for (OrderedText line : this.textRenderer.wrapLines(Text.literal(header), wrapWidth)) {
            lines.add(new GuideLine(line, accent, true, 11, 10));
        }
        for (OrderedText line : this.textRenderer.wrapLines(Text.literal(entry.role()), wrapWidth)) {
            lines.add(new GuideLine(line, 0xFFB0B8CC, false, 11, 10));
        }
        lines.add(new GuideLine(Text.empty().asOrderedText(), 0, false, 3, 10));

        if (!entry.passives().isEmpty()) {
            lines.add(new GuideLine(Text.literal("Passives:").asOrderedText(), 0xFF8CE6B0, true, 11, 10));
            for (String p : entry.passives()) {
                for (OrderedText line : this.textRenderer.wrapLines(Text.literal("• " + p), wrapWidth)) {
                    lines.add(new GuideLine(line, 0xFFDADAE6, false, 10, 12));
                }
            }
            lines.add(new GuideLine(Text.empty().asOrderedText(), 0, false, 4, 10));
        }

        lines.add(new GuideLine(Text.literal("Abilities (your current keybinds):").asOrderedText(), 0xFFFFD566, true, 12, 10));
        for (PowerGuideData.AbilityEntry ab : entry.abilities()) {
            String keyLabel = ab.slot() != null ? YPKeybinds.getBoundKeyLabel(ab.slot()) : ab.customTrigger();
            String full = "[" + keyLabel + "] " + ab.name() + " — " + ab.description();
            for (OrderedText line : this.textRenderer.wrapLines(Text.literal(full), wrapWidth)) {
                lines.add(new GuideLine(line, 0xFFE8E8F4, false, 10, 12));
            }
            lines.add(new GuideLine(Text.empty().asOrderedText(), 0, false, 2, 10));
        }
        return lines;
    }

    private void renderPowerDetail(DrawContext context, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) return;
        PowerGuideData.PowerEntry entry = PowerGuideData.get(this.selectedPower);
        if (entry == null) return;
        int accent = this.selectedPower.accentColor();

        context.fill(x, y, x + w, y + h, 0xAA0C0C14);
        context.fill(x, y, x + 3, y + h, accent);

        int wrapWidth = this.guideWrapWidth(w);
        List<GuideLine> lines = buildGuideLines(this.selectedPower, wrapWidth);
        int contentHeight = 4;
        for (GuideLine line : lines) contentHeight += line.advance();
        int visibleHeight = this.guideVisibleHeight(h);
        int maxScroll = Math.max(0, contentHeight - visibleHeight);
        if (this.guideScroll > maxScroll) this.guideScroll = maxScroll;
        if (this.guideScroll < 0) this.guideScroll = 0;

        context.enableScissor(x, y, x + w, y + h);
        try {
            int cy = y + 7 - this.guideScroll;
            for (GuideLine line : lines) {
                if (cy + line.advance() >= y && cy <= y + h) {
                    context.drawText(this.textRenderer, line.text(), x + line.indent(), cy, line.color(), line.shadow());
                }
                cy += line.advance();
            }
        } finally {
            context.disableScissor();
        }

        if (maxScroll > 0) {
            int trackX = x + w - 4;
            int trackTop = y + 4;
            int trackBottom = y + h - 4;
            int trackH = trackBottom - trackTop;
            int thumbH = Math.max(12, Math.min(trackH, trackH * visibleHeight / Math.max(1, contentHeight)));
            int thumbY = trackTop + (int) ((trackH - thumbH) * ((float) this.guideScroll / maxScroll));
            context.fill(trackX, trackTop, trackX + 2, trackBottom, 0x55000000);
            context.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, accent);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
