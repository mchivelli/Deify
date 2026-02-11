package net.mchiavelli.godworship.network;

import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server → Client packet that synchronizes the full capability snapshot.
 * Sent on login, respawn, dimension change, and any authoritative data
 * mutation.
 */
public class SyncCapabilityPacket {

    private final CompoundTag capabilityData;

    public SyncCapabilityPacket(CompoundTag capabilityData) {
        this.capabilityData = capabilityData;
    }

    // ── Encoding / Decoding ─────────────────────────────────────────────

    public static void encode(SyncCapabilityPacket packet, FriendlyByteBuf buf) {
        buf.writeNbt(packet.capabilityData);
    }

    public static SyncCapabilityPacket decode(FriendlyByteBuf buf) {
        return new SyncCapabilityPacket(buf.readNbt());
    }

    // ── Client Handler ──────────────────────────────────────────────────

    public static void handle(SyncCapabilityPacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            // Client-side: update the local player's capability cache
            var player = Minecraft.getInstance().player;
            if (player != null) {
                player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
                    cap.deserializeNBT(packet.capabilityData);
                });
            }
        });
        ctx.setPacketHandled(true);
    }
}
