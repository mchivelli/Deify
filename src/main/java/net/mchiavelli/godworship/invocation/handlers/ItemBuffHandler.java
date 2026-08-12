package net.mchiavelli.godworship.invocation.handlers;

import com.google.gson.JsonObject;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.invocation.InvocationHandler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;

/**
 * Handler for temporarily enchanting the player's held item.
 * Removes the enchantment after the duration expires (via TempEnchantmentTicker).
 *
 * State stored in player.getPersistentData():
 *   "godworship.itemBuff.slot"        (int)    — inventory slot
 *   "godworship.itemBuff.enchantment" (string) — enchantment resource location
 *   "godworship.itemBuff.prevLevel"   (int)    — previous enchantment level (0 = none)
 *   "godworship.itemBuff.expiry"      (long)   — expiry game tick
 *
 * Params:
 * - "enchantment" (string): ResourceLocation of enchantment (default "minecraft:unbreaking")
 * - "level" (int): enchantment level (default 3)
 * - "duration_ticks" (int): how long it lasts (default 6000)
 */
public class ItemBuffHandler implements InvocationHandler {

    public static final String KEY_SLOT = "godworship.itemBuff.slot";
    public static final String KEY_ENCHANT = "godworship.itemBuff.enchantment";
    public static final String KEY_PREV_LEVEL = "godworship.itemBuff.prevLevel";
    public static final String KEY_EXPIRY = "godworship.itemBuff.expiry";

    @Override
    public boolean execute(ServerPlayer player, GodData god, JsonObject params) {
        String enchantId = params.has("enchantment") ? params.get("enchantment").getAsString() : "minecraft:unbreaking";
        int level = params.has("level") ? params.get("level").getAsInt() : 3;
        int durationTicks = params.has("duration_ticks") ? params.get("duration_ticks").getAsInt() : 6000;

        int slot = player.getInventory().selected;
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) return false;

        Enchantment enchantment = ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation(enchantId));
        if (enchantment == null) return false;

        Map<Enchantment, Integer> enchants = new HashMap<>(EnchantmentHelper.getEnchantments(held));
        int prevLevel = enchants.getOrDefault(enchantment, 0);
        enchants.put(enchantment, level);
        EnchantmentHelper.setEnchantments(enchants, held);

        long expiry = player.level().getGameTime() + durationTicks;
        player.getPersistentData().putInt(KEY_SLOT, slot);
        player.getPersistentData().putString(KEY_ENCHANT, enchantId);
        player.getPersistentData().putInt(KEY_PREV_LEVEL, prevLevel);
        player.getPersistentData().putLong(KEY_EXPIRY, expiry);

        return true;
    }
}
