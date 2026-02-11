package net.mchiavelli.godworship.capability;

import com.mojang.logging.LogUtils;
import net.mchiavelli.godworship.GodWorship;
import net.mchiavelli.godworship.network.ModNetworking;
import net.mchiavelli.godworship.network.SyncCapabilityPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Forge event handlers for capability registration, attachment, cloning, and
 * syncing.
 */
@Mod.EventBusSubscriber(modid = GodWorship.MOD_ID)
public class CapabilityEvents {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation CAPABILITY_ID = new ResourceLocation(GodWorship.MOD_ID, "player_god_data");

    @Mod.EventBusSubscriber(modid = GodWorship.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModBusEvents {
        @SubscribeEvent
        public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
            event.register(PlayerGodCapability.class);
            LOGGER.debug("[GodWorship] Registered PlayerGodCapability");
        }
    }

    /**
     * Attach the god capability to every player entity.
     */
    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(CAPABILITY_ID, new PlayerGodCapabilityProvider());
        }
    }

    /**
     * On player respawn or dimension change, copy capability data from the old
     * player.
     */
    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(oldCap -> {
            event.getEntity().getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(newCap -> {
                newCap.copyFrom(oldCap);
                LOGGER.debug("[GodWorship] Copied capability data on player clone for {}",
                        event.getEntity().getName().getString());
            });
        });
        event.getOriginal().invalidateCaps();
    }

    /**
     * On player login, sync the full capability to the client.
     */
    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            syncCapabilityToClient(serverPlayer);
        }
    }

    /**
     * On respawn, sync capability to the client again.
     */
    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            syncCapabilityToClient(serverPlayer);
        }
    }

    /**
     * On dimension change, sync capability to the client.
     */
    @SubscribeEvent
    public static void onPlayerChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            syncCapabilityToClient(serverPlayer);
        }
    }

    /**
     * Utility: sends the full capability snapshot to a specific client.
     */
    public static void syncCapabilityToClient(ServerPlayer player) {
        player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
            ModNetworking.sendToPlayer(new SyncCapabilityPacket(cap.serializeNBT()), player);
        });
    }
}
