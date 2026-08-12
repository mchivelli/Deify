package net.mchiavelli.godworship.network;

import com.mojang.logging.LogUtils;
import net.mchiavelli.godworship.capability.CapabilityEvents;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.mchiavelli.godworship.invocation.InvocationHandler;
import net.mchiavelli.godworship.invocation.InvocationRegistry;
import net.mchiavelli.godworship.util.StructureHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Client → Server packet requesting an invocation (prayer) from a specific god.
 * Allows praying to any god the player has WP for, not just the dedicated one.
 */
public class InvocationRequestPacket {

    private static final Logger LOGGER = LogUtils.getLogger();

    private final String godId;
    private final String invocationId;

    public InvocationRequestPacket(String godId, String invocationId) {
        this.godId = godId;
        this.invocationId = invocationId;
    }

    // ── Encoding / Decoding ─────────────────────────────────────────────

    public static void encode(InvocationRequestPacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.godId);
        buf.writeUtf(packet.invocationId);
    }

    public static InvocationRequestPacket decode(FriendlyByteBuf buf) {
        return new InvocationRequestPacket(buf.readUtf(), buf.readUtf());
    }

    // ── Server Handler ──────────────────────────────────────────────────

    public static void handle(InvocationRequestPacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;

            player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
                // Validate god exists
                Optional<GodData> godOpt = GodRegistry.getGod(packet.godId);
                if (godOpt.isEmpty()) {
                    player.sendSystemMessage(Component.translatable("message.godworship.god_not_found", packet.godId));
                    return;
                }

                GodData god = godOpt.get();

                // Find invocation
                GodData.Invocation targetInv = null;
                for (GodData.Invocation inv : god.getInvocations()) {
                    if (inv.id().equals(packet.invocationId)) {
                        targetInv = inv;
                        break;
                    }
                }

                if (targetInv == null) {
                    player.sendSystemMessage(
                            Component.translatable("message.godworship.invocation_not_found", packet.invocationId));
                    return;
                }

                // Check per-invocation cooldown
                long lastUsed = cap.getInvocationCooldown(packet.invocationId);
                long timeSince = player.level().getGameTime() - lastUsed;
                if (targetInv.cooldownTicks() > 0 && timeSince < targetInv.cooldownTicks()) {
                    player.sendSystemMessage(Component.translatable("message.godworship.cooldown",
                            (targetInv.cooldownTicks() - timeSince) / 20));
                    return;
                }

                // Check WP (for the specific god)
                int wp = cap.getWorshipPoints(packet.godId);
                if (wp < targetInv.wpCost()) {
                    player.sendSystemMessage(
                            Component.translatable("message.godworship.not_enough_wp",
                                    targetInv.wpCost(), wp));
                    return;
                }

                // Check Rank
                int myRankIdx = god.getRankIndex(wp);
                int reqRankIdx = -1;
                for (int i = 0; i < god.getRankThresholds().size(); i++) {
                    if (god.getRankThresholds().get(i).name().equalsIgnoreCase(targetInv.minRank())) {
                        reqRankIdx = i;
                        break;
                    }
                }
                if (reqRankIdx != -1 && myRankIdx < reqRankIdx) {
                    player.sendSystemMessage(
                            Component.translatable("message.godworship.rank_too_low", targetInv.minRank()));
                    return;
                }

                // Check Structure Tier
                StructureHelper.Tier currentTier = StructureHelper.getStructureTier(player);
                if (!currentTier.satisfies(targetInv.requiredTier())) {
                    player.sendSystemMessage(
                            Component.translatable("message.godworship.structure_required", targetInv.requiredTier()));
                    return;
                }

                // Execute Handler
                InvocationHandler handler = InvocationRegistry.get(targetInv.handlerId());
                if (handler == null) {
                    player.sendSystemMessage(
                            Component.literal("Error: Handler not found: " + targetInv.handlerId()));
                    return;
                }

                if (handler.execute(player, god, targetInv.params())) {
                    cap.addWorshipPoints(packet.godId, -targetInv.wpCost());
                    cap.setInvocationCooldown(packet.invocationId, player.level().getGameTime());
                    CapabilityEvents.syncCapabilityToClient(player);
                    player.sendSystemMessage(
                            Component.translatable("message.godworship.invocation_success", targetInv.displayName()));

                    LOGGER.debug("[GodWorship] {} invoked {} from {} (cost: {} WP)",
                            player.getName().getString(), targetInv.displayName(),
                            god.getDisplayName(), targetInv.wpCost());
                } else {
                    player.sendSystemMessage(Component.translatable("message.godworship.invocation_failed"));
                }
            });
        });
        ctx.setPacketHandled(true);
    }
}
