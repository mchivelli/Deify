package net.mchiavelli.godworship.event;

import net.mchiavelli.godworship.GodWorship;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Optional;

@Mod.EventBusSubscriber(modid = GodWorship.MOD_ID)
public class CombatWPHandler {

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        Entity source = event.getSource().getEntity();
        if (!(source instanceof ServerPlayer player))
            return;

        player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
            String godId = cap.getDedicatedGod();
            if (godId.isEmpty())
                return;

            Optional<GodData> godOpt = GodRegistry.getGod(godId);
            if (godOpt.isEmpty())
                return;
            GodData god = godOpt.get();

            int wpGain = 0;
            Entity target = event.getEntity();

            // Bosses
            if (target instanceof WitherBoss || target instanceof EnderDragon) {
                wpGain = 50;
            }
            // Players
            else if (target instanceof Player targetPlayer) {
                wpGain = 10;
                // Check if rival
                Optional<String> targetGod = targetPlayer.getCapability(PlayerGodCapabilityProvider.CAPABILITY)
                        .map(c -> c.getDedicatedGod());

                if (targetGod.isPresent() && !targetGod.get().isEmpty()) {
                    if (god.isRival(targetGod.get())) {
                        wpGain += 20; // Bonus for killing rival
                        player.displayClientMessage(Component.translatable("message.godworship.rival_killed", 20),
                                true);
                    } else if (targetGod.get().equals(godId)) {
                        wpGain = -50; // Penalty for killing ally!
                        player.displayClientMessage(Component.translatable("message.godworship.betrayal", -50), true);
                    }
                }
            }
            // Mobs (Enemy interface)
            else if (target instanceof Enemy) {
                // Diminishing returns or cap? For now, flat rate.
                // Only grant if cooldown allows?
                // Or small amount.
                wpGain = 1;
            }

            if (wpGain != 0) {
                // Apply combat multiplier if War god?
                // Could be a specialized buff in future.

                cap.addWorshipPoints(godId, wpGain);
                // Sync
                net.mchiavelli.godworship.capability.CapabilityEvents.syncCapabilityToClient(player);

                // Optional: Action bar message for significant gains
                if (Math.abs(wpGain) >= 5) {
                    player.displayClientMessage(Component.translatable("message.godworship.combat_wp", wpGain), true);
                }
            }
        });
    }
}
