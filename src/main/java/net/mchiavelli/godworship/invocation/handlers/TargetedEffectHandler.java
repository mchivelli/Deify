package net.mchiavelli.godworship.invocation.handlers;

import com.google.gson.JsonObject;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.invocation.InvocationHandler;
import net.mchiavelli.godworship.util.EffectHelper;
import net.mchiavelli.godworship.util.InvocationHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import java.util.Optional;

/**
 * Handler for targeted effects (buffs/debuffs on a specific entity).
 * Params:
 * - "effect" (string): ResourceLocation of effect or "minecraft:fire" for
 * burning.
 * - "duration" (int): ticks (or seconds for fire)
 * - "amplifier" (int): level (default 0)
 * - "range" (double): default 32.0
 */
public class TargetedEffectHandler implements InvocationHandler {

    @Override
    public boolean execute(ServerPlayer player, GodData god, JsonObject params) {
        String effectId = params.has("effect") ? params.get("effect").getAsString() : "";
        int duration = params.has("duration") ? params.get("duration").getAsInt() : 600;
        int amplifier = params.has("amplifier") ? params.get("amplifier").getAsInt() : 0;
        double range = params.has("range") ? params.get("range").getAsDouble() : 32.0;

        Optional<LivingEntity> targetOpt = InvocationHelper.getTargetEntity(player, range);
        if (targetOpt.isEmpty())
            return false;
        LivingEntity target = targetOpt.get();

        if (effectId.equals("minecraft:fire") || effectId.equals("fire")) {
            // Special case for fire
            target.setSecondsOnFire(duration); // duration here effectively seconds
            return true;
        }

        MobEffect effect = EffectHelper.resolveEffect(effectId);
        if (effect == null)
            return false;

        target.addEffect(new MobEffectInstance(effect, duration, amplifier));
        return true;
    }
}
