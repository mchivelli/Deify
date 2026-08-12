package net.mchiavelli.godworship.client;

import net.mchiavelli.godworship.capability.PlayerGodCapability;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.mchiavelli.godworship.network.InvocationRequestPacket;
import net.mchiavelli.godworship.network.ModNetworking;
import net.mchiavelli.godworship.network.WorshipRequestPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

/**
 * Player Devotion GUI — multi-god prayer screen.
 * Left panel: scrollable god list with WP per god.
 * Right panel: selected god's info, invocations (prayers), bonuses, curses.
 * Opened via keybind (default: P) or command.
 */
public class DevotionScreen extends Screen {

    // ── Color Palette ────────────────────────────────────────────────────
    private static final int BG_DARK = 0xFF0B0B1A;
    private static final int BG_PANEL = 0xFF12122A;
    private static final int BG_INNER = 0xFF0E0E20;
    private static final int BORDER_OUTER = 0xFF2A2A55;
    private static final int BORDER_HIGHLIGHT = 0xFF3D3D7A;
    private static final int ACCENT_GOLD = 0xFFD4AF37;
    private static final int ACCENT_CYAN = 0xFF00D4FF;
    private static final int ACCENT_GREEN = 0xFF22C55E;
    private static final int ACCENT_RED = 0xFFE94560;
    private static final int ACCENT_PURPLE = 0xFF8B5CF6;
    private static final int TEXT_WHITE = 0xFFEEEEEE;
    private static final int TEXT_GRAY = 0xFF8888AA;
    private static final int TEXT_DIM = 0xFF555577;
    private static final int BAR_BG = 0xFF1A1A35;
    private static final int BAR_FILL = 0xFF6B3FA0;
    private static final int BAR_GLOW = 0xFF8B5CF6;
    private static final int BAR_FULL = 0xFFD4AF37;
    private static final int ENTRY_BG = 0xFF161630;
    private static final int ENTRY_HOVER = 0xFF1E1E42;
    private static final int ENTRY_SELECTED = 0xFF1A1A50;
    private static final int INV_ENTRY_BG = 0xFF141428;
    private static final int INV_ENTRY_HOVER = 0xFF1C1C3E;
    private static final int INV_ENTRY_DISABLED = 0xFF101020;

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
            Map.entry("ambition", 0xFFF97316)
    );

    // Layout
    private static final int GUI_WIDTH = 340;
    private static final int GUI_HEIGHT = 240;
    private static final int LEFT_PANEL_W = 110;
    private static final int GOD_ENTRY_H = 20;
    private static final int GOD_ENTRY_GAP = 2;
    private static final int INV_ENTRY_H = 14;
    private static final int INV_ENTRY_GAP = 1;

    // State
    private List<GodData> godList = Collections.emptyList();
    private String selectedGodId = "";
    private int godScrollOffset = 0;
    private int invScrollOffset = 0;
    private int hoveredInvIndex = -1;

    public DevotionScreen() {
        super(Component.translatable("gui.godworship.devotion_title"));
    }

    @Override
    protected void init() {
        super.init();
        godList = new ArrayList<>(GodRegistry.getAllGods());
        godList.sort(Comparator.comparing(GodData::getDisplayName));

        // Auto-select dedicated god if any
        var player = Minecraft.getInstance().player;
        if (player != null) {
            player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
                if (cap.hasDedication()) {
                    selectedGodId = cap.getDedicatedGod();
                } else if (!godList.isEmpty()) {
                    selectedGodId = godList.get(0).getId();
                }
            });
        }
    }

    // ── Rendering ────────────────────────────────────────────────────────

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gfx);

        int gx = (this.width - GUI_WIDTH) / 2;
        int gy = (this.height - GUI_HEIGHT) / 2;

        // Main panel
        gfx.fill(gx, gy, gx + GUI_WIDTH, gy + GUI_HEIGHT, BG_PANEL);
        drawDoubleBorder(gfx, gx, gy, GUI_WIDTH, GUI_HEIGHT);
        gfx.fill(gx + 3, gy + 2, gx + GUI_WIDTH - 3, gy + 3, ACCENT_GOLD);

        // Title
        int tw = this.font.width(this.title);
        gfx.drawString(this.font, this.title, gx + (GUI_WIDTH - tw) / 2, gy + 6, ACCENT_GOLD, false);

        var player = Minecraft.getInstance().player;
        if (player == null) return;

        player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
            renderLeftPanel(gfx, gx, gy, cap, mouseX, mouseY);
            renderRightPanel(gfx, gx, gy, cap, mouseX, mouseY);
        });

        super.render(gfx, mouseX, mouseY, partialTick);

        // Render tooltip for hovered invocation
        if (hoveredInvIndex >= 0) {
            renderInvocationTooltip(gfx, mouseX, mouseY);
        }
    }

    // ── Left Panel: God List ─────────────────────────────────────────────

    private void renderLeftPanel(GuiGraphics gfx, int gx, int gy, PlayerGodCapability cap, int mx, int my) {
        int px = gx + 6;
        int py = gy + 18;
        int pw = LEFT_PANEL_W;
        int ph = GUI_HEIGHT - 24;

        drawInnerPanel(gfx, px, py, pw, ph);

        // Header
        gfx.drawString(this.font, Component.translatable("gui.godworship.gods_header"), px + 4, py + 3, ACCENT_GOLD, false);
        gfx.fill(px + 2, py + 13, px + pw - 2, py + 14, BORDER_OUTER);

        String dedicatedId = cap.hasDedication() ? cap.getDedicatedGod() : "";

        int listY = py + 16;
        int maxVisible = (ph - 18) / (GOD_ENTRY_H + GOD_ENTRY_GAP);
        int visibleCount = Math.min(maxVisible, godList.size() - godScrollOffset);

        for (int i = 0; i < visibleCount; i++) {
            int godIdx = godScrollOffset + i;
            GodData god = godList.get(godIdx);
            int ey = listY + i * (GOD_ENTRY_H + GOD_ENTRY_GAP);
            int ew = pw - 4;
            int ex = px + 2;

            boolean isHovered = mx >= ex && mx < ex + ew && my >= ey && my < ey + GOD_ENTRY_H;
            boolean isSelected = god.getId().equals(selectedGodId);
            boolean isDedicated = god.getId().equals(dedicatedId);
            int wp = cap.getWorshipPoints(god.getId());

            int bg = isSelected ? ENTRY_SELECTED : (isHovered ? ENTRY_HOVER : ENTRY_BG);
            gfx.fill(ex, ey, ex + ew, ey + GOD_ENTRY_H, bg);

            // Domain color stripe
            int dc = DOMAIN_COLORS.getOrDefault(normalizeDomainKey(god.getDomain()), 0xFF9999BB);
            gfx.fill(ex, ey, ex + 2, ey + GOD_ENTRY_H, dc);

            renderGodIcon(gfx, god, ex + 4, ey + 4, 12);

            // God name (truncated)
            String name = god.getDisplayName();
            int maxNameW = ew - 22;
            if (isDedicated) maxNameW -= 8;
            if (this.font.width(name) > maxNameW)
                name = this.font.plainSubstrByWidth(name, maxNameW - 6) + "..";
            int nameColor = isDedicated ? ACCENT_CYAN : (isSelected ? ACCENT_GOLD : TEXT_WHITE);
            gfx.drawString(this.font, name, ex + 19, ey + 2, nameColor, false);

            // WP display
            String wpStr = wp + " WP";
            gfx.drawString(this.font, wpStr, ex + 19, ey + 11, TEXT_DIM, false);

            // Star for dedicated
            if (isDedicated) {
                gfx.drawString(this.font, "\u2605", ex + ew - 10, ey + 2, ACCENT_GOLD, false);
            }
        }

        // Scroll indicators
        if (godList.size() > maxVisible) {
            if (godScrollOffset > 0)
                gfx.drawString(this.font, "\u25B2", px + pw - 10, py + 3, TEXT_GRAY, false);
            if (godScrollOffset < godList.size() - maxVisible)
                gfx.drawString(this.font, "\u25BC", px + pw - 10, py + ph - 10, TEXT_GRAY, false);
        }
    }

    // ── Right Panel: God Details + Invocations ──────────────────────────

    private void renderRightPanel(GuiGraphics gfx, int gx, int gy, PlayerGodCapability cap, int mx, int my) {
        int px = gx + LEFT_PANEL_W + 12;
        int py = gy + 18;
        int pw = GUI_WIDTH - LEFT_PANEL_W - 18;
        int ph = GUI_HEIGHT - 24;

        drawInnerPanel(gfx, px, py, pw, ph);

        hoveredInvIndex = -1;

        Optional<GodData> godOpt = GodRegistry.getGod(selectedGodId);
        if (godOpt.isEmpty()) {
            Component hint = Component.translatable("gui.godworship.select_god_hint");
            int hw = this.font.width(hint);
            gfx.drawString(this.font, hint, px + (pw - hw) / 2, py + 20, TEXT_DIM, false);
            return;
        }

        GodData god = godOpt.get();
        int wp = cap.getWorshipPoints(selectedGodId);
        GodData.RankThreshold rank = god.getRankForWP(wp);
        String rankName = rank != null ? rank.name() : "Unranked";
        int domainColor = DOMAIN_COLORS.getOrDefault(normalizeDomainKey(god.getDomain()), 0xFF9999BB);

        int cx = px + 4;
        int cy = py + 4;
        int contentW = pw - 8;
        int iconSize = 24;

        renderGodIcon(gfx, god, cx + contentW - iconSize, cy, iconSize);
        int textW = contentW - iconSize - 4;

        // God name + domain
        String godName = god.getDisplayName();
        if (this.font.width(godName) > textW)
            godName = this.font.plainSubstrByWidth(godName, textW - 8) + "...";
        gfx.drawString(this.font, godName, cx, cy, ACCENT_CYAN, false);
        cy += 11;

        String domainAlign = capitalize(god.getDomain()) + " \u00B7 " + formatAlignment(god.getAlignment());
        if (this.font.width(domainAlign) > textW)
            domainAlign = this.font.plainSubstrByWidth(domainAlign, textW - 8) + "...";
        gfx.drawString(this.font, domainAlign, cx, cy, domainColor, false);
        cy += 11;

        // Rank + WP + progress bar
        gfx.drawString(this.font, rankName + " \u2014 " + wp + " WP", cx, cy, ACCENT_GOLD, false);
        cy += 10;
        renderProgressBar(gfx, god, wp, cx, cy, contentW, 4);
        cy += 8;

        // ── Prayers / Invocations Section ───────────────────────────
        gfx.fill(cx - 2, cy, cx + contentW + 2, cy + 1, BORDER_OUTER);
        gfx.drawString(this.font, Component.translatable("gui.godworship.prayers"), cx, cy + 3, ACCENT_PURPLE, false);
        cy += 14;

        // Standard worship (Pray for buffs)
        {
            boolean canPray = wp >= god.getWorshipCost() && cap.hasDedication() && cap.getDedicatedGod().equals(selectedGodId);
            int entryBg = canPray ? INV_ENTRY_BG : INV_ENTRY_DISABLED;
            boolean hovered = mx >= cx && mx < cx + contentW && my >= cy && my < cy + INV_ENTRY_H;
            if (hovered && canPray) entryBg = INV_ENTRY_HOVER;
            gfx.fill(cx, cy, cx + contentW, cy + INV_ENTRY_H, entryBg);
            gfx.fill(cx, cy, cx + 2, cy + INV_ENTRY_H, ACCENT_GREEN);

            String prayText = "Pray (" + god.getWorshipCost() + " WP)";
            int prayColor = canPray ? TEXT_WHITE : TEXT_DIM;
            gfx.drawString(this.font, prayText, cx + 5, cy + 3, prayColor, false);

            // Buff summary on right
            if (!god.getActiveBuffs().isEmpty()) {
                StringBuilder bs = new StringBuilder();
                for (int i = 0; i < Math.min(2, god.getActiveBuffs().size()); i++) {
                    if (i > 0) bs.append(", ");
                    bs.append(formatEffectName(god.getActiveBuffs().get(i).effect()));
                }
                String bsStr = bs.toString();
                int bsw = this.font.width(bsStr);
                if (bsw > contentW / 2) bsStr = this.font.plainSubstrByWidth(bsStr, contentW / 2 - 6) + "..";
                gfx.drawString(this.font, bsStr, cx + contentW - this.font.width(bsStr) - 2, cy + 3, TEXT_DIM, false);
            }

            if (hovered && canPray) hoveredInvIndex = -2; // Special index for standard pray
            cy += INV_ENTRY_H + INV_ENTRY_GAP;
        }

        // God invocations
        List<GodData.Invocation> invocations = god.getInvocations();
        int maxInvVisible = (py + ph - cy - 50) / (INV_ENTRY_H + INV_ENTRY_GAP);
        int invVisible = Math.min(maxInvVisible, invocations.size() - invScrollOffset);

        for (int i = 0; i < invVisible; i++) {
            int invIdx = invScrollOffset + i;
            GodData.Invocation inv = invocations.get(invIdx);

            boolean canAfford = wp >= inv.wpCost();
            int myRankIdx = god.getRankIndex(wp);
            int reqRankIdx = -1;
            for (int r = 0; r < god.getRankThresholds().size(); r++) {
                if (god.getRankThresholds().get(r).name().equalsIgnoreCase(inv.minRank())) {
                    reqRankIdx = r;
                    break;
                }
            }
            boolean rankOk = reqRankIdx == -1 || myRankIdx >= reqRankIdx;
            boolean canCast = canAfford && rankOk;

            int entryBg = canCast ? INV_ENTRY_BG : INV_ENTRY_DISABLED;
            boolean hovered = mx >= cx && mx < cx + contentW && my >= cy && my < cy + INV_ENTRY_H;
            if (hovered && canCast) entryBg = INV_ENTRY_HOVER;
            gfx.fill(cx, cy, cx + contentW, cy + INV_ENTRY_H, entryBg);

            // Type color stripe
            int typeColor = getTypeColor(inv.type());
            gfx.fill(cx, cy, cx + 2, cy + INV_ENTRY_H, typeColor);

            // Name
            String invName = inv.displayName();
            int maxInvNameW = contentW - 50;
            if (this.font.width(invName) > maxInvNameW)
                invName = this.font.plainSubstrByWidth(invName, maxInvNameW - 6) + "..";
            gfx.drawString(this.font, invName, cx + 5, cy + 3, canCast ? TEXT_WHITE : TEXT_DIM, false);

            // Cost
            String costStr = inv.wpCost() + " WP";
            int costColor = canAfford ? ACCENT_GOLD : ACCENT_RED;
            gfx.drawString(this.font, costStr, cx + contentW - this.font.width(costStr) - 2, cy + 3, costColor, false);

            if (hovered) hoveredInvIndex = invIdx;
            cy += INV_ENTRY_H + INV_ENTRY_GAP;
        }

        // Scroll indicators for invocations
        if (invocations.size() > maxInvVisible) {
            int arrowX = px + pw - 10;
            if (invScrollOffset > 0)
                gfx.drawString(this.font, "\u25B2", arrowX, py + 48, TEXT_GRAY, false);
            if (invScrollOffset < invocations.size() - maxInvVisible)
                gfx.drawString(this.font, "\u25BC", arrowX, py + ph - 52, TEXT_GRAY, false);
        }

        // ── Bonuses + Curses Footer ─────────────────────────────────
        int footerY = py + ph - 44;
        gfx.fill(cx - 2, footerY, cx + contentW + 2, footerY + 1, BORDER_OUTER);

        // Bonuses (compact)
        gfx.drawString(this.font, Component.translatable("gui.godworship.bonuses"), cx, footerY + 3, ACCENT_GREEN, false);
        int bonusX = cx + this.font.width(Component.translatable("gui.godworship.bonuses").getString()) + 6;
        if (!god.getDedicationBuffs().isEmpty()) {
            StringBuilder bb = new StringBuilder();
            for (int i = 0; i < Math.min(3, god.getDedicationBuffs().size()); i++) {
                if (i > 0) bb.append(", ");
                bb.append(formatEffectName(god.getDedicationBuffs().get(i).effect()));
            }
            if (god.getDedicationBuffs().size() > 3) bb.append("...");
            String bStr = bb.toString();
            if (this.font.width(bStr) > contentW - bonusX + cx)
                bStr = this.font.plainSubstrByWidth(bStr, contentW - bonusX + cx - 4) + "..";
            gfx.drawString(this.font, bStr, bonusX, footerY + 3, TEXT_WHITE, false);
        } else {
            gfx.drawString(this.font, "None", bonusX, footerY + 3, TEXT_DIM, false);
        }

        // Curses (compact)
        gfx.drawString(this.font, Component.translatable("gui.godworship.curses"), cx, footerY + 14, ACCENT_RED, false);
        int curseX = cx + this.font.width(Component.translatable("gui.godworship.curses").getString()) + 6;
        List<MobEffectInstance> curses = cap.getPersistentEffects();
        if (!curses.isEmpty()) {
            StringBuilder cb = new StringBuilder();
            for (int i = 0; i < Math.min(3, curses.size()); i++) {
                if (i > 0) cb.append(", ");
                MobEffect eff = curses.get(i).getEffect();
                cb.append(formatEffectId(ForgeRegistries.MOB_EFFECTS.getKey(eff)));
            }
            if (curses.size() > 3) cb.append("...");
            String cStr = cb.toString();
            if (this.font.width(cStr) > contentW - curseX + cx)
                cStr = this.font.plainSubstrByWidth(cStr, contentW - curseX + cx - 4) + "..";
            gfx.drawString(this.font, cStr, curseX, footerY + 14, TEXT_WHITE, false);
        } else {
            gfx.drawString(this.font, "None", curseX, footerY + 14, TEXT_DIM, false);
        }

        // Rank bonuses
        if (rank != null && !rank.bonusBuffs().isEmpty()) {
            gfx.drawString(this.font, "Rank:", cx, footerY + 25, ACCENT_CYAN, false);
            StringBuilder rb = new StringBuilder();
            for (int i = 0; i < Math.min(3, rank.bonusBuffs().size()); i++) {
                if (i > 0) rb.append(", ");
                rb.append(formatEffectName(rank.bonusBuffs().get(i).effect()));
            }
            gfx.drawString(this.font, rb.toString(), cx + this.font.width("Rank: "), footerY + 25, TEXT_WHITE, false);
        }
    }

    private void renderInvocationTooltip(GuiGraphics gfx, int mx, int my) {
        Optional<GodData> godOpt = GodRegistry.getGod(selectedGodId);
        if (godOpt.isEmpty()) return;
        GodData god = godOpt.get();

        List<Component> tip = new ArrayList<>();

        if (hoveredInvIndex == -2) {
            // Standard pray tooltip
            tip.add(Component.literal("\u00A7b\u00A7lPray to " + god.getDisplayName()));
            tip.add(Component.literal("\u00A77Costs \u00A7e" + god.getWorshipCost() + " WP\u00A77 to receive blessings."));
            if (!god.getActiveBuffs().isEmpty()) {
                tip.add(Component.literal(""));
                tip.add(Component.literal("\u00A78Grants:"));
                for (GodData.BuffEntry buff : god.getActiveBuffs()) {
                    String text = "\u00A7a  \u25CF " + formatEffectName(buff.effect());
                    if (buff.amplifier() > 0) text += " " + toRoman(buff.amplifier() + 1);
                    text += " \u00A78(" + (buff.duration() / 20) + "s)";
                    tip.add(Component.literal(text));
                }
            }
            tip.add(Component.literal("\u00A78Requires dedication to this god."));
        } else if (hoveredInvIndex >= 0 && hoveredInvIndex < god.getInvocations().size()) {
            GodData.Invocation inv = god.getInvocations().get(hoveredInvIndex);
            tip.add(Component.literal("\u00A7d\u00A7l" + inv.displayName()));
            tip.add(Component.literal("\u00A78Type: \u00A7f" + capitalize(inv.type())));
            tip.add(Component.literal("\u00A78Cost: \u00A7e" + inv.wpCost() + " WP"));
            if (inv.cooldownTicks() > 0)
                tip.add(Component.literal("\u00A78Cooldown: \u00A7f" + (inv.cooldownTicks() / 20) + "s"));
            if (!inv.minRank().isEmpty() && !inv.minRank().equalsIgnoreCase("none"))
                tip.add(Component.literal("\u00A78Min Rank: \u00A7e" + inv.minRank()));
            if (!inv.requiredTier().equalsIgnoreCase("NONE"))
                tip.add(Component.literal("\u00A78Requires: \u00A7f" + inv.requiredTier()));
            tip.add(Component.literal(""));
            tip.add(Component.literal("\u00A77Click to cast this prayer."));
        }

        if (!tip.isEmpty()) {
            gfx.renderComponentTooltip(this.font, tip, mx, my);
        }
    }

    // ── Input Handling ───────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        int gx = (this.width - GUI_WIDTH) / 2;
        int gy = (this.height - GUI_HEIGHT) / 2;

        // Left panel click — god selection
        int lpx = gx + 8;
        int lpy = gy + 34;
        int lpw = LEFT_PANEL_W - 4;
        int maxVisible = (GUI_HEIGHT - 42) / (GOD_ENTRY_H + GOD_ENTRY_GAP);
        int visibleCount = Math.min(maxVisible, godList.size() - godScrollOffset);

        for (int i = 0; i < visibleCount; i++) {
            int ey = lpy + i * (GOD_ENTRY_H + GOD_ENTRY_GAP);
            if (mouseX >= lpx && mouseX < lpx + lpw && mouseY >= ey && mouseY < ey + GOD_ENTRY_H) {
                int godIdx = godScrollOffset + i;
                selectedGodId = godList.get(godIdx).getId();
                invScrollOffset = 0;
                return true;
            }
        }

        // Right panel click — invocation casting
        int rpx = gx + LEFT_PANEL_W + 16;
        int rpw = GUI_WIDTH - LEFT_PANEL_W - 26;

        Optional<GodData> godOpt = GodRegistry.getGod(selectedGodId);
        if (godOpt.isEmpty()) return super.mouseClicked(mouseX, mouseY, button);
        GodData god = godOpt.get();

        var player = Minecraft.getInstance().player;
        if (player == null) return super.mouseClicked(mouseX, mouseY, button);

        var capOpt = player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).resolve();
        if (capOpt.isEmpty()) return super.mouseClicked(mouseX, mouseY, button);
        var cap = capOpt.get();
        int wp = cap.getWorshipPoints(selectedGodId);

        // Calculate the Y position of the invocation entries
        int invStartY = gy + 18 + 4 + 11 + 11 + 10 + 8 + 14; // matches renderRightPanel cy offsets
        int cx = rpx;

        // Check standard pray click
        {
            boolean canPray = wp >= god.getWorshipCost() && cap.hasDedication() && cap.getDedicatedGod().equals(selectedGodId);
            if (canPray && mouseX >= cx && mouseX < cx + rpw && mouseY >= invStartY && mouseY < invStartY + INV_ENTRY_H) {
                ModNetworking.sendToServer(new WorshipRequestPacket());
                return true;
            }
            invStartY += INV_ENTRY_H + INV_ENTRY_GAP;
        }

        // Check invocation clicks
        List<GodData.Invocation> invocations = god.getInvocations();
        int maxInvVisible = (gy + 18 + GUI_HEIGHT - 24 - invStartY - 50) / (INV_ENTRY_H + INV_ENTRY_GAP);
        int invVisible = Math.min(maxInvVisible, invocations.size() - invScrollOffset);

        for (int i = 0; i < invVisible; i++) {
            int invIdx = invScrollOffset + i;
            GodData.Invocation inv = invocations.get(invIdx);
            int ey = invStartY + i * (INV_ENTRY_H + INV_ENTRY_GAP);

            boolean canAfford = wp >= inv.wpCost();
            int myRankIdx = god.getRankIndex(wp);
            int reqRankIdx = -1;
            for (int r = 0; r < god.getRankThresholds().size(); r++) {
                if (god.getRankThresholds().get(r).name().equalsIgnoreCase(inv.minRank())) {
                    reqRankIdx = r;
                    break;
                }
            }
            boolean rankOk = reqRankIdx == -1 || myRankIdx >= reqRankIdx;

            if (canAfford && rankOk && mouseX >= cx && mouseX < cx + rpw && mouseY >= ey && mouseY < ey + INV_ENTRY_H) {
                ModNetworking.sendToServer(new InvocationRequestPacket(selectedGodId, inv.id()));
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int gx = (this.width - GUI_WIDTH) / 2;
        int gy = (this.height - GUI_HEIGHT) / 2;

        // Left panel scroll — god list
        if (mouseX >= gx + 6 && mouseX < gx + 6 + LEFT_PANEL_W) {
            int maxVisible = (GUI_HEIGHT - 42) / (GOD_ENTRY_H + GOD_ENTRY_GAP);
            if (godList.size() > maxVisible) {
                godScrollOffset = Math.max(0, Math.min(godScrollOffset - (int) delta, godList.size() - maxVisible));
            }
            return true;
        }

        // Right panel scroll — invocations
        if (mouseX >= gx + LEFT_PANEL_W + 12) {
            Optional<GodData> godOpt = GodRegistry.getGod(selectedGodId);
            if (godOpt.isPresent()) {
                int maxInvVisible = (GUI_HEIGHT - 120) / (INV_ENTRY_H + INV_ENTRY_GAP);
                int totalInv = godOpt.get().getInvocations().size();
                if (totalInv > maxInvVisible) {
                    invScrollOffset = Math.max(0, Math.min(invScrollOffset - (int) delta, totalInv - maxInvVisible));
                }
            }
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ── Progress Bar ─────────────────────────────────────────────────────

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
                : (nextThreshold - currentThreshold > 0 ? (float) (wp - currentThreshold) / (nextThreshold - currentThreshold) : 0);
        int fillWidth = (int) (barWidth * Math.min(1.0f, progress));
        if (fillWidth > 0) {
            gfx.fill(x, y, x + fillWidth, y + barHeight, progress >= 1.0f ? BAR_FULL : BAR_FILL);
            gfx.fill(x, y, x + fillWidth, y + 1, BAR_GLOW);
        }
        drawRectBorder(gfx, x, y, barWidth, barHeight, BORDER_OUTER);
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
        drawRectBorder(gfx, x, y, w, h, BORDER_OUTER);
    }

    private void drawRectBorder(GuiGraphics gfx, int x, int y, int w, int h, int color) {
        gfx.fill(x, y, x + w, y + 1, color);
        gfx.fill(x, y + h - 1, x + w, y + h, color);
        gfx.fill(x, y, x + 1, y + h, color);
        gfx.fill(x + w - 1, y, x + w, y + h, color);
    }

    // ── String/Color Helpers ─────────────────────────────────────────────

    private static int getTypeColor(String type) {
        return switch (type.toLowerCase()) {
            case "weather" -> 0xFF3B82F6;
            case "smite" -> 0xFFEF4444;
            case "buff" -> 0xFF22C55E;
            case "summon" -> 0xFF8B5CF6;
            case "targeted_effect" -> 0xFFEC4899;
            default -> 0xFF9999BB;
        };
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }

    private static String formatAlignment(String alignment) {
        if (alignment == null || alignment.isEmpty()) return "Unknown";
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
            if (!sb.isEmpty()) sb.append(" ");
            sb.append(capitalize(part));
        }
        return sb.toString();
    }

    private static String formatEffectId(ResourceLocation id) {
        if (id == null) return "Unknown";
        return formatEffectName(id.toString());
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

    private static String toRoman(int num) {
        return switch (num) {
            case 1 -> "I"; case 2 -> "II"; case 3 -> "III";
            case 4 -> "IV"; case 5 -> "V"; default -> String.valueOf(num);
        };
    }
}
