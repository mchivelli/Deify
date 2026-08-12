package net.mchiavelli.godworship.util;

import com.mojang.logging.LogUtils;
import net.mchiavelli.godworship.data.GodData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.util.List;
import java.util.UUID;

/**
 * Utility class for dynamic effect resolution and application.
 * <p>
 * <strong>No hardcoded effect references.</strong> All effects are resolved at
 * runtime from ResourceLocation strings defined in god JSON files.
 * </p>
 */
public final class EffectHelper {

    private static final Logger LOGGER = LogUtils.getLogger();

    // Stable UUID namespace for god attribute modifiers (deterministic per
    // god+attribute)
    private static final String MODIFIER_UUID_PREFIX = "godworship_attr_";

    private EffectHelper() {
    } // Utility class

    /**
     * Applies a list of buffs to a player, resolving effect IDs dynamically.
     */
    public static void applyBuffs(ServerPlayer player, List<GodData.BuffEntry> buffs) {
        for (GodData.BuffEntry buff : buffs) {
            MobEffect effect = resolveEffect(buff.effect());
            if (effect == null) {
                LOGGER.warn("[GodWorship] Unknown effect '{}' — skipping", buff.effect());
                continue;
            }

            int duration = buff.duration();
            // Duration of -1 means "infinite" (use max int for Forge)
            if (duration < 0) {
                duration = Integer.MAX_VALUE;
            }

            player.addEffect(new MobEffectInstance(effect, duration, buff.amplifier(), false, true, true));
        }
    }

    /**
     * Applies only the dedication (permanent) buffs from a god definition.
     */
    public static void applyDedicationBuffs(ServerPlayer player, GodData god) {
        applyBuffs(player, god.getDedicationBuffs());
    }

    /**
     * Removes the dedication buffs that a god grants.
     */
    public static void removeDedicationBuffs(ServerPlayer player, GodData god) {
        for (GodData.BuffEntry buff : god.getDedicationBuffs()) {
            MobEffect effect = resolveEffect(buff.effect());
            if (effect != null) {
                player.removeEffect(effect);
            }
        }
    }

    /**
     * Updates attribute modifiers for a god based on current worship points.
     * Removes old modifiers and applies new ones scaled to current WP.
     * Call this whenever WP changes.
     */
    public static void updateAttributeModifiers(ServerPlayer player, GodData god, int wp) {
        for (GodData.AttributeModifierEntry entry : god.getAttributeModifiers()) {
            Attribute attribute = resolveAttribute(entry.attribute());
            if (attribute == null) {
                LOGGER.warn("[GodWorship] Unknown attribute '{}' — skipping", entry.attribute());
                continue;
            }

            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null) {
                LOGGER.warn("[GodWorship] Player has no attribute instance for '{}' — skipping", entry.attribute());
                continue;
            }

            // Use a deterministic UUID per god+attribute combination
            UUID modifierUUID = UUID.nameUUIDFromBytes(
                    (MODIFIER_UUID_PREFIX + god.getId() + "_" + entry.attribute()).getBytes());
            String modifierName = "GodWorship:" + god.getId() + ":" + entry.attribute();

            // Remove old modifier if present
            AttributeModifier existing = instance.getModifier(modifierUUID);
            if (existing != null) {
                instance.removeModifier(existing);
            }

            // Only apply if WP > 0
            if (wp > 0) {
                double value = entry.baseAmount() * wp;
                AttributeModifier.Operation operation = parseOperation(entry.operation());
                AttributeModifier modifier = new AttributeModifier(modifierUUID, modifierName, value, operation);
                instance.addPermanentModifier(modifier);
            }
        }
    }

    /**
     * Removes all attribute modifiers for a god from a player.
     * Called when a player un-dedicates or dies (if resetOnDeath).
     */
    public static void removeAttributeModifiers(ServerPlayer player, GodData god) {
        for (GodData.AttributeModifierEntry entry : god.getAttributeModifiers()) {
            Attribute attribute = resolveAttribute(entry.attribute());
            if (attribute == null)
                continue;

            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null)
                continue;

            UUID modifierUUID = UUID.nameUUIDFromBytes(
                    (MODIFIER_UUID_PREFIX + god.getId() + "_" + entry.attribute()).getBytes());
            AttributeModifier existing = instance.getModifier(modifierUUID);
            if (existing != null) {
                instance.removeModifier(existing);
            }
        }
    }

    /**
     * Resolves an effect string (e.g., "minecraft:fire_resistance") to a MobEffect
     * instance via the Forge registry. Returns null if not found.
     */
    public static MobEffect resolveEffect(String effectId) {
        try {
            ResourceLocation location = new ResourceLocation(effectId);
            return ForgeRegistries.MOB_EFFECTS.getValue(location);
        } catch (Exception e) {
            LOGGER.error("[GodWorship] Invalid effect ResourceLocation: '{}'", effectId, e);
            return null;
        }
    }

    /**
     * Resolves an attribute string (e.g., "minecraft:generic.attack_damage") to an
     * Attribute instance via the Forge registry. Returns null if not found.
     */
    public static Attribute resolveAttribute(String attributeId) {
        try {
            ResourceLocation location = new ResourceLocation(attributeId);
            return ForgeRegistries.ATTRIBUTES.getValue(location);
        } catch (Exception e) {
            LOGGER.error("[GodWorship] Invalid attribute ResourceLocation: '{}'", attributeId, e);
            return null;
        }
    }

    private static AttributeModifier.Operation parseOperation(String op) {
        return switch (op.toLowerCase()) {
            case "multiply_base" -> AttributeModifier.Operation.MULTIPLY_BASE;
            case "multiply_total" -> AttributeModifier.Operation.MULTIPLY_TOTAL;
            default -> AttributeModifier.Operation.ADDITION;
        };
    }

    /**
     * Plays the standard worship sound effect at the player's position.
     */
    public static void playWorshipSound(ServerPlayer player) {
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    /**
     * Plays the sacrifice sound effect at the player's position.
     */
    public static void playSacrificeSound(ServerPlayer player) {
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /**
     * Plays the dedication sound effect at the player's position.
     */
    public static void playDedicationSound(ServerPlayer player) {
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    /**
     * Calculates the WP rank multiplier for scaling awards.
     * Higher ranks earn WP faster.
     */
    public static double getRankMultiplier(GodData god, int currentWP) {
        int rankIndex = god.getRankIndex(currentWP);
        // Each rank adds 0.2x multiplier: Devotee=1.0, Acolyte=1.2, Zealot=1.4, etc.
        return 1.0 + (rankIndex * 0.2);
    }
}
