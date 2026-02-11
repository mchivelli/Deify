package net.mchiavelli.godworship.command;

import com.mojang.brigadier.CommandDispatcher;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.Optional;

/**
 * /godworship info
 * Displays the player's current divine progression status.
 */
public class InfoCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("godworship")
                .then(Commands.literal("info")
                        .executes(ctx -> execute(ctx.getSource()))));
    }

    private static int execute(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("This command can only be used by players."));
            return 0;
        }

        return player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).map(cap -> {
            source.sendSuccess(() -> Component.literal("§6═══ Divine Status ═══"), false);

            if (!cap.hasDedication()) {
                source.sendSuccess(() -> Component.literal("§7Dedication: §cNone"), false);
                source.sendSuccess(() -> Component.literal("§7Use §e/godworship dedicate <god>§7 to choose a deity."),
                        false);
            } else {
                String godId = cap.getDedicatedGod();
                Optional<GodData> godOpt = GodRegistry.getGod(godId);

                if (godOpt.isPresent()) {
                    GodData god = godOpt.get();
                    int wp = cap.getWorshipPoints(godId);
                    GodData.RankThreshold rank = god.getRankForWP(wp);
                    String rankName = rank != null ? rank.name() : "Unranked";

                    source.sendSuccess(() -> Component.literal("§7Dedicated to: §b" + god.getDisplayName()), false);
                    source.sendSuccess(() -> Component.literal("§7Domain: §d" + god.getDomain()), false);
                    source.sendSuccess(() -> Component.literal("§7Rank: §a" + rankName), false);
                    source.sendSuccess(() -> Component.literal("§7Worship Points: §e" + wp), false);

                    // Show next rank
                    for (int i = 0; i < god.getRankThresholds().size() - 1; i++) {
                        if (wp >= god.getRankThresholds().get(i).wpRequired()
                                && (i + 1 < god.getRankThresholds().size())
                                && wp < god.getRankThresholds().get(i + 1).wpRequired()) {
                            GodData.RankThreshold nextRank = god.getRankThresholds().get(i + 1);
                            int needed = nextRank.wpRequired() - wp;
                            source.sendSuccess(() -> Component.literal("§7Next rank: §3" + nextRank.name()
                                    + " §7(§e" + needed + " WP §7needed)"), false);
                            break;
                        }
                    }

                    // Rivals
                    if (!god.getRivalGods().isEmpty()) {
                        source.sendSuccess(() -> Component.literal("§7Rivals: §c"
                                + String.join(", ", god.getRivalGods())), false);
                    }
                } else {
                    source.sendSuccess(() -> Component.literal("§7Dedicated to: §c" + godId + " (unknown)"), false);
                }
            }

            // Show all worship points
            Map<String, Integer> allWP = cap.getAllWorshipPoints();
            if (!allWP.isEmpty()) {
                source.sendSuccess(() -> Component.literal("§6─── All Worship Points ───"), false);
                for (Map.Entry<String, Integer> entry : allWP.entrySet()) {
                    String name = GodRegistry.getGod(entry.getKey())
                            .map(GodData::getDisplayName)
                            .orElse(entry.getKey());
                    source.sendSuccess(() -> Component.literal("  §7" + name + ": §e" + entry.getValue()), false);
                }
            }

            return 1;
        }).orElse(0);
    }
}
