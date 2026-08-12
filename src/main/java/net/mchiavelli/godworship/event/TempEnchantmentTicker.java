package net.mchiavelli.godworship.event;

import net.mchiavelli.godworship.GodWorship;
import net.mchiavelli.godworship.invocation.handlers.DomainDamageHandler;
import net.mchiavelli.godworship.invocation.handlers.ItemBuffHandler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Tick handler that cleans up temporary enchantments and applies domain damage.
 *
 * Handles:
 * - ItemBuffHandler: removes temp enchantments after their duration expires
 * - DomainDamageHandler: applies periodic AoE damage to hostile mobs while active
 */
@Mod.EventBusSubscriber(modid = GodWorship.MOD_ID)
public class TempEnchantmentTicker {

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.player.level().isClientSide()) return;
        if (!(event.player instanceof ServerPlayer player)) return;

        long now = player.level().getGameTime();

        tickItemBuff(player, now);
        tickDomainDamage(player, now);
    }

    private static void tickItemBuff(ServerPlayer player, long now) {
        if (!player.getPersistentData().contains(ItemBuffHandler.KEY_EXPIRY)) return;

        long expiry = player.getPersistentData().getLong(ItemBuffHandler.KEY_EXPIRY);
        if (now < expiry) return;

        // Duration expired — restore previous enchantment level
        int slot = player.getPersistentData().getInt(ItemBuffHandler.KEY_SLOT);
        String enchantId = player.getPersistentData().getString(ItemBuffHandler.KEY_ENCHANT);
        int prevLevel = player.getPersistentData().getInt(ItemBuffHandler.KEY_PREV_LEVEL);

        ItemStack item = player.getInventory().getItem(slot);
        if (!item.isEmpty() && !enchantId.isEmpty()) {
            Enchantment enchant = ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation(enchantId));
            if (enchant != null) {
                Map<Enchantment, Integer> enchants = new HashMap<>(EnchantmentHelper.getEnchantments(item));
                if (prevLevel <= 0) {
                    enchants.remove(enchant);
                } else {
                    enchants.put(enchant, prevLevel);
                }
                EnchantmentHelper.setEnchantments(enchants, item);
            }
        }

        player.getPersistentData().remove(ItemBuffHandler.KEY_SLOT);
        player.getPersistentData().remove(ItemBuffHandler.KEY_ENCHANT);
        player.getPersistentData().remove(ItemBuffHandler.KEY_PREV_LEVEL);
        player.getPersistentData().remove(ItemBuffHandler.KEY_EXPIRY);
    }

    private static void tickDomainDamage(ServerPlayer player, long now) {
        if (!player.getPersistentData().contains(DomainDamageHandler.KEY_EXPIRY)) return;

        long expiry = player.getPersistentData().getLong(DomainDamageHandler.KEY_EXPIRY);

        // Domain damage expired — clear it
        if (now >= expiry) {
            player.getPersistentData().remove(DomainDamageHandler.KEY_EXPIRY);
            player.getPersistentData().remove(DomainDamageHandler.KEY_RADIUS);
            player.getPersistentData().remove(DomainDamageHandler.KEY_DMG);
            player.getPersistentData().remove(DomainDamageHandler.KEY_INTERVAL);
            return;
        }

        int interval = player.getPersistentData().getInt(DomainDamageHandler.KEY_INTERVAL);
        if (interval <= 0) interval = 40;

        // Apply damage on interval
        if (now % interval == 0) {
            double radius = player.getPersistentData().getDouble(DomainDamageHandler.KEY_RADIUS);
            float dmg = player.getPersistentData().getFloat(DomainDamageHandler.KEY_DMG);

            AABB box = player.getBoundingBox().inflate(radius);
            List<Mob> mobs = player.level().getEntitiesOfClass(Mob.class, box,
                    e -> !e.isAlliedTo(player) && e.isAlive());

            for (Mob mob : mobs) {
                mob.hurt(player.damageSources().playerAttack(player), dmg);
            }
        }
    }
}
