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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.player.Inventory;

import java.util.*;

/**
 * Screen for the Worshipping Altar — displays god info, rank, WP progress,
 * dedication controls, and offering slot.
 */
public class WorshippingAltarScreen extends AbstractContainerScreen<WorshippingAltarMenu> {

    // ── Color Palette ────────────────────────────────────────────────────
    private static final int BG_DARK = 0xFF0B0B1A;
    private static final int BG_PANEL = 0xFF12122A;
    private static final int BG_INNER = 0xFF0E0E20;
    private static final int BORDER_OUTER = 0xFF2A2A55;
    private static final int BORDER_HIGHLIGHT = 0xFF3D3D7A;
    private static final int SLOT_BG = 0xFF14142E;
    private static final int SLOT_BORDER_DARK = 0xFF0D0D28;
    private static final int SLOT_BORDER_LIGHT = 0xFF3A3A6E;
    private static final int ACCENT_GOLD = 0xFFD4AF37;
    private static final int ACCENT_CYAN = 0xFF00D4FF;
    private static final int TEXT_WHITE = 0xFFEEEEEE;
    private static final int TEXT_GRAY = 0xFF8888AA;
    private static final int TEXT_DIM = 0xFF555577;
    private static final int BAR_BG = 0xFF1A1A35;
    private static final int BAR_FILL = 0xFF6B3FA0;
    private static final int BAR_GLOW = 0xFF8B5CF6;
    private static final int BAR_FULL = 0xFFD4AF37;
    private static final int GOD_ENTRY_BG = 0xFF161630;
    private static final int GOD_ENTRY_HOVER = 0xFF1E1E42;
    private static final int GOD_ENTRY_SELECTED = 0xFF1A1A50;

    // Domain colors
    private static final Map<String, Integer> DOMAIN_COLORS = Map.ofEntries(
            Map.entry("death", 0xFF8B5CF6),
            Map.entry("fire", 0xFFEF4444),
            Map.entry("nature", 0xFF22C55E),
            Map.entry("storm", 0xFF3B82F6),
            Map.entry("war", 0xFFDC2626),
            Map.entry("order", 0xFF60A5FA),
            Map.entry("life", 0xFF34D399),
            Map.entry("knowledge", 0xFFF59E0B),
            Map.entry("technology", 0xFF94A3B8),
            Map.entry("ambition", 0xFFF97316));

    // Layout constants - all content must fit within these bounds
    private static final int CONTENT_LEFT = 6;
    private static final int CONTENT_RIGHT = 6; // margin from right edge
    private static final int GOD_LIST_Y = 98; // MCHIAVELLI: Moved up to make room for inventory
    private static final int GOD_ENTRY_H = 16;
    private static final int GOD_ENTRY_GAP = 2;
    private static final int MAX_VISIBLE_GODS = 4;
    private static final int INV_Y = 174;

    // Scrolling state
    private int scrollOffset = 0;
    private List<GodData> godList = Collections.emptyList();
    private int hoveredGodIndex = -1;
    private String selectedGodId = ""; // Two-step: click to preview, Dedicate to confirm

    // Button references
    private Button offerButton;
    private Button dedicateButton;
    private final List<Button> godButtons = new ArrayList<>();

    public WorshippingAltarScreen(WorshippingAltarMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        this.imageWidth = 256;
        this.imageHeight = 256;
    }

    @Override
    protected void init() {
        super.init();

        godList = new ArrayList<>(GodRegistry.getAllGods());
        godList.sort(Comparator.comparing(GodData::getDisplayName));

        // Offer button next to the slot
        offerButton = Button.builder(
                Component.translatable("gui.godworship.worship"), button -> {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
                })
                .bounds(this.leftPos + 205, this.topPos + 52, 30, 18)
                .build();
        this.addRenderableWidget(offerButton);

        // Dedicate button — moved to right panel under Offer button
        dedicateButton = Button.builder(
                Component.translatable("gui.godworship.dedicate"), button -> {
                    if (!selectedGodId.isEmpty()) {
                        ModNetworking.sendToServer(new DedicateRequestPacket(selectedGodId));
                    }
                })
                .bounds(this.leftPos + imageWidth - CONTENT_RIGHT - 50, this.topPos + 76, 46, 16)
                .build();
        dedicateButton.visible = false;
        this.addRenderableWidget(dedicateButton);

        rebuildGodButtons();
    }

    private void rebuildGodButtons() {
        for (Button btn : godButtons) {
            this.removeWidget(btn);
        }
        godButtons.clear();
        // God buttons are handled via mouseClicked — no invisible buttons needed
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (godList.size() > MAX_VISIBLE_GODS) {
            scrollOffset = Math.max(0, Math.min(scrollOffset - (int) delta, godList.size() - MAX_VISIBLE_GODS));
            rebuildGodButtons();
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int visibleCount = Math.min(MAX_VISIBLE_GODS, godList.size() - scrollOffset);
            int contentW = imageWidth - CONTENT_LEFT - CONTENT_RIGHT;
            for (int i = 0; i < visibleCount; i++) {
                int entryX = leftPos + CONTENT_LEFT;
                int entryY = topPos + GOD_LIST_Y + (i * (GOD_ENTRY_H + GOD_ENTRY_GAP));
                if (mouseX >= entryX && mouseX < entryX + contentW
                        && mouseY >= entryY && mouseY < entryY + GOD_ENTRY_H) {
                    int godIndex = scrollOffset + i;
                    GodData god = godList.get(godIndex);
                    // Toggle selection (click again to deselect)
                    if (selectedGodId.equals(god.getId())) {
                        selectedGodId = "";
                    } else {
                        selectedGodId = god.getId();
                    }
                    updateDedicateButton();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void updateDedicateButton() {
        if (dedicateButton == null)
            return;
        var player = Minecraft.getInstance().player;
        String dedicatedGodId = "";
        if (player != null) {
            var capOpt = player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).resolve();
            if (capOpt.isPresent())
                dedicatedGodId = capOpt.get().getDedicatedGod();
        }
        // Show Dedicate button only if a god is selected AND it's not already dedicated
        dedicateButton.visible = !selectedGodId.isEmpty() && !selectedGodId.equals(dedicatedGodId);
        dedicateButton.active = dedicateButton.visible;
    }

    @Override
    protected void renderBg(GuiGraphics gfx, float partialTick, int mouseX, int mouseY) {
        int cW = imageWidth - CONTENT_LEFT - CONTENT_RIGHT;

        // ── Main Background ──────────────────────────────────────────
        drawPanel(gfx, leftPos, topPos, imageWidth, imageHeight);
        drawDoubleBorder(gfx, leftPos, topPos, imageWidth, imageHeight);

        // Top accent line
        gfx.fill(leftPos + 3, topPos + 2, leftPos + imageWidth - 3, topPos + 3, ACCENT_GOLD);

        // Title (centered)
        Component titleText = Component.translatable("gui.godworship.altar_title");
        int titleWidth = this.font.width(titleText);
        gfx.drawString(this.font, titleText, leftPos + (imageWidth - titleWidth) / 2, topPos + 6, ACCENT_GOLD, false);

        int rightPanelW = 75;
        int rightPanelH = 78; // Ends at 18+78 = 96
        int leftPanelW = cW - rightPanelW - 4;
        int leftPanelH = 64; // Ends at 18+64 = 82

        // ── God Status Panel (left) ──────────────────────────────────
        drawInnerPanel(gfx, leftPos + CONTENT_LEFT, topPos + 18, leftPanelW, leftPanelH);
        renderGodStatus(gfx, leftPanelW - 12);

        // ── Offering Panel (right) ───────────────────────────────────
        int offerPanelX = leftPos + imageWidth - CONTENT_RIGHT - rightPanelW;
        drawInnerPanel(gfx, offerPanelX, topPos + 18, rightPanelW, rightPanelH);

        Component offerLabel = Component.translatable("gui.godworship.offering");
        int olw = this.font.width(offerLabel);
        gfx.drawString(this.font, offerLabel, offerPanelX + (rightPanelW - olw) / 2, topPos + 22, TEXT_GRAY, false);

        // Slot background at correct position
        drawSlotBg(gfx, leftPos + 183, topPos + 51);

        // ── God Selection Header ─────────────────────────────────────
        gfx.fill(leftPos + CONTENT_LEFT, topPos + 84, leftPos + imageWidth - CONTENT_RIGHT, topPos + 85, BORDER_OUTER);
        Component chooseLabel = Component.translatable("gui.godworship.choose_god");
        gfx.drawString(this.font, chooseLabel, leftPos + CONTENT_LEFT + 4, topPos + 88, ACCENT_GOLD, false);

        // Scroll indicators
        if (godList.size() > MAX_VISIBLE_GODS) {
            int arrowX = leftPos + imageWidth - CONTENT_RIGHT - 10;
            if (scrollOffset > 0)
                gfx.drawString(this.font, "\u25B2", arrowX, topPos + 86, TEXT_GRAY, false);
            if (scrollOffset < godList.size() - MAX_VISIBLE_GODS)
                gfx.drawString(this.font, "\u25BC", arrowX, topPos + 94, TEXT_GRAY, false);
        }

        // ── God List Entries ─────────────────────────────────────────
        renderGodList(gfx, mouseX, mouseY, cW);

        // ── Separator + Inventory ────────────────────────────────────
        gfx.fill(leftPos + CONTENT_LEFT, topPos + INV_Y - 8, leftPos + imageWidth - CONTENT_RIGHT, topPos + INV_Y - 7,
                BORDER_OUTER);
        gfx.drawString(this.font, this.playerInventoryTitle, leftPos + 47, topPos + INV_Y - 5, TEXT_GRAY, false);

        // Player inventory slot backgrounds
        int invX = 46;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotBg(gfx, leftPos + invX + col * 18, topPos + INV_Y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotBg(gfx, leftPos + invX + col * 18, topPos + INV_Y + 58);
        }
    }

    private void renderGodStatus(GuiGraphics gfx, int maxTextWidth) {
        var player = Minecraft.getInstance().player;
        if (player == null)
            return;

        player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
            int px = leftPos + CONTENT_LEFT + 6;
            int py = topPos + 24;

            if (!cap.hasDedication()) {
                gfx.drawString(this.font, Component.translatable("gui.godworship.no_dedication"), px, py + 8, TEXT_GRAY,
                        false);
                gfx.drawString(this.font, Component.translatable("gui.godworship.select_below"), px, py + 22, TEXT_DIM,
                        false);
                return;
            }

            String godId = cap.getDedicatedGod();
            GodRegistry.getGod(godId).ifPresent(god -> {
                int wp = cap.getWorshipPoints(godId);
                GodData.RankThreshold rank = god.getRankForWP(wp);
                String rankName = rank != null ? rank.name() : "Unranked";
                int domainColor = getDomainColor(god.getDomain());
                int iconSize = 18;
                renderGodIcon(gfx, god, px + maxTextWidth - iconSize, py, iconSize);
                int textW = maxTextWidth - iconSize - 4;

                // God name
                String godName = god.getDisplayName();
                if (this.font.width(godName) > textW)
                    godName = this.font.plainSubstrByWidth(godName, textW - 8) + "...";
                gfx.drawString(this.font, godName, px, py, ACCENT_CYAN, false);

                // Description (truncated)
                String desc = god.getDescription();
                if (!desc.isEmpty()) {
                    if (this.font.width(desc) > textW)
                        desc = this.font.plainSubstrByWidth(desc, textW - 8) + "...";
                    gfx.drawString(this.font, desc, px, py + 12, TEXT_DIM, false);
                }

                // Domain + Alignment
                String domainAlign = capitalize(god.getDomain()) + " \u00B7 " + formatAlignment(god.getAlignment());
                if (this.font.width(domainAlign) > textW)
                    domainAlign = this.font.plainSubstrByWidth(domainAlign, textW - 8) + "...";
                gfx.drawString(this.font, domainAlign, px, py + 24, domainColor, false);

                // Rank + WP
                String rankWP = rankName + " \u2014 " + wp + " WP";
                gfx.drawString(this.font, rankWP, px, py + 36, ACCENT_GOLD, false);

                // Progress bar (fits within panel)
                int barW = Math.min(maxTextWidth, 170);
                renderProgressBar(gfx, god, wp, px, py + 50, barW, 5);
            });
        });
    }

    private void renderGodList(GuiGraphics gfx, int mouseX, int mouseY, int contentW) {
        var player = Minecraft.getInstance().player;
        String dedicatedGodId = "";
        if (player != null) {
            var capOpt = player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).resolve();
            if (capOpt.isPresent())
                dedicatedGodId = capOpt.get().getDedicatedGod();
        }

        int visibleCount = Math.min(MAX_VISIBLE_GODS, godList.size() - scrollOffset);
        hoveredGodIndex = -1;

        for (int i = 0; i < visibleCount; i++) {
            int godIndex = scrollOffset + i;
            GodData god = godList.get(godIndex);
            int entryX = leftPos + CONTENT_LEFT;
            int entryY = topPos + GOD_LIST_Y + (i * (GOD_ENTRY_H + GOD_ENTRY_GAP));
            int entryW = contentW;

            boolean isHovered = mouseX >= entryX && mouseX < entryX + entryW
                    && mouseY >= entryY && mouseY < entryY + GOD_ENTRY_H;
            boolean isDedicated = god.getId().equals(dedicatedGodId);
            boolean isSelected = god.getId().equals(selectedGodId);
            if (isHovered)
                hoveredGodIndex = godIndex;

            // Background
            int bgColor = isSelected ? GOD_ENTRY_SELECTED : (isHovered ? GOD_ENTRY_HOVER : GOD_ENTRY_BG);
            gfx.fill(entryX, entryY, entryX + entryW, entryY + GOD_ENTRY_H, bgColor);
            // Selected highlight border
            if (isSelected) {
                gfx.fill(entryX, entryY, entryX + entryW, entryY + 1, ACCENT_CYAN);
                gfx.fill(entryX, entryY + GOD_ENTRY_H - 1, entryX + entryW, entryY + GOD_ENTRY_H, ACCENT_CYAN);
            }

            // Domain color stripe
            int domainColor = getDomainColor(god.getDomain());
            gfx.fill(entryX, entryY, entryX + 3, entryY + GOD_ENTRY_H, domainColor);
            renderGodIcon(gfx, god, entryX + 5, entryY + 2, 12);

            // Top/bottom border
            gfx.fill(entryX, entryY, entryX + entryW, entryY + 1, BORDER_OUTER);
            gfx.fill(entryX, entryY + GOD_ENTRY_H - 1, entryX + entryW, entryY + GOD_ENTRY_H, BORDER_OUTER);

            // God name (single line, truncated)
            String godName = god.getDisplayName();
            int maxNameW = entryW - 34;
            if (this.font.width(godName) > maxNameW)
                godName = this.font.plainSubstrByWidth(godName, maxNameW - 8) + "...";
            int nameColor = isDedicated ? ACCENT_CYAN : (isSelected ? ACCENT_GOLD : TEXT_WHITE);
            gfx.drawString(this.font, godName, entryX + 19, entryY + 4, nameColor, false);

            // Dedicated star
            if (isDedicated)
                gfx.drawString(this.font, "\u2605", entryX + entryW - 12, entryY + 4, ACCENT_GOLD, false);
            // Selected arrow indicator
            else if (isSelected)
                gfx.drawString(this.font, "\u25B6", entryX + entryW - 12, entryY + 4, ACCENT_CYAN, false);
        }
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gfx);
        super.render(gfx, mouseX, mouseY, partialTick);
        this.renderTooltip(gfx, mouseX, mouseY);

        if (hoveredGodIndex >= 0 && hoveredGodIndex < godList.size()) {
            renderGodTooltip(gfx, godList.get(hoveredGodIndex), mouseX, mouseY);
        }
    }

    private void renderGodTooltip(GuiGraphics gfx, GodData god, int mouseX, int mouseY) {
        List<Component> tip = new ArrayList<>();
        tip.add(Component.literal("\u00A7b\u00A7l" + god.getDisplayName()));
        if (!god.getDescription().isEmpty())
            tip.add(Component.literal("\u00A77" + god.getDescription()));
        tip.add(Component.literal("\u00A78Domain: \u00A7f" + capitalize(god.getDomain())
                + "  \u00A78Align: \u00A7f" + formatAlignment(god.getAlignment())));
        tip.add(Component.literal("\u00A78Icon: \u00A7f" + god.getTextureWidth() + "x" + god.getTextureHeight()
                + " \u00A77(recommended 64x64 or 128x128)"));
        tip.add(Component
                .literal("\u00A78Sacrifice: \u00A7e\u00D7" + String.format("%.1f", god.getSacrificeMultiplier())));
        if (!god.getDedicationBuffs().isEmpty()) {
            StringBuilder b = new StringBuilder("\u00A78Buffs: ");
            for (GodData.BuffEntry buff : god.getDedicationBuffs()) {
                b.append("\u00A7a").append(formatEffectName(buff.effect()));
                if (buff.amplifier() > 0)
                    b.append(" ").append(toRoman(buff.amplifier() + 1));
                b.append(" ");
            }
            tip.add(Component.literal(b.toString().trim()));
        }
        if (!god.getRequiredItems().isEmpty()) {
            StringBuilder items = new StringBuilder("\u00A78Offerings: ");
            int shown = 0;
            for (ResourceLocation item : god.getRequiredItems()) {
                if (shown > 0)
                    items.append("\u00A77, ");
                items.append("\u00A7f").append(formatItemName(item));
                if (++shown >= 3) {
                    items.append("\u00A77...");
                    break;
                }
            }
            tip.add(Component.literal(items.toString()));
        }
        if (!god.getRankThresholds().isEmpty()) {
            StringBuilder r = new StringBuilder("\u00A78Ranks: ");
            for (int i = 0; i < god.getRankThresholds().size(); i++) {
                if (i > 0)
                    r.append("\u00A77 \u2192 ");
                r.append("\u00A7e").append(god.getRankThresholds().get(i).name());
            }
            tip.add(Component.literal(r.toString()));
        }
        if (!god.getRivalGods().isEmpty()) {
            StringBuilder rv = new StringBuilder("\u00A78Rivals: ");
            for (int i = 0; i < god.getRivalGods().size(); i++) {
                if (i > 0)
                    rv.append("\u00A77, ");
                String rid = god.getRivalGods().get(i);
                rv.append("\u00A7c").append(GodRegistry.getGod(rid).map(GodData::getDisplayName).orElse(rid));
            }
            tip.add(Component.literal(rv.toString()));
        }
        gfx.renderComponentTooltip(this.font, tip, mouseX, mouseY);
    }

    private void renderProgressBar(GuiGraphics gfx, GodData god, int wp, int x, int y, int barWidth, int barHeight) {
        int currentThreshold = 0, nextThreshold = 0;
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

        gfx.fill(x, y, x + barWidth, y + barHeight, BAR_BG);
        float progress = !hasNext ? 1.0f
                : (nextThreshold - currentThreshold > 0
                        ? (float) (wp - currentThreshold) / (nextThreshold - currentThreshold)
                        : 0);
        int fillWidth = (int) (barWidth * Math.min(1.0f, progress));
        if (fillWidth > 0) {
            gfx.fill(x, y, x + fillWidth, y + barHeight, progress >= 1.0f ? BAR_FULL : BAR_FILL);
            gfx.fill(x, y, x + fillWidth, y + 1, BAR_GLOW);
        }
        drawRectBorder(gfx, x, y, barWidth, barHeight, BORDER_OUTER);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    // ── Drawing Helpers ──────────────────────────────────────────────────

    private void drawPanel(GuiGraphics gfx, int x, int y, int w, int h) {
        gfx.fill(x, y, x + w, y + h, BG_PANEL);
    }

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
        drawRectBorder(gfx, x, y, w, h, BORDER_OUTER);
    }

    private void drawRectBorder(GuiGraphics gfx, int x, int y, int w, int h, int color) {
        gfx.fill(x, y, x + w, y + 1, color);
        gfx.fill(x, y + h - 1, x + w, y + h, color);
        gfx.fill(x, y, x + 1, y + h, color);
        gfx.fill(x + w - 1, y, x + w, y + h, color);
    }

    private void drawSlotBg(GuiGraphics gfx, int x, int y) {
        gfx.fill(x, y, x + 18, y + 18, SLOT_BG);
        gfx.fill(x, y, x + 18, y + 1, SLOT_BORDER_DARK);
        gfx.fill(x, y, x + 1, y + 18, SLOT_BORDER_DARK);
        gfx.fill(x, y + 17, x + 18, y + 18, SLOT_BORDER_LIGHT);
        gfx.fill(x + 17, y, x + 18, y + 18, SLOT_BORDER_LIGHT);
    }

    // ── String Formatting Helpers ────────────────────────────────────────

    private static int getDomainColor(String domain) {
        return DOMAIN_COLORS.getOrDefault(normalizeDomainKey(domain), 0xFF9999BB);
    }

    private static String normalizeDomainKey(String domain) {
        if (domain == null || domain.isBlank()) {
            return "";
        }
        String key = domain.toLowerCase(Locale.ROOT);
        int comma = key.indexOf(',');
        if (comma >= 0) {
            key = key.substring(0, comma);
        }
        return key.trim();
    }

    private void renderGodIcon(GuiGraphics gfx, GodData god, int x, int y, int size) {
        ResourceLocation texture = god.getTexture();
        int texW = Math.max(1, god.getTextureWidth());
        int texH = Math.max(1, god.getTextureHeight());

        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(texture);
        if (resource.isPresent()) {
            gfx.blit(texture, x, y, 0, 0, size, size, texW, texH);
            drawRectBorder(gfx, x, y, size, size, BORDER_OUTER);
            return;
        }

        int fallbackColor = DOMAIN_COLORS.getOrDefault(normalizeDomainKey(god.getDomain()), 0xFF9999BB);
        gfx.fill(x, y, x + size, y + size, 0xFF101020);
        gfx.fill(x + 1, y + 1, x + size - 1, y + size - 1, fallbackColor);
        drawRectBorder(gfx, x, y, size, size, BORDER_OUTER);
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty())
            return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }

    private static String formatAlignment(String alignment) {
        if (alignment == null || alignment.isEmpty())
            return "Unknown";
        return switch (alignment.toLowerCase()) {
            case "lawful_good" -> "Lawful Good";
            case "lawful_neutral" -> "Lawful Neutral";
            case "lawful_evil" -> "Lawful Evil";
            case "neutral_good" -> "Neutral Good";
            case "neutral" -> "True Neutral";
            case "neutral_evil" -> "Neutral Evil";
            case "chaotic_good" -> "Chaotic Good";
            case "chaotic_neutral" -> "Chaotic Neutral";
            case "chaotic_evil" -> "Chaotic Evil";
            default -> capitalize(alignment.replace('_', ' '));
        };
    }

    private static String formatEffectName(String effectId) {
        String name = effectId.contains(":") ? effectId.substring(effectId.indexOf(':') + 1) : effectId;
        String[] parts = name.split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (!sb.isEmpty())
                sb.append(" ");
            sb.append(capitalize(part));
        }
        return sb.toString();
    }

    private static String formatItemName(ResourceLocation item) {
        String[] parts = item.getPath().split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (!sb.isEmpty())
                sb.append(" ");
            sb.append(capitalize(part));
        }
        if (!"minecraft".equals(item.getNamespace())) {
            sb.append(" (").append(item.getNamespace()).append(")");
        }
        return sb.toString();
    }

    private static String toRoman(int num) {
        return switch (num) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(num);
        };
    }
}
