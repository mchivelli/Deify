package net.mchiavelli.godworship.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.mchiavelli.godworship.capability.CapabilityEvents;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.mchiavelli.godworship.service.RivalService;
import net.mchiavelli.godworship.util.EffectHelper;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * /godworship dedicate &lt;god_id&gt;
 * Server-authoritative dedication command with cooldown, rival penalties, and
 * buff management.
 */
public class DedicateCommand {

    private static final long DEDICATION_COOLDOWN_TICKS = 72000; // 1 hour

    private static final SuggestionProvider<CommandSourceStack> GOD_SUGGESTIONS = (ctx,
            builder) -> SharedSuggestionProvider.suggest(GodRegistry.getAllGodIds(), builder);

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("godworship")
                .then(Commands.literal("dedicate")
                        .then(Commands.argument("god", StringArgumentType.word())
                                .suggests(GOD_SUGGESTIONS)
                                .executes(ctx -> execute(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "god"))))));
    }

    private static int execute(CommandSourceStack source, String godId) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("This command can only be used by players."));
            return 0;
        }

        // Validate god exists
        Optional<GodData> godOpt = GodRegistry.getGod(godId);
        if (godOpt.isEmpty()) {
            source.sendFailure(Component.translatable("message.godworship.god_not_found", godId));
            return 0;
        }

        GodData newGod = godOpt.get();

        return player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).map(cap -> {
            long currentTime = player.level().getGameTime();

            // Check cooldown
            if (cap.hasDedication() && (currentTime - cap.getLastDedicationTime()) < DEDICATION_COOLDOWN_TICKS) {
                long remaining = DEDICATION_COOLDOWN_TICKS - (currentTime - cap.getLastDedicationTime());
                int seconds = (int) (remaining / 20);
                source.sendFailure(Component.translatable("message.godworship.dedication_cooldown", seconds));
                return 0;
            }

            // Already dedicated?
            if (godId.equals(cap.getDedicatedGod())) {
                source.sendFailure(
                        Component.translatable("message.godworship.already_dedicated", newGod.getDisplayName()));
                return 0;
            }

            // Handle old dedication
            String oldGodId = cap.getDedicatedGod();
            if (!oldGodId.isEmpty()) {
                GodRegistry.getGod(oldGodId).ifPresent(oldGod -> {
                    EffectHelper.removeDedicationBuffs(player, oldGod);
                    if (oldGod.isRival(godId)) {
                        RivalService.applyRivalSwitchPenalty(player, oldGod, newGod);
                    }
                });
            }

            // Apply new dedication
            cap.setDedicatedGod(godId);
            cap.setLastDedicationTime(currentTime);
            EffectHelper.applyDedicationBuffs(player, newGod);
            EffectHelper.playDedicationSound(player);

            source.sendSuccess(() -> Component.translatable("message.godworship.dedicated",
                    newGod.getDisplayName()), true);

            CapabilityEvents.syncCapabilityToClient(player);
            return 1;
        }).orElse(0);
    }
}
