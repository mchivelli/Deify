package net.mchiavelli.godworship.command;

import com.mojang.brigadier.CommandDispatcher;
import net.mchiavelli.godworship.capability.CapabilityEvents;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.mchiavelli.godworship.util.EffectHelper;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * /godworship worship
 * Server-authoritative worship command. Requires dedication, checks cooldown
 * &amp; WP cost.
 */
public class WorshipCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("godworship")
                .then(Commands.literal("worship")
                        .executes(ctx -> execute(ctx.getSource()))));
    }

    private static int execute(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("This command can only be used by players."));
            return 0;
        }

        return player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).map(cap -> {
            // Must be dedicated
            if (!cap.hasDedication()) {
                source.sendFailure(Component.translatable("message.godworship.not_dedicated"));
                return 0;
            }

            String godId = cap.getDedicatedGod();
            Optional<GodData> godOpt = GodRegistry.getGod(godId);
            if (godOpt.isEmpty()) {
                source.sendFailure(Component.translatable("message.godworship.god_not_found", godId));
                return 0;
            }

            GodData god = godOpt.get();
            long currentTime = player.level().getGameTime();

            // Check cooldown
            long elapsed = currentTime - cap.getLastWorshipTime();
            if (elapsed < god.getWorshipInterval()) {
                long remaining = god.getWorshipInterval() - elapsed;
                int seconds = (int) (remaining / 20);
                source.sendFailure(Component.translatable("message.godworship.worship_cooldown", seconds));
                return 0;
            }

            // Check WP cost
            int currentWP = cap.getWorshipPoints(godId);
            if (currentWP < god.getWorshipCost()) {
                source.sendFailure(Component.translatable("message.godworship.not_enough_wp",
                        god.getWorshipCost(), currentWP));
                return 0;
            }

            // Deduct WP and apply buffs
            cap.addWorshipPoints(godId, -god.getWorshipCost());
            EffectHelper.applyBuffs(player, god.getActiveBuffs());

            // Apply rank bonus buffs
            GodData.RankThreshold rank = god.getRankForWP(cap.getWorshipPoints(godId));
            if (rank != null && !rank.bonusBuffs().isEmpty()) {
                EffectHelper.applyBuffs(player, rank.bonusBuffs());
            }

            cap.setLastWorshipTime(currentTime);
            EffectHelper.playWorshipSound(player);

            String rankName = rank != null ? rank.name() : "Unranked";
            source.sendSuccess(() -> Component.translatable("message.godworship.worship_success",
                    god.getDisplayName(), rankName), false);

            CapabilityEvents.syncCapabilityToClient(player);
            return 1;
        }).orElse(0);
    }
}
