package net.mchiavelli.godworship.client;

import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.mchiavelli.godworship.inventory.SacrificialAltarMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Screen for the Sacrificial Altar — simple single-slot interface.
 * Place an item in the slot, then kneel (sneak) within 10 blocks to sacrifice.
 */
public class SacrificialAltarScreen extends AbstractContainerScreen<SacrificialAltarMenu> {

    // ── Color Palette (dark crimson/blood theme) ─────────────────────────
    private static final int BG_DARK = 0xFF0B0A12;
    private static final int BG_PANEL = 0xFF13111F;
    private static final int BG_INNER = 0xFF0F0D1A;
    private static final int BORDER_OUTER = 0xFF3A1A2A;
    private static final int BORDER_HIGHLIGHT = 0xFF5A2A3A;
    private static final int SLOT_BG = 0xFF1A1428;
    private static final int SLOT_BORDER_DARK = 0xFF0D0A1E;
    private static final int SLOT_BORDER_LIGHT = 0xFF4A2A50;
    private static final int ACCENT_RED = 0xFFE94560;
    private static final int ACCENT_CRIMSON = 0xFFBF1A2F;
    private static final int ACCENT_GOLD = 0xFFD4AF37;
    private static final int TEXT_WHITE = 0xFFEEEEEE;
    private static final int TEXT_GRAY = 0xFF8888AA;
    private static final int TEXT_DIM = 0xFF555566;
    private static final int GLOW_RED = 0xFF7A0020;

    public SacrificialAltarScreen(SacrificialAltarMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        // No buttons — sacrifice is triggered by kneeling near the altar
    }

    @Override
    protected void renderBg(GuiGraphics gfx, float partialTick, int mouseX, int mouseY) {
        // ── Main Background ──────────────────────────────────────────
        gfx.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, BG_PANEL);
        drawDoubleBorder(gfx, leftPos, topPos, imageWidth, imageHeight);

        // Top accent line (crimson)
        gfx.fill(leftPos + 3, topPos + 2, leftPos + imageWidth - 3, topPos + 3, ACCENT_RED);

        // ── Title (centered) ─────────────────────────────────────────
        Component titleText = Component.translatable("gui.godworship.sacrificial_title");
        int tw = this.font.width(titleText);
        gfx.drawString(this.font, titleText, leftPos + (imageWidth - tw) / 2, topPos + 6, ACCENT_RED, false);

        // ── God Info + Multiplier ────────────────────────────────────
        renderGodInfoBar(gfx);

        // ── Sacrifice Slot Area (centered single slot) ───────────────
        int panelW = 52;
        int panelH = 32;
        int panelX = leftPos + (imageWidth - panelW) / 2;
        int panelY = topPos + 26;
        drawInnerPanel(gfx, panelX, panelY, panelW, panelH);

        // Decorative corner dots
        gfx.fill(panelX + 2, panelY + 2, panelX + 4, panelY + 4, ACCENT_CRIMSON);
        gfx.fill(panelX + panelW - 4, panelY + 2, panelX + panelW - 2, panelY + 4, ACCENT_CRIMSON);
        gfx.fill(panelX + 2, panelY + panelH - 4, panelX + 4, panelY + panelH - 2, ACCENT_CRIMSON);
        gfx.fill(panelX + panelW - 4, panelY + panelH - 4, panelX + panelW - 2, panelY + panelH - 2, ACCENT_CRIMSON);

        // Single slot background (slot is at menu pos 80, 35 → screen 79, 34)
        drawSlotBg(gfx, leftPos + 79, topPos + 34);

        // ── Instruction Text ─────────────────────────────────────────
        Component hint1 = Component.translatable("gui.godworship.sacrifice_hint");
        int h1w = this.font.width(hint1);
        gfx.drawString(this.font, hint1, leftPos + (imageWidth - h1w) / 2, topPos + 62, TEXT_DIM, false);

        // ── Separator ────────────────────────────────────────────────
        gfx.fill(leftPos + 4, topPos + 71, leftPos + imageWidth - 4, topPos + 72, BORDER_OUTER);

        // ── Inventory Label ──────────────────────────────────────────
        gfx.drawString(this.font, this.playerInventoryTitle, leftPos + 8, topPos + 73, TEXT_GRAY, false);

        // ── Player Inventory Slots ───────────────────────────────────
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotBg(gfx, leftPos + 7 + col * 18, topPos + 83 + row * 18);
            }
        }
        // Hotbar
        for (int col = 0; col < 9; col++) {
            drawSlotBg(gfx, leftPos + 7 + col * 18, topPos + 141);
        }

        // Bottom accent line
        gfx.fill(leftPos + 3, topPos + imageHeight - 3, leftPos + imageWidth - 3, topPos + imageHeight - 2, BORDER_OUTER);
    }

    private void renderGodInfoBar(GuiGraphics gfx) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;

        player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
            if (!cap.hasDedication()) {
                Component noGod = Component.translatable("gui.godworship.no_god_sacrifice");
                int nw = this.font.width(noGod);
                gfx.drawString(this.font, noGod, leftPos + (imageWidth - nw) / 2, topPos + 17, TEXT_DIM, false);
                return;
            }

            String godId = cap.getDedicatedGod();
            Optional<GodData> godOpt = GodRegistry.getGod(godId);
            if (godOpt.isPresent()) {
                GodData god = godOpt.get();

                // God name (left of title bar area)
                String godName = god.getDisplayName();
                int maxNameW = 100;
                if (this.font.width(godName) > maxNameW) {
                    godName = this.font.plainSubstrByWidth(godName, maxNameW - 8) + "...";
                }
                gfx.drawString(this.font, godName, leftPos + 8, topPos + 17, TEXT_WHITE, false);

                // Multiplier badge (right side)
                String multText = "\u00D7" + String.format("%.1f", god.getSacrificeMultiplier());
                int multWidth = this.font.width(multText);
                int multX = leftPos + imageWidth - 10 - multWidth;
                gfx.fill(multX - 3, topPos + 15, multX + multWidth + 3, topPos + 26, GLOW_RED);
                gfx.drawString(this.font, multText, multX, topPos + 17, ACCENT_GOLD, false);
            }
        });
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gfx);
        super.render(gfx, mouseX, mouseY, partialTick);
        this.renderTooltip(gfx, mouseX, mouseY);

        // Custom tooltip for sacrifice slot area
        if (isMouseOverSlotArea(mouseX, mouseY)) {
            renderSacrificeTooltip(gfx, mouseX, mouseY);
        }
    }

    private boolean isMouseOverSlotArea(int mouseX, int mouseY) {
        int panelW = 52;
        int panelX = leftPos + (imageWidth - panelW) / 2;
        int panelY = topPos + 26;
        return mouseX >= panelX && mouseX <= panelX + panelW
                && mouseY >= panelY && mouseY <= panelY + 32;
    }

    private void renderSacrificeTooltip(GuiGraphics gfx, int mouseX, int mouseY) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;

        player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
            List<Component> tooltip = new ArrayList<>();
            tooltip.add(Component.literal("\u00A7c\u00A7lSacrificial Altar"));
            tooltip.add(Component.literal("\u00A77Place an offering in the slot."));
            tooltip.add(Component.literal("\u00A77Kneel (Shift) within 10 blocks to sacrifice."));
            tooltip.add(Component.literal(""));

            if (!cap.hasDedication()) {
                tooltip.add(Component.literal("\u00A74You must dedicate to a god first!"));
            } else {
                String godId = cap.getDedicatedGod();
                GodRegistry.getGod(godId).ifPresent(god -> {
                    int wp = cap.getWorshipPoints(godId);
                    GodData.RankThreshold rank = god.getRankForWP(wp);
                    String rankName = rank != null ? rank.name() : "Unranked";
                    double mult = god.getSacrificeMultiplier();
                    double rankMult = 1.0 + (god.getRankIndex(wp) * 0.2);

                    tooltip.add(Component.literal("\u00A78God: \u00A7f" + god.getDisplayName()));
                    tooltip.add(Component.literal("\u00A78Rank: \u00A7e" + rankName + " \u00A78(\u00A7e" + wp + " WP\u00A78)"));
                    tooltip.add(Component.literal("\u00A78Multiplier: \u00A7e\u00D7" + String.format("%.2f", mult * rankMult)));
                });
            }

            gfx.renderComponentTooltip(this.font, tooltip, mouseX, mouseY);
        });
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Labels drawn in renderBg
    }

    // ── Drawing Helpers ──────────────────────────────────────────────────

    private void drawDoubleBorder(GuiGraphics gfx, int x, int y, int w, int h) {
        gfx.fill(x, y, x + w, y + 1, BORDER_HIGHLIGHT);
        gfx.fill(x, y, x + 1, y + h, BORDER_HIGHLIGHT);
        gfx.fill(x, y + h - 1, x + w, y + h, BG_DARK);
        gfx.fill(x + w - 1, y, x + w, y + h, BG_DARK);
        gfx.fill(x + 2, y + 2, x + w - 2, y + 3, BORDER_OUTER);
        gfx.fill(x + 2, y + 2, x + 3, y + h - 2, BORDER_OUTER);
        gfx.fill(x + 2, y + h - 3, x + w - 2, y + h - 2, BORDER_OUTER);
        gfx.fill(x + w - 3, y + 2, x + w - 2, y + h - 2, BORDER_OUTER);
    }

    private void drawInnerPanel(GuiGraphics gfx, int x, int y, int w, int h) {
        gfx.fill(x, y, x + w, y + h, BG_INNER);
        gfx.fill(x, y, x + w, y + 1, BORDER_OUTER);
        gfx.fill(x, y + h - 1, x + w, y + h, BORDER_OUTER);
        gfx.fill(x, y, x + 1, y + h, BORDER_OUTER);
        gfx.fill(x + w - 1, y, x + w, y + h, BORDER_OUTER);
    }

    private void drawSlotBg(GuiGraphics gfx, int x, int y) {
        gfx.fill(x, y, x + 18, y + 18, SLOT_BG);
        gfx.fill(x, y, x + 18, y + 1, SLOT_BORDER_DARK);
        gfx.fill(x, y, x + 1, y + 18, SLOT_BORDER_DARK);
        gfx.fill(x, y + 17, x + 18, y + 18, SLOT_BORDER_LIGHT);
        gfx.fill(x + 17, y, x + 18, y + 18, SLOT_BORDER_LIGHT);
    }
}
