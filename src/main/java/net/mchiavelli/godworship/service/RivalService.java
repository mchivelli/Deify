package net.mchiavelli.godworship.service;

import com.mojang.logging.LogUtils;
import net.mchiavelli.godworship.data.GodData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.slf4j.Logger;

/**
 * Service handling rival god penalties and consequences.
 * All penalty logic is centralized here for maintainability.
 */
public final class RivalService {

    private static final Logger LOGGER = LogUtils.getLogger();

    private RivalService() {
    } // Utility class

    /**
     * Applies penalties when a player switches from one god to a rival god.
     * This is intended to be a significant consequence — switching gods is not
     * free.
     */
    public static void applyRivalSwitchPenalty(ServerPlayer player, GodData oldGod, GodData newGod) {
        LOGGER.info("[GodWorship] {} is switching from {} to rival {} — applying penalties",
                player.getName().getString(), oldGod.getDisplayName(), newGod.getDisplayName());

        // Negative effects: weakness, slowness, mining fatigue
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 2400, 1)); // 2 minutes
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 2400, 0)); // 2 minutes
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 1200, 1)); // 1 minute
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0)); // 10 seconds

        // Lightning strike as divine punishment
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 2.0F, 0.5F);

        // Damage (but don't kill — leave at half heart minimum)
        float damage = Math.min(player.getHealth() - 1.0F, 10.0F);
        if (damage > 0) {
            player.hurt(player.damageSources().magic(), damage);
        }

        // Message
        player.sendSystemMessage(Component.translatable("message.godworship.rival_penalty",
                oldGod.getDisplayName(), newGod.getDisplayName()));
    }

    /**
     * Checks if worshipping a target god would anger the player's current deity.
     * Returns true if the target is a rival of the player's dedicated god.
     */
    public static boolean isRivalAction(String dedicatedGodId, String targetGodId, GodData dedicatedGod) {
        return dedicatedGod.isRival(targetGodId);
    }
}
