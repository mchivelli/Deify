package net.mchiavelli.godworship.util;

import com.mojang.logging.LogUtils;
import net.mchiavelli.godworship.data.GodData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.util.List;

/**
 * Utility class for dynamic effect resolution and application.
 * <p>
 * <strong>No hardcoded effect references.</strong> All effects are resolved at
 * runtime
 * from ResourceLocation strings defined in god JSON files.
 * </p>
 */
public final class EffectHelper {

    private static final Logger LOGGER = LogUtils.getLogger();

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
     * Resolves an effect string (e.g., "minecraft:fire_resistance") to a MobEffect
     * instance
     * via the Forge registry. Returns null if not found.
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
