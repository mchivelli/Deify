package net.mchiavelli.godworship.invocation.handlers;

import com.google.gson.JsonObject;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.invocation.InvocationHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Handler for Death Shield — grants the player an auto-revive on the next death
 * within the specified duration.
 *
 * State is stored in player.getPersistentData() under:
 *   "godworship.deathShield.expiry" (long) — game tick when shield expires
 *   "godworship.deathShield.health" (float) — HP to revive with
 *
 * Params:
 * - "duration_ticks" (int): how long the shield lasts (default 1200)
 * - "revive_health" (float): HP restored on revive (default 10.0)
 */
public class DeathShieldHandler implements InvocationHandler {

    public static final String KEY_EXPIRY = "godworship.deathShield.expiry";
    public static final String KEY_HEALTH = "godworship.deathShield.health";

    @Override
    public boolean execute(ServerPlayer player, GodData god, JsonObject params) {
        int durationTicks = params.has("duration_ticks") ? params.get("duration_ticks").getAsInt() : 1200;
        float reviveHealth = params.has("revive_health") ? params.get("revive_health").getAsFloat() : 10.0F;

        long expiry = player.level().getGameTime() + durationTicks;
        player.getPersistentData().putLong(KEY_EXPIRY, expiry);
        player.getPersistentData().putFloat(KEY_HEALTH, reviveHealth);

        player.displayClientMessage(
                Component.literal("§6A divine shield surrounds your soul."),
                true);

        return true;
    }
}
