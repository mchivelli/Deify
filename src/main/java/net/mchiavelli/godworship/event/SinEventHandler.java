package net.mchiavelli.godworship.event;

import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Optional;

import net.mchiavelli.godworship.GodWorship;

@Mod.EventBusSubscriber(modid = GodWorship.MOD_ID)
public class SinEventHandler {

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player))
            return;
        checkSin(player, "break_block", event.getState());
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player))
            return;
        checkSin(player, "place_block", event.getState());
    }

    @SubscribeEvent
    public static void onEntityKill(LivingDeathEvent event) {
        Entity source = event.getSource().getEntity();
        if (!(source instanceof ServerPlayer player))
            return;
        checkSin(player, "kill_entity", event.getEntity());
    }

    @SubscribeEvent
    public static void onSleep(PlayerSleepInBedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player))
            return;
        // Check only if sleep is successful? Or just the attempt?
        // Event is fired when clicking bed.
        checkSin(player, "sleep", null);
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        // "heal" sin type. Usually for Death god forbidding healing magic?
        // But preventing natural regen is harsh.
        // Let's assume this checks for magical healing if source is player?
        // LivingHealEvent doesn't easily give source of healing.
        // We might need to listen to PotionItem use or similar for "use_item".
        // For now, skip "heal" sin here, or implement "use_item" listener separately.
    }

    private static void checkSin(ServerPlayer player, String sinType, Object context) {
        player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
            String godId = cap.getDedicatedGod();
            if (godId.isEmpty())
                return;

            Optional<GodData> godOpt = GodRegistry.getGod(godId);
            if (godOpt.isEmpty())
                return;
            GodData god = godOpt.get();

            for (GodData.ForbiddenAction sin : god.getForbiddenActions()) {
                if (sin.type().equals(sinType)) {
                    if (matchesContext(sin.param(), context)) {
                        // It's a sin!
                        cap.addWorshipPoints(godId, -sin.wpCost());
                        player.displayClientMessage(
                                Component.translatable("message.godworship.sin_committed", sin.wpCost()), true);
                        net.mchiavelli.godworship.capability.CapabilityEvents.syncCapabilityToClient(player);
                    }
                }
            }
        });
    }

    private static boolean matchesContext(String param, Object context) {
        if (param.isEmpty())
            return true; // No param matches everything for this type

        if (context instanceof BlockState state) {
            ResourceLocation blockLoc = ForgeRegistries.BLOCKS.getKey(state.getBlock());
            if (blockLoc != null && blockLoc.toString().equals(param))
                return true;

            // Tag check
            if (param.startsWith("#")) {
                ResourceLocation tagLoc = new ResourceLocation(param.substring(1));
                TagKey<Block> tag = TagKey.create(ForgeRegistries.BLOCKS.getRegistryKey(), tagLoc);
                return state.is(tag);
            }
        } else if (context instanceof Entity entity) {
            ResourceLocation entityLoc = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
            return entityLoc != null && entityLoc.toString().equals(param);
        }

        return false;
    }
}
