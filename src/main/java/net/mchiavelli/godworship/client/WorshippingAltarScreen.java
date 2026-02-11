package net.mchiavelli.godworship.client;

import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.mchiavelli.godworship.inventory.WorshippingAltarMenu;
import net.mchiavelli.godworship.network.DedicateRequestPacket;
import net.mchiavelli.godworship.network.ModNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.*;

/**
 * Screen for the Worshipping Altar — displays god info, rank, WP progress,
 * dedication controls, and offering slot.
 */
public class WorshippingAltarScreen extends AbstractContainerScreen<WorshippingAltarMenu> {

    // Dark divine theme
    private static final int BG_DARK = 0xFF0A0A1A;
    private static final int BG_PANEL = 0xFF141428;
    private static final int BORDER_OUTER = 0xFF2D2D5E;
    private static final int BORDER_INNER = 0xFF1A1A3A;
    private static final int SLOT_BG = 0xFF16213E;
    private static final int SLOT_BORDER_DARK = 0xFF0F3460;
    private static final int SLOT_BORDER_LIGHT = 0xFF533483;
    private static final int ACCENT_GOLD = 0xFFD4AF37;
    private static final int ACCENT_RED = 0xFFE94560;
    private static final int TEXT_PRIMARY = 0xFFEEEEEE;
    private static final int TEXT_SECONDARY = 0xFF9BA4B4;
    private static final int TEXT_ACCENT = 0xFFD4AF37;
    private static final int BAR_BG = 0xFF1A1A3A;
    private static final int BAR_FILL = 0xFF533483;
    private static final int BAR_FILL_FULL = 0xFFD4AF37;

    // Extended height for god info panel
    private static final int INFO_PANEL_HEIGHT = 56;

    // Scrolling state for god list
    private int scrollOffset = 0;
    private List<GodData> godList = Collections.emptyList();

    public WorshippingAltarScreen(WorshippingAltarMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        this.imageWidth = 220;
        this.imageHeight = 220;
    }

    @Override
    protected void init() {
        super.init();

        // Refresh god list
        godList = new ArrayList<>(GodRegistry.getAllGods());
        godList.sort(Comparator.comparing(GodData::getDisplayName));

        // Worship / Offer button
        Button worshipBtn = Button.builder(
                Component.translatable("gui.godworship.worship"), button -> {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
                })
                .bounds(this.leftPos + 132, this.topPos + 35, 52, 16)
                .build();
        this.addRenderableWidget(worshipBtn);

        // God dedication buttons (up to 3 visible)
        rebuildGodButtons();
    }

    private void rebuildGodButtons() {
        // Remove old god buttons (keep the worship button at index 0)
        while (this.renderables.size() > 1) {
            this.renderables.remove(this.renderables.size() - 1);
        }

        int visibleCount = Math.min(3, godList.size() - scrollOffset);
        for (int i = 0; i < visibleCount; i++) {
            int godIndex = scrollOffset + i;
            GodData god = godList.get(godIndex);
            int btnY = this.topPos + 58 + (i * 18);

            Button godBtn = Button.builder(
                    Component.literal(god.getDisplayName()), button -> {
                        ModNetworking.sendToServer(new DedicateRequestPacket(god.getId()));
                    })
                    .bounds(this.leftPos + 8, btnY, 100, 16)
                    .build();
            this.addRenderableWidget(godBtn);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (godList.size() > 3) {
            scrollOffset = Math.max(0, Math.min(scrollOffset - (int) delta, godList.size() - 3));
            rebuildGodButtons();
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // Main panel
        drawPanel(graphics, leftPos, topPos, imageWidth, imageHeight);

        // Decorative top accent
        graphics.fill(leftPos + 4, topPos + 2, leftPos + imageWidth - 4, topPos + 3, ACCENT_GOLD);

        // Title
        graphics.drawString(this.font, this.title, leftPos + 8, topPos + 6, ACCENT_GOLD, false);

        // ── God Info Panel ───────────────────────────────────────────
        renderDivineStatus(graphics);

        // ── Offering Slot ────────────────────────────────────────────
        graphics.drawString(this.font, Component.translatable("gui.godworship.offering"),
                leftPos + 114, topPos + 24, TEXT_SECONDARY, false);
        drawSlotBg(graphics, leftPos + 79 + 40, topPos + 34);

        // ── God Selection Label ──────────────────────────────────────
        graphics.drawString(this.font, Component.translatable("gui.godworship.choose_god"),
                leftPos + 8, topPos + 48, TEXT_ACCENT, false);

        // Scroll indicators
        if (godList.size() > 3) {
            if (scrollOffset > 0) {
                graphics.drawString(this.font, "▲", leftPos + 112, topPos + 58, TEXT_SECONDARY, false);
            }
            if (scrollOffset < godList.size() - 3) {
                graphics.drawString(this.font, "▼", leftPos + 112, topPos + 88, TEXT_SECONDARY, false);
            }
        }

        // ── Separator ────────────────────────────────────────────────
        graphics.fill(leftPos + 4, topPos + 110, leftPos + imageWidth - 4, topPos + 111, BORDER_OUTER);

        // "Inventory" label
        graphics.drawString(this.font, this.playerInventoryTitle, leftPos + 8, topPos + 115, TEXT_SECONDARY, false);

        // Player inventory slots
        int invStartY = 126;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotBg(graphics, leftPos + 7 + col * 18, topPos + invStartY + row * 18);
            }
        }
        // Hotbar
        for (int col = 0; col < 9; col++) {
            drawSlotBg(graphics, leftPos + 7 + col * 18, topPos + invStartY + 58);
        }
    }

    private void renderDivineStatus(GuiGraphics graphics) {
        var player = Minecraft.getInstance().player;
        if (player == null)
            return;

        player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
            int infoX = leftPos + 8;
            int infoY = topPos + 18;

            if (!cap.hasDedication()) {
                graphics.drawString(this.font, "§7No deity", infoX, infoY, TEXT_SECONDARY, false);
                graphics.drawString(this.font, "§7Select a god below", infoX, infoY + 10, TEXT_SECONDARY, false);
                return;
            }

            String godId = cap.getDedicatedGod();
            GodRegistry.getGod(godId).ifPresent(god -> {
                int wp = cap.getWorshipPoints(godId);
                GodData.RankThreshold rank = god.getRankForWP(wp);
                String rankName = rank != null ? rank.name() : "Unranked";

                // Dedicated god name
                graphics.drawString(this.font, "§b" + god.getDisplayName(), infoX, infoY, TEXT_PRIMARY, false);

                // Rank + WP on same line
                String rankWP = "§a" + rankName + " §7— §e" + wp + " WP";
                graphics.drawString(this.font, rankWP, infoX, infoY + 12, TEXT_PRIMARY, false);

                // Progress bar to next rank
                renderRankProgressBar(graphics, god, wp, infoX, infoY + 24);
            });
        });
    }

    private void renderRankProgressBar(GuiGraphics graphics, GodData god, int wp, int x, int y) {
        int barWidth = 100;
        int barHeight = 6;

        // Find current and next thresholds
        int currentThreshold = 0;
        int nextThreshold = 0;
        boolean hasNext = false;

        for (int i = 0; i < god.getRankThresholds().size(); i++) {
            if (wp >= god.getRankThresholds().get(i).wpRequired()) {
                currentThreshold = god.getRankThresholds().get(i).wpRequired();
                if (i + 1 < god.getRankThresholds().size()) {
                    nextThreshold = god.getRankThresholds().get(i + 1).wpRequired();
                    hasNext = true;
                }
            }
        }

        // Background
        graphics.fill(x, y, x + barWidth, y + barHeight, BAR_BG);

        // Fill
        float progress;
        if (!hasNext) {
            progress = 1.0f; // Max rank
        } else {
            int range = nextThreshold - currentThreshold;
            progress = range > 0 ? (float) (wp - currentThreshold) / range : 0;
        }

        int fillWidth = (int) (barWidth * Math.min(1.0f, progress));
        int fillColor = progress >= 1.0f ? BAR_FILL_FULL : BAR_FILL;
        if (fillWidth > 0) {
            graphics.fill(x, y, x + fillWidth, y + barHeight, fillColor);
        }

        // Border
        graphics.fill(x, y, x + barWidth, y + 1, BORDER_OUTER);
        graphics.fill(x, y + barHeight - 1, x + barWidth, y + barHeight, BORDER_OUTER);
        graphics.fill(x, y, x + 1, y + barHeight, BORDER_OUTER);
        graphics.fill(x + barWidth - 1, y, x + barWidth, y + barHeight, BORDER_OUTER);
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
        graphics.fill(x, y, x + w, y + h, BG_PANEL);
        graphics.fill(x, y, x + w, y + 1, BORDER_OUTER);
        graphics.fill(x, y, x + 1, y + h, BORDER_OUTER);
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
