package net.mchiavelli.godworship.event;

import net.mchiavelli.godworship.GodWorship;
import net.mchiavelli.godworship.invocation.handlers.DeathShieldHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Listens for player death events and cancels the death if a divine death
 * shield is active (placed by DeathShieldHandler).
 */
@Mod.EventBusSubscriber(modid = GodWorship.MOD_ID)
public class DeathShieldListener {

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.level().isClientSide()) return;

        long expiry = player.getPersistentData().getLong(DeathShieldHandler.KEY_EXPIRY);
        if (expiry == 0) return;

        long now = player.level().getGameTime();

        // Shield has expired — clear it and allow death
        if (now > expiry) {
            player.getPersistentData().remove(DeathShieldHandler.KEY_EXPIRY);
            player.getPersistentData().remove(DeathShieldHandler.KEY_HEALTH);
            return;
        }

        // Shield is active — cancel death and revive
        event.setCanceled(true);

        float reviveHealth = player.getPersistentData().getFloat(DeathShieldHandler.KEY_HEALTH);
        if (reviveHealth <= 0) reviveHealth = 4.0F;

        // Clamp revive health to max health
        reviveHealth = Math.min(reviveHealth, player.getMaxHealth());
        player.setHealth(reviveHealth);

        // Apply brief regeneration
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, false, true, true));

        // Play totem-like sound
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.0F);

        // Clear the shield so it can't trigger again
        player.getPersistentData().remove(DeathShieldHandler.KEY_EXPIRY);
        player.getPersistentData().remove(DeathShieldHandler.KEY_HEALTH);
    }
}
