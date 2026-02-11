package net.mchiavelli.godworship.network;

import com.mojang.logging.LogUtils;
import net.mchiavelli.godworship.capability.CapabilityEvents;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.mchiavelli.godworship.service.RivalService;
import net.mchiavelli.godworship.util.EffectHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Client → Server packet requesting dedication to a god.
 * The server validates everything before applying changes.
 */
public class DedicateRequestPacket {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long DEDICATION_COOLDOWN_TICKS = 72000; // 1 hour

    private final String godId;

    public DedicateRequestPacket(String godId) {
        this.godId = godId;
    }

    // ── Encoding / Decoding ─────────────────────────────────────────────

    public static void encode(DedicateRequestPacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.godId, 256);
    }

    public static DedicateRequestPacket decode(FriendlyByteBuf buf) {
        return new DedicateRequestPacket(buf.readUtf(256));
    }

    // ── Server Handler ──────────────────────────────────────────────────

    public static void handle(DedicateRequestPacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null)
                return;

            // Validate god exists
            Optional<GodData> godOpt = GodRegistry.getGod(packet.godId);
            if (godOpt.isEmpty()) {
                player.sendSystemMessage(Component.translatable("message.godworship.god_not_found", packet.godId));
                return;
            }

            GodData newGod = godOpt.get();

            player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
                // Check cooldown
                long currentTime = player.level().getGameTime();
                if (cap.hasDedication() && (currentTime - cap.getLastDedicationTime()) < DEDICATION_COOLDOWN_TICKS) {
                    long remaining = DEDICATION_COOLDOWN_TICKS - (currentTime - cap.getLastDedicationTime());
                    int seconds = (int) (remaining / 20);
                    player.sendSystemMessage(Component.translatable("message.godworship.dedication_cooldown", seconds));
                    return;
                }

                // Already dedicated to this god?
                if (packet.godId.equals(cap.getDedicatedGod())) {
                    player.sendSystemMessage(
                            Component.translatable("message.godworship.already_dedicated", newGod.getDisplayName()));
                    return;
                }

                // Remove old dedication buffs
                String oldGodId = cap.getDedicatedGod();
                if (!oldGodId.isEmpty()) {
                    GodRegistry.getGod(oldGodId).ifPresent(oldGod -> {
                        EffectHelper.removeDedicationBuffs(player, oldGod);

                        // Apply rival penalty if switching to a rival
                        if (oldGod.isRival(packet.godId)) {
                            RivalService.applyRivalSwitchPenalty(player, oldGod, newGod);
                        }
                    });
                }

                // Apply new dedication
                cap.setDedicatedGod(packet.godId);
                cap.setLastDedicationTime(currentTime);
                EffectHelper.applyDedicationBuffs(player, newGod);

                player.sendSystemMessage(Component.translatable("message.godworship.dedicated",
                        newGod.getDisplayName()));

                LOGGER.info("[GodWorship] {} dedicated to {}", player.getName().getString(), newGod.getDisplayName());

                // Sync to client
                CapabilityEvents.syncCapabilityToClient(player);
            });
        });
        ctx.setPacketHandled(true);
    }
}
