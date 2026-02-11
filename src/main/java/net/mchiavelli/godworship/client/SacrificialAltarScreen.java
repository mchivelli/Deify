package net.mchiavelli.godworship.client;

import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.mchiavelli.godworship.inventory.SacrificialAltarMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Optional;

/**
 * Screen for the Sacrificial Altar — displays sacrifice slots, god info, and WP
 * feedback.
 */
public class SacrificialAltarScreen extends AbstractContainerScreen<SacrificialAltarMenu> {

    // GUI colors
    private static final int BG_DARK = 0xFF1A1A2E;
    private static final int BG_LIGHT = 0xFF533483;
    private static final int SLOT_BG = 0xFF16213E;
    private static final int SLOT_BORDER_DARK = 0xFF0F3460;
    private static final int SLOT_BORDER_LIGHT = 0xFF533483;
    private static final int PANEL_COLOR = 0xFF1A1A2E;
    private static final int ACCENT_COLOR = 0xFFE94560;
    private static final int TEXT_TITLE = 0xFFE94560;
    private static final int TEXT_INFO = 0xFF9BA4B4;
    private static final int TEXT_HIGHLIGHT = 0xFFEEEEEE;

    public SacrificialAltarScreen(SacrificialAltarMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        // Sacrifice button
        Button sacrificeButton = Button.builder(
                Component.translatable("gui.godworship.sacrifice"), button -> {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
                })
                .bounds(this.leftPos + 56, this.topPos + 62, 64, 16)
                .build();
        this.addRenderableWidget(sacrificeButton);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // Main panel
        drawPanel(graphics, leftPos, topPos, imageWidth, imageHeight);

        // Decorative top line
        graphics.fill(leftPos + 4, topPos + 2, leftPos + imageWidth - 4, topPos + 3, ACCENT_COLOR);

        // Title
        graphics.drawString(this.font, this.title, leftPos + 8, topPos + 6, TEXT_TITLE, false);

        // God info
        renderGodInfo(graphics);

        // Sacrifice slot backgrounds (cross pattern)
        int[][] slotPositions = { { 80, 17 }, { 53, 35 }, { 80, 35 }, { 107, 35 }, { 80, 53 } };
        for (int[] pos : slotPositions) {
            drawSlotBg(graphics, leftPos + pos[0] - 1, topPos + pos[1] - 1);
        }

        // "Inventory" label
        graphics.drawString(this.font, this.playerInventoryTitle, leftPos + 8, topPos + 73, TEXT_INFO, false);

        // Player inventory slots
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotBg(graphics, leftPos + 7 + col * 18, topPos + 83 + row * 18);
            }
        }

        // Hotbar slots
        for (int col = 0; col < 9; col++) {
            drawSlotBg(graphics, leftPos + 7 + col * 18, topPos + 141);
        }
    }

    private void renderGodInfo(GuiGraphics graphics) {
        var player = Minecraft.getInstance().player;
        if (player == null)
            return;

        player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
            if (cap.hasDedication()) {
                String godId = cap.getDedicatedGod();
                Optional<GodData> godOpt = GodRegistry.getGod(godId);
                if (godOpt.isPresent()) {
                    GodData god = godOpt.get();
                    String multiplierText = "×" + String.format("%.1f", god.getSacrificeMultiplier());
                    graphics.drawString(this.font, multiplierText,
                            leftPos + imageWidth - 8 - this.font.width(multiplierText),
                            topPos + 6, ACCENT_COLOR, false);
                }
            }
        });
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Labels drawn in renderBg
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, PANEL_COLOR);
        // Border glow effect
        graphics.fill(x, y, x + w, y + 1, BG_LIGHT);
        graphics.fill(x, y, x + 1, y + h, BG_LIGHT);
        graphics.fill(x, y + h - 1, x + w, y + h, BG_DARK);
        graphics.fill(x + w - 1, y, x + w, y + h, BG_DARK);
    }

    private void drawSlotBg(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 1, SLOT_BORDER_DARK);
        graphics.fill(x, y, x + 1, y + 18, SLOT_BORDER_DARK);
        graphics.fill(x, y + 17, x + 18, y + 18, SLOT_BORDER_LIGHT);
        graphics.fill(x + 17, y, x + 18, y + 18, SLOT_BORDER_LIGHT);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_BG);
    }
}
