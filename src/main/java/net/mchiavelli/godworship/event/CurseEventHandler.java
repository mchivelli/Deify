package net.mchiavelli.godworship.event;

import net.mchiavelli.godworship.GodWorship;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.effect.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = GodWorship.MOD_ID)
public class CurseEventHandler {

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            List<MobEffectInstance> curses = new ArrayList<>();
            for (MobEffectInstance effect : player.getActiveEffects()) {
                if (effect.getEffect() instanceof ModEffects.CurseEffect) {
                    curses.add(effect);
                }
            }

            if (!curses.isEmpty()) {
                player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
                    cap.setPersistentEffects(curses);
                });
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
                List<MobEffectInstance> persistent = cap.getPersistentEffects();
                if (!persistent.isEmpty()) {
                    for (MobEffectInstance effect : persistent) {
                        player.addEffect(effect);
                    }
                    // Clear from capability after applying to entity, as logic is now handled by
                    // vanilla entity effect ticking
                    cap.clearPersistentEffects();
                }
            });
        }
    }
}
