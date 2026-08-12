package net.mchiavelli.godworship.network;

import com.mojang.logging.LogUtils;
import net.mchiavelli.godworship.capability.CapabilityEvents;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.mchiavelli.godworship.util.EffectHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Client → Server packet requesting a worship action.
 * Server validates dedication, cooldowns, and WP cost before applying buffs.
 */
public class WorshipRequestPacket {

    private static final Logger LOGGER = LogUtils.getLogger();

    // Empty packet — the server determines everything from the player's capability
    public WorshipRequestPacket() {
    }

    // ── Encoding / Decoding ─────────────────────────────────────────────

    public static void encode(WorshipRequestPacket packet, FriendlyByteBuf buf) {
        // No payload needed
    }

    public static WorshipRequestPacket decode(FriendlyByteBuf buf) {
        return new WorshipRequestPacket();
    }

    // ── Server Handler ──────────────────────────────────────────────────

    public static void handle(WorshipRequestPacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null)
                return;

            player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
                // Must be dedicated
                if (!cap.hasDedication()) {
                    player.sendSystemMessage(Component.translatable("message.godworship.not_dedicated"));
                    return;
                }

                String godId = cap.getDedicatedGod();
                Optional<GodData> godOpt = GodRegistry.getGod(godId);
                if (godOpt.isEmpty()) {
                    player.sendSystemMessage(Component.translatable("message.godworship.god_not_found", godId));
                    return;
                }

                GodData god = godOpt.get();

                // Check cooldown
                long currentTime = player.level().getGameTime();
                long elapsed = currentTime - cap.getLastWorshipTime();
                if (elapsed < god.getWorshipInterval()) {
                    long remaining = god.getWorshipInterval() - elapsed;
                    int seconds = (int) (remaining / 20);
                    player.sendSystemMessage(Component.translatable("message.godworship.worship_cooldown", seconds));
                    return;
                }

                // Check WP cost
                int currentWP = cap.getWorshipPoints(godId);
                if (currentWP < god.getWorshipCost()) {
                    player.sendSystemMessage(Component.translatable("message.godworship.not_enough_wp",
                            god.getWorshipCost(), currentWP));
                    return;
                }

                // Deduct WP
                cap.addWorshipPoints(godId, -god.getWorshipCost());
                int newWp = cap.getWorshipPoints(godId);

                // Apply active buffs
                EffectHelper.applyBuffs(player, god.getActiveBuffs());

                // Update attribute modifiers (scalable WP-based buffs)
                EffectHelper.updateAttributeModifiers(player, god, newWp);

                // Update XP level for Xerion-style gods
                if (god.getXpPerPoint() > 0) {
                    player.setExperienceLevels(newWp * god.getXpPerPoint());
                }

                // Apply rank bonus buffs
                GodData.RankThreshold rank = god.getRankForWP(cap.getWorshipPoints(godId));
                if (rank != null && !rank.bonusBuffs().isEmpty()) {
                    EffectHelper.applyBuffs(player, rank.bonusBuffs());
                }

                // Update cooldown
                cap.setLastWorshipTime(currentTime);

                // Feedback
                String rankName = rank != null ? rank.name() : "Unranked";
                player.sendSystemMessage(Component.translatable("message.godworship.worship_success",
                        god.getDisplayName(), rankName));

                // Play sound
                EffectHelper.playWorshipSound(player);

                LOGGER.debug("[GodWorship] {} worshipped {} (rank: {}, WP remaining: {})",
                        player.getName().getString(), god.getDisplayName(),
                        rankName, cap.getWorshipPoints(godId));

                // Sync to client
                CapabilityEvents.syncCapabilityToClient(player);
            });
        });
        ctx.setPacketHandled(true);
    }
}
