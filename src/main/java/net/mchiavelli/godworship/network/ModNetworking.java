package net.mchiavelli.godworship.network;

import com.mojang.logging.LogUtils;
import net.mchiavelli.godworship.GodWorship;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import org.slf4j.Logger;

/**
 * Central networking hub for the God Worship mod.
 * Registers all packet types and provides send utilities.
 */
public class ModNetworking {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GodWorship.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private static int packetId = 0;

    private static int nextId() {
        return packetId++;
    }

    /**
     * Registers all packet types. Must be called during mod construction.
     */
    public static void register() {
        // Server → Client: Full capability sync
        CHANNEL.messageBuilder(SyncCapabilityPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncCapabilityPacket::encode)
                .decoder(SyncCapabilityPacket::decode)
                .consumerMainThread(SyncCapabilityPacket::handle)
                .add();

        // Client → Server: Dedication request from altar GUI
        CHANNEL.messageBuilder(DedicateRequestPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .encoder(DedicateRequestPacket::encode)
                .decoder(DedicateRequestPacket::decode)
                .consumerMainThread(DedicateRequestPacket::handle)
                .add();

        // Client → Server: Worship request from altar GUI
        CHANNEL.messageBuilder(WorshipRequestPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .encoder(WorshipRequestPacket::encode)
                .decoder(WorshipRequestPacket::decode)
                .consumerMainThread(WorshipRequestPacket::handle)
                .add();

        // Client → Server: Invocation request from Devotion GUI
        CHANNEL.messageBuilder(InvocationRequestPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .encoder(InvocationRequestPacket::encode)
                .decoder(InvocationRequestPacket::decode)
                .consumerMainThread(InvocationRequestPacket::handle)
                .add();

        LOGGER.info("[GodWorship] Network channel registered with {} packet type(s)", packetId);
    }

    // ── Send Utilities ──────────────────────────────────────────────────

    /** Send a packet to a specific player (server → client). */
    public static void sendToPlayer(Object packet, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    /** Send a packet to the server (client → server). */
    public static void sendToServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }
}
