package net.mchiavelli.godworship.event;

import net.mchiavelli.godworship.GodWorship;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Optional;

@Mod.EventBusSubscriber(modid = GodWorship.MOD_ID)
public class FavorDecayScheduler {

    // Reduce favor every Minecraft day (24000 ticks)
    private static final int DECAY_INTERVAL = 24000;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide)
            return;

        if (event.player.tickCount % DECAY_INTERVAL == 0) {
            ServerPlayer player = (ServerPlayer) event.player;
            player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
                String godId = cap.getDedicatedGod();
                if (godId.isEmpty())
                    return;

                Optional<GodData> godOpt = GodRegistry.getGod(godId);
                if (godOpt.isEmpty())
                    return;
                GodData god = godOpt.get();

                double decayRate = god.getFavorDecayRate();
                if (decayRate > 0) {
                    int currentWp = cap.getWorshipPoints(godId);
                    int loss = (int) (currentWp * decayRate);
                    if (loss == 0 && currentWp > 0 && decayRate > 0)
                        loss = 1; // Minimum decay

                    if (loss > 0) {
                        cap.addWorshipPoints(godId, -loss);
                        // Optional: Notify daily decay? Might be spammy.
                        // player.displayClientMessage(Component.translatable("message.godworship.favor_decay",
                        // loss), true);
                        net.mchiavelli.godworship.capability.CapabilityEvents.syncCapabilityToClient(player);
                    }
                }
            });
        }
    }
}
