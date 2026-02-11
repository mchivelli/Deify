package net.mchiavelli.godworship.invocation.handlers;

import com.google.gson.JsonObject;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.invocation.InvocationHandler;
import net.mchiavelli.godworship.util.EffectHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Handler for AoE buffs or debuffs.
 * Params:
 * - "effect" (string): ResourceLocation of effect (e.g. "minecraft:strength")
 * - "duration" (int): ticks (default 600)
 * - "amplifier" (int): level (default 0)
 * - "radius" (double): range (default 10.0)
 * - "target" (string): "self", "allies", "enemies", "all" (default "self")
 */
public class BuffHandler implements InvocationHandler {

    @Override
    public boolean execute(ServerPlayer player, GodData god, JsonObject params) {
        String effectId = params.has("effect") ? params.get("effect").getAsString() : "";
        MobEffect effect = EffectHelper.resolveEffect(effectId);
        if (effect == null)
            return false;

        int duration = params.has("duration") ? params.get("duration").getAsInt() : 600;
        int amplifier = params.has("amplifier") ? params.get("amplifier").getAsInt() : 0;
        double radius = params.has("radius") ? params.get("radius").getAsDouble() : 10.0;
        String targetType = params.has("target") ? params.get("target").getAsString() : "self";

        MobEffectInstance instance = new MobEffectInstance(effect, duration, amplifier);

        if ("self".equalsIgnoreCase(targetType)) {
            player.addEffect(instance);
            return true;
        }

        AABB box = player.getBoundingBox().inflate(radius);
        List<LivingEntity> entities = player.level().getEntitiesOfClass(LivingEntity.class, box);

        for (LivingEntity entity : entities) {
            if (shouldTarget(player, entity, targetType, god.getId())) {
                entity.addEffect(new MobEffectInstance(effect, duration, amplifier));
            }
        }

        return true;
    }

    private boolean shouldTarget(ServerPlayer caster, LivingEntity target, String targetType, String godId) {
        if (target == caster && !"enemies".equalsIgnoreCase(targetType))
            return true;

        boolean isPlayer = target instanceof Player;
        boolean isAlly = false;

        if (isPlayer) {
            // Check if dedicated to same god
            isAlly = target.getCapability(PlayerGodCapabilityProvider.CAPABILITY)
                    .map(cap -> cap.getDedicatedGod().equals(godId))
                    .orElse(false);
        } else {
            // Mobs are enemies unless tamed by caster (simplified)
            // For now, treat all non-player mobs as enemies (unless we add summon ownership
            // logic)
            isAlly = false;
        }

        switch (targetType.toLowerCase()) {
            case "allies":
                return isAlly;
            case "enemies":
                return !isAlly && target != caster;
            case "all":
                return true;
            default:
                return false;
        }
    }
}
