package net.mchiavelli.godworship.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.mchiavelli.godworship.invocation.InvocationHandler;
import net.mchiavelli.godworship.invocation.InvocationRegistry;
import net.mchiavelli.godworship.util.StructureHelper;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Command to cast divine invocations.
 * Usage: /godworship pray <invocation_id>
 */
public class PrayCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("godworship")
                .then(Commands.literal("pray")
                        .then(Commands.argument("invocation_id", StringArgumentType.word())
                                .suggests(SUGGEST_INVOCATIONS)
                                .executes(PrayCommand::executePray))));
    }

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_INVOCATIONS = (context, builder) -> {
        ServerPlayer player = context.getSource().getPlayerOrException();
        List<String> suggestions = new ArrayList<>();

        player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
            String godId = cap.getDedicatedGod();
            if (!godId.isEmpty()) {
                GodRegistry.getGod(godId).ifPresent(god -> {
                    for (GodData.Invocation inv : god.getInvocations()) {
                        suggestions.add(inv.id());
                    }
                });
            }
        });

        return SharedSuggestionProvider.suggest(suggestions, builder);
    };

    private static int executePray(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String invocationId = StringArgumentType.getString(context, "invocation_id");

        player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
            String godId = cap.getDedicatedGod();
            if (godId.isEmpty()) {
                player.sendSystemMessage(Component.translatable("message.godworship.not_dedicated"));
                return;
            }

            Optional<GodData> godOpt = GodRegistry.getGod(godId);
            if (godOpt.isEmpty())
                return;
            GodData god = godOpt.get();

            // Find invocation
            GodData.Invocation targetInv = null;
            for (GodData.Invocation inv : god.getInvocations()) {
                if (inv.id().equals(invocationId)) {
                    targetInv = inv;
                    break;
                }
            }

            if (targetInv == null) {
                player.sendSystemMessage(
                        Component.translatable("message.godworship.invocation_not_found", invocationId));
                return;
            }

            // Check Cooldown (Simple global cooldown check for now)
            long timeSince = player.level().getGameTime() - cap.getLastWorshipTime();
            if (targetInv.cooldownTicks() > 0 && timeSince < targetInv.cooldownTicks()) {
                player.sendSystemMessage(Component.translatable("message.godworship.cooldown",
                        (targetInv.cooldownTicks() - timeSince) / 20));
                return;
            }

            // Check WP
            if (cap.getWorshipPoints(godId) < targetInv.wpCost()) {
                player.sendSystemMessage(
                        Component.translatable("message.godworship.not_enough_wp", targetInv.wpCost()));
                return;
            }

            // Check Rank
            int myRankIdx = god.getRankIndex(cap.getWorshipPoints(godId));
            int reqRankIdx = -1;
            // Find index of required rank
            for (int i = 0; i < god.getRankThresholds().size(); i++) {
                if (god.getRankThresholds().get(i).name().equalsIgnoreCase(targetInv.minRank())) {
                    reqRankIdx = i;
                    break;
                }
            }
            // fallback: check by name logic if minRank is just a string not in list (e.g.
            // "None")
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
                player.sendSystemMessage(Component.literal("Error: Handler not found: " + targetInv.handlerId()));
                return;
            }

            if (handler.execute(player, god, targetInv.params())) {
                // Success deduction
                cap.addWorshipPoints(godId, -targetInv.wpCost());
                cap.setLastWorshipTime(player.level().getGameTime());
                // Sync
                net.mchiavelli.godworship.capability.CapabilityEvents.syncCapabilityToClient(player);
                player.sendSystemMessage(
                        Component.translatable("message.godworship.invocation_success", targetInv.displayName()));
            } else {
                player.sendSystemMessage(Component.translatable("message.godworship.invocation_failed"));
            }
        });

        return 1;
    }
}
