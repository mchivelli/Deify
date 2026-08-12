package net.mchiavelli.godworship.invocation.handlers;

import com.google.gson.JsonObject;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.invocation.InvocationHandler;
import net.mchiavelli.godworship.util.EffectHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * Handler for Blood Rage — applies a powerful buff at the cost of the caster's HP.
 * Params:
 * - "effect" (string): ResourceLocation of the effect (default "minecraft:strength")
 * - "duration" (int): ticks (default 300)
 * - "amplifier" (int): level (default 1)
 * - "hp_cost" (float): HP deducted from caster (default 4.0)
 */
public class BloodRageHandler implements InvocationHandler {

    @Override
    public boolean execute(ServerPlayer player, GodData god, JsonObject params) {
        String effectId = params.has("effect") ? params.get("effect").getAsString() : "minecraft:strength";
        MobEffect effect = EffectHelper.resolveEffect(effectId);
        if (effect == null) return false;

        int duration = params.has("duration") ? params.get("duration").getAsInt() : 300;
        int amplifier = params.has("amplifier") ? params.get("amplifier").getAsInt() : 1;
        float hpCost = params.has("hp_cost") ? params.get("hp_cost").getAsFloat() : 4.0F;

        // Must have enough HP to pay the cost (can't kill yourself with this)
        if (player.getHealth() <= hpCost) return false;

        player.addEffect(new MobEffectInstance(effect, duration, amplifier));
        player.hurt(player.damageSources().magic(), hpCost);
        return true;
    }
}
