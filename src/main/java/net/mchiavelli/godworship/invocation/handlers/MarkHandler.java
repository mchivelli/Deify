package net.mchiavelli.godworship.invocation.handlers;

import com.google.gson.JsonObject;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.invocation.InvocationHandler;
import net.mchiavelli.godworship.util.InvocationHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.Optional;

/**
 * Handler for marking a target — applies Glowing and increases damage taken.
 * Damage multiplier is checked by MarkDamageListener on LivingHurtEvent.
 *
 * State stored in entity.getPersistentData():
 *   "godworship.mark.mult"   (float) — damage multiplier
 *   "godworship.mark.expiry" (long)  — expiry game tick
 *
 * Params:
 * - "duration" (int): ticks the mark lasts (default 1200)
 * - "damage_multiplier" (float): multiply incoming damage by this (default 1.5)
 * - "range" (double): raytrace range (default 20.0)
 */
public class MarkHandler implements InvocationHandler {

    public static final String KEY_MARK_MULT = "godworship.mark.mult";
    public static final String KEY_MARK_EXPIRY = "godworship.mark.expiry";

    @Override
    public boolean execute(ServerPlayer player, GodData god, JsonObject params) {
        int duration = params.has("duration") ? params.get("duration").getAsInt() : 1200;
        float damageMult = params.has("damage_multiplier") ? params.get("damage_multiplier").getAsFloat() : 1.5F;
        double range = params.has("range") ? params.get("range").getAsDouble() : 20.0;

        Optional<LivingEntity> targetOpt = InvocationHelper.getTargetEntity(player, range);
        if (targetOpt.isEmpty()) return false;

        LivingEntity target = targetOpt.get();
        if (target == player) return false;

        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, duration, 0));
        target.getPersistentData().putFloat(KEY_MARK_MULT, damageMult);
        target.getPersistentData().putLong(KEY_MARK_EXPIRY, player.level().getGameTime() + duration);

        return true;
    }
}
