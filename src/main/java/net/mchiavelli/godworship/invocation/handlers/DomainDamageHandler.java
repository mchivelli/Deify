package net.mchiavelli.godworship.invocation.handlers;

import com.google.gson.JsonObject;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.invocation.InvocationHandler;
import net.minecraft.server.level.ServerPlayer;

/**
 * Handler for continuous AoE damage to hostile mobs within a radius.
 * The actual damage is applied every tick_interval by TempEnchantmentTicker.
 *
 * State stored in player.getPersistentData():
 *   "godworship.domainDamage.expiry"   (long)   — expiry game tick
 *   "godworship.domainDamage.radius"   (double) — AoE radius
 *   "godworship.domainDamage.dmg"      (float)  — damage per tick
 *   "godworship.domainDamage.interval" (int)    — ticks between applications
 *
 * Params:
 * - "radius" (double): area of effect radius (default 15.0)
 * - "damage_per_tick" (float): damage applied each interval (default 1.0)
 * - "duration_ticks" (int): total duration (default 600)
 * - "tick_interval" (int): ticks between each damage application (default 40)
 */
public class DomainDamageHandler implements InvocationHandler {

    public static final String KEY_EXPIRY = "godworship.domainDamage.expiry";
    public static final String KEY_RADIUS = "godworship.domainDamage.radius";
    public static final String KEY_DMG = "godworship.domainDamage.dmg";
    public static final String KEY_INTERVAL = "godworship.domainDamage.interval";

    @Override
    public boolean execute(ServerPlayer player, GodData god, JsonObject params) {
        double radius = params.has("radius") ? params.get("radius").getAsDouble() : 15.0;
        float damagePerTick = params.has("damage_per_tick") ? params.get("damage_per_tick").getAsFloat() : 1.0F;
        int durationTicks = params.has("duration_ticks") ? params.get("duration_ticks").getAsInt() : 600;
        int tickInterval = params.has("tick_interval") ? params.get("tick_interval").getAsInt() : 40;

        long expiry = player.level().getGameTime() + durationTicks;
        player.getPersistentData().putLong(KEY_EXPIRY, expiry);
        player.getPersistentData().putDouble(KEY_RADIUS, radius);
        player.getPersistentData().putFloat(KEY_DMG, damagePerTick);
        player.getPersistentData().putInt(KEY_INTERVAL, tickInterval);

        return true;
    }
}
