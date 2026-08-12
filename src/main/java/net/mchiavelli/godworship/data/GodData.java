package net.mchiavelli.godworship.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable representation of a god definition loaded from JSON.
 * All god data is data-driven — no hardcoded effect names or item requirements.
 */
public class GodData {

    private final String id;
    private final String displayName;
    private final String description;
    private final String alignment;
    private final String domain;
    private final List<BuffEntry> dedicationBuffs;
    private final List<BuffEntry> activeBuffs;
    private final List<ResourceLocation> requiredItems;
    private final double sacrificeMultiplier;
    private final int worshipInterval;
    private final int worshipCost;
    private final List<String> rivalGods;
    private final List<Invocation> invocations;
    private final List<ForbiddenAction> forbiddenActions;
    private final List<RankThreshold> rankThresholds;
    private final double favorDecayRate;
    // ── New fields ──────────────────────────────────────────────────────
    private final List<AttributeModifierEntry> attributeModifiers;
    private final List<String> killTargets;
    private final ResourceLocation texture;
    private final int textureWidth;
    private final int textureHeight;
    private final boolean witherTouch;
    private final boolean resetOnDeath;
    private final int xpPerPoint;

    private GodData(Builder builder) {
        this.id = builder.id;
        this.displayName = builder.displayName;
        this.description = builder.description;
        this.alignment = builder.alignment;
        this.domain = builder.domain;
        this.dedicationBuffs = Collections.unmodifiableList(builder.dedicationBuffs);
        this.activeBuffs = Collections.unmodifiableList(builder.activeBuffs);
        this.requiredItems = Collections.unmodifiableList(builder.requiredItems);
        this.sacrificeMultiplier = builder.sacrificeMultiplier;
        this.worshipInterval = builder.worshipInterval;
        this.worshipCost = builder.worshipCost;
        this.rivalGods = Collections.unmodifiableList(builder.rivalGods);
        this.rankThresholds = Collections.unmodifiableList(builder.rankThresholds);
        this.favorDecayRate = builder.favorDecayRate;
        this.invocations = Collections.unmodifiableList(builder.invocations);
        this.forbiddenActions = Collections.unmodifiableList(builder.forbiddenActions);
        this.attributeModifiers = Collections.unmodifiableList(builder.attributeModifiers);
        this.killTargets = Collections.unmodifiableList(builder.killTargets);
        this.texture = builder.texture;
        this.textureWidth = builder.textureWidth;
        this.textureHeight = builder.textureHeight;
        this.witherTouch = builder.witherTouch;
        this.resetOnDeath = builder.resetOnDeath;
        this.xpPerPoint = builder.xpPerPoint;
    }

    // ── Getters ──────────────────────────────────────────────────────────

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public String getAlignment() {
        return alignment;
    }

    public String getDomain() {
        return domain;
    }

    public List<BuffEntry> getDedicationBuffs() {
        return dedicationBuffs;
    }

    public List<BuffEntry> getActiveBuffs() {
        return activeBuffs;
    }

    public List<ResourceLocation> getRequiredItems() {
        return requiredItems;
    }

    public double getSacrificeMultiplier() {
        return sacrificeMultiplier;
    }

    public int getWorshipInterval() {
        return worshipInterval;
    }

    public int getWorshipCost() {
        return worshipCost;
    }

    public List<String> getRivalGods() {
        return rivalGods;
    }

    public List<RankThreshold> getRankThresholds() {
        return rankThresholds;
    }

    public double getFavorDecayRate() {
        return favorDecayRate;
    }

    public List<Invocation> getInvocations() {
        return invocations;
    }

    public List<ForbiddenAction> getForbiddenActions() {
        return forbiddenActions;
    }

    public List<AttributeModifierEntry> getAttributeModifiers() {
        return attributeModifiers;
    }

    /**
     * Entity type IDs (e.g. "minecraft:pillager") that grant WP when killed by a
     * worshiper.
     */
    public List<String> getKillTargets() {
        return killTargets;
    }

    /** Texture ResourceLocation for the god icon in the GUI. */
    public ResourceLocation getTexture() {
        return texture;
    }

    public int getTextureWidth() {
        return textureWidth;
    }

    public int getTextureHeight() {
        return textureHeight;
    }

    /** If true, attacking enemies inflicts Wither effect (scales with WP). */
    public boolean hasWitherTouch() {
        return witherTouch;
    }

    /** If true, worship points reset to 0 on death. */
    public boolean isResetOnDeath() {
        return resetOnDeath;
    }

    /** XP levels granted per worship point (for Xerion). 0 means disabled. */
    public int getXpPerPoint() {
        return xpPerPoint;
    }

    /**
     * Returns the highest rank the player qualifies for based on worship points.
     */
    public RankThreshold getRankForWP(int wp) {
        RankThreshold best = null;
        for (RankThreshold rank : rankThresholds) {
            if (wp >= rank.wpRequired()) {
                if (best == null || rank.wpRequired() > best.wpRequired()) {
                    best = rank;
                }
            }
        }
        return best;
    }

    /**
     * Returns the rank index (0-based) for a given WP amount. Used for multiplier
     * calculations.
     */
    public int getRankIndex(int wp) {
        int index = 0;
        for (int i = 0; i < rankThresholds.size(); i++) {
            if (wp >= rankThresholds.get(i).wpRequired()) {
                index = i;
            }
        }
        return index;
    }

    public boolean isRival(String otherGodId) {
        return rivalGods.contains(otherGodId);
    }

    // ── Nested Data Records ─────────────────────────────────────────────

    /**
     * A single buff/effect entry with dynamic effect resolution via
     * ResourceLocation.
     */
    public record BuffEntry(String effect, int duration, int amplifier) {
        public ResourceLocation effectLocation() {
            String safeEffect = effect == null ? "" : effect;
            ResourceLocation parsed = ResourceLocation.tryParse(safeEffect);
            return parsed != null ? parsed : new ResourceLocation("minecraft", "air");
        }
    }

    /**
     * A rank threshold defining progression milestones.
     */
    public record RankThreshold(String name, int wpRequired, List<BuffEntry> bonusBuffs) {
    }

    /**
     * Represents a divine invocation (spell/miracle) that can be cast.
     */
    public record Invocation(
            String id,
            String displayName,
            String type, // e.g. "weather", "summon"
            int wpCost,
            String minRank,
            int cooldownTicks,
            String handlerId,
            String requiredTier, // "NONE", "ALTAR", "SHRINE"
            JsonObject params // Custom parameters for the handler
    ) {
    }

    /**
     * Represents a forbidden action (sin) that angers the god.
     */
    public record ForbiddenAction(
            String type, // e.g. "break_block", "kill_entity", "sleep"
            String param, // e.g. block tag, entity ID
            int wpCost) {
    }

    /**
     * An attribute modifier that scales with worship points.
     * value = base_amount * wp
     * e.g. base_amount=0.2 and wp=5 -> +1.0 to the attribute.
     */
    public record AttributeModifierEntry(
            String attribute, // e.g. "minecraft:generic.attack_damage"
            double baseAmount, // amount per worship point
            String operation // "add", "multiply_base", "multiply_total"
    ) {
        public ResourceLocation attributeLocation() {
            return new ResourceLocation(attribute);
        }
    }

    // ── JSON Deserialization ────────────────────────────────────────────

    /**
     * Parses a GodData instance from a JsonObject. Returns null if the JSON is
     * invalid.
     */
    public static GodData fromJson(JsonObject json) {
        try {
            Builder builder = new Builder();

            builder.id = getStringOrThrow(json, "id");
            builder.displayName = getStringOrDefault(json, "display_name", builder.id);
            builder.description = getStringOrDefault(json, "description", "");
            builder.alignment = getStringOrDefault(json, "alignment", "neutral");
            builder.domain = getStringOrDefault(json, "domain", "unknown");

            // Dedication buffs
            if (json.has("dedication_buffs")) {
                builder.dedicationBuffs = parseBuffList(json.getAsJsonArray("dedication_buffs"));
            } else if (json.has("dedication_buff")) {
                // Support single buff object for backwards compatibility
                JsonElement elem = json.get("dedication_buff");
                if (elem.isJsonObject()) {
                    BuffEntry entry = parseBuff(elem.getAsJsonObject());
                    if (entry != null)
                        builder.dedicationBuffs.add(entry);
                } else if (elem.isJsonArray()) {
                    builder.dedicationBuffs = parseBuffList(elem.getAsJsonArray());
                }
            }

            // Active buffs
            if (json.has("active_buffs")) {
                builder.activeBuffs = parseBuffList(json.getAsJsonArray("active_buffs"));
            }

            // Required items
            if (json.has("required_items")) {
                JsonArray items = json.getAsJsonArray("required_items");
                for (JsonElement item : items) {
                    ResourceLocation parsedItem = ResourceLocation.tryParse(item.getAsString());
                    if (parsedItem != null) {
                        builder.requiredItems.add(parsedItem);
                    }
                }
            }

            // Numeric properties
            builder.sacrificeMultiplier = getDoubleOrDefault(json, "sacrifice_multiplier", 1.0);
            builder.worshipInterval = getIntOrDefault(json, "worship_interval", 600);
            builder.worshipCost = getIntOrDefault(json, "worship_cost", 10);
            builder.favorDecayRate = getDoubleOrDefault(json, "favor_decay_rate", 0.0);

            // Texture (defaults to godworship:textures/gui/gods/<id>.png)
            ResourceLocation defaultTexture = new ResourceLocation("godworship",
                    "textures/gui/gods/" + builder.id + ".png");
            builder.texture = json.has("texture")
                    ? parseResourceLocation(getStringOrDefault(json, "texture", defaultTexture.toString()),
                            defaultTexture)
                    : defaultTexture;

            if (json.has("texture_dimensions")) {
                JsonElement dims = json.get("texture_dimensions");
                if (dims.isJsonArray()) {
                    JsonArray arr = dims.getAsJsonArray();
                    if (arr.size() >= 2) {
                        builder.textureWidth = arr.get(0).getAsInt();
                        builder.textureHeight = arr.get(1).getAsInt();
                    }
                } else if (dims.isJsonObject()) {
                    JsonObject dimObj = dims.getAsJsonObject();
                    builder.textureWidth = getIntOrDefault(dimObj, "width", builder.textureWidth);
                    builder.textureHeight = getIntOrDefault(dimObj, "height", builder.textureHeight);
                }
            }

            // Rival gods
            if (json.has("rival_gods")) {
                JsonArray rivals = json.getAsJsonArray("rival_gods");
                for (JsonElement rival : rivals) {
                    builder.rivalGods.add(rival.getAsString());
                }
            }

            // Rank thresholds
            if (json.has("rank_thresholds")) {
                JsonArray ranks = json.getAsJsonArray("rank_thresholds");
                for (JsonElement rankElem : ranks) {
                    JsonObject rankObj = rankElem.getAsJsonObject();
                    String name = getStringOrThrow(rankObj, "name");
                    int wpReq = getIntOrDefault(rankObj, "wp_required", 0);
                    List<BuffEntry> bonusBuffs = rankObj.has("bonus_buffs")
                            ? parseBuffList(rankObj.getAsJsonArray("bonus_buffs"))
                            : Collections.emptyList();
                    builder.rankThresholds.add(new RankThreshold(name, wpReq, bonusBuffs));
                }
            }

            // Invocations
            if (json.has("invocations")) {
                JsonArray invs = json.getAsJsonArray("invocations");
                for (JsonElement elem : invs) {
                    JsonObject obj = elem.getAsJsonObject();
                    String id = getStringOrThrow(obj, "id");
                    String name = getStringOrDefault(obj, "display_name", id);
                    String type = getStringOrDefault(obj, "type", "generic");
                    int cost = getIntOrDefault(obj, "wp_cost", 10);
                    String rank = getStringOrDefault(obj, "min_rank", "Devotee");
                    int cooldown = getIntOrDefault(obj, "cooldown_ticks", 0);
                    String handler = getStringOrDefault(obj, "handler", "");
                    String tier = getStringOrDefault(obj, "required_tier", "NONE");
                    JsonObject params = obj.has("params") ? obj.getAsJsonObject("params") : new JsonObject();
                    builder.invocations
                            .add(new Invocation(id, name, type, cost, rank, cooldown, handler, tier, params));
                }
            }

            // Forbidden Actions (Sins)
            if (json.has("forbidden_actions")) {
                JsonArray sins = json.getAsJsonArray("forbidden_actions");
                for (JsonElement elem : sins) {
                    JsonObject obj = elem.getAsJsonObject();
                    String type = getStringOrThrow(obj, "type");
                    String param = getStringOrDefault(obj, "param", "");
                    int cost = getIntOrDefault(obj, "wp_cost", 1);
                    builder.forbiddenActions.add(new ForbiddenAction(type, param, cost));
                }
            }

            // Attribute Modifiers (scalable buffs per WP)
            if (json.has("attribute_modifiers")) {
                JsonArray mods = json.getAsJsonArray("attribute_modifiers");
                for (JsonElement elem : mods) {
                    JsonObject obj = elem.getAsJsonObject();
                    String attr = getStringOrThrow(obj, "attribute");
                    double baseAmount = getDoubleOrDefault(obj, "base_amount", 0.0);
                    String operation = getStringOrDefault(obj, "operation", "add");
                    builder.attributeModifiers.add(new AttributeModifierEntry(attr, baseAmount, operation));
                }
            }

            // Kill Targets (entity IDs that grant WP when killed by this god's worshiper)
            if (json.has("kill_targets")) {
                JsonArray targets = json.getAsJsonArray("kill_targets");
                for (JsonElement elem : targets) {
                    builder.killTargets.add(elem.getAsString());
                }
            }

            // Special flags
            builder.witherTouch = json.has("wither_touch") && json.get("wither_touch").getAsBoolean();
            builder.resetOnDeath = json.has("reset_on_death") && json.get("reset_on_death").getAsBoolean();
            builder.xpPerPoint = getIntOrDefault(json, "xp_per_point", 0);

            return new GodData(builder);
        } catch (Exception e) {
            return null;
        }
    }

    // ── JSON Helpers ────────────────────────────────────────────────────

    private static List<BuffEntry> parseBuffList(JsonArray array) {
        List<BuffEntry> buffs = new ArrayList<>();
        for (JsonElement elem : array) {
            BuffEntry entry = parseBuff(elem.getAsJsonObject());
            if (entry != null)
                buffs.add(entry);
        }
        return buffs;
    }

    private static BuffEntry parseBuff(JsonObject obj) {
        String effect = getStringOrDefault(obj, "effect", null);
        if (effect == null)
            return null;
        int duration = getIntOrDefault(obj, "duration", 600);
        int amplifier = getIntOrDefault(obj, "amplifier", 0);
        return new BuffEntry(effect, duration, amplifier);
    }

    private static String getStringOrThrow(JsonObject obj, String key) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) {
            throw new IllegalArgumentException("Missing required field: " + key);
        }
        return obj.get(key).getAsString();
    }

    private static String getStringOrDefault(JsonObject obj, String key, String defaultVal) {
        return obj.has(key) && obj.get(key).isJsonPrimitive() ? obj.get(key).getAsString() : defaultVal;
    }

    private static int getIntOrDefault(JsonObject obj, String key, int defaultVal) {
        return obj.has(key) && obj.get(key).isJsonPrimitive() ? obj.get(key).getAsInt() : defaultVal;
    }

    private static double getDoubleOrDefault(JsonObject obj, String key, double defaultVal) {
        return obj.has(key) && obj.get(key).isJsonPrimitive() ? obj.get(key).getAsDouble() : defaultVal;
    }

    private static ResourceLocation parseResourceLocation(String value, ResourceLocation defaultVal) {
        ResourceLocation parsed = ResourceLocation.tryParse(value);
        return parsed != null ? parsed : defaultVal;
    }

    // ── Builder ─────────────────────────────────────────────────────────

    private static class Builder {
        String id;
        String displayName;
        String description;
        String alignment;
        String domain;
        List<BuffEntry> dedicationBuffs = new ArrayList<>();
        List<BuffEntry> activeBuffs = new ArrayList<>();
        List<ResourceLocation> requiredItems = new ArrayList<>();
        double sacrificeMultiplier = 1.0;
        int worshipInterval = 600;
        int worshipCost = 10;
        List<String> rivalGods = new ArrayList<>();
        List<RankThreshold> rankThresholds = new ArrayList<>();
        double favorDecayRate = 0.0;
        List<Invocation> invocations = new ArrayList<>();
        List<ForbiddenAction> forbiddenActions = new ArrayList<>();
        List<AttributeModifierEntry> attributeModifiers = new ArrayList<>();
        List<String> killTargets = new ArrayList<>();
        ResourceLocation texture = new ResourceLocation("godworship", "textures/gui/gods/default.png");
        int textureWidth = 64;
        int textureHeight = 64;
        boolean witherTouch = false;
        boolean resetOnDeath = false;
        int xpPerPoint = 0;
    }
}
