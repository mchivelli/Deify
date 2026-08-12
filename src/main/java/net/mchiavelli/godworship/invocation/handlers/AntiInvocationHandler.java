package net.mchiavelli.godworship.invocation.handlers;

import com.google.gson.JsonObject;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.invocation.InvocationHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Handler for anti-invocations — removes all harmful effects from self and
 * nearby allies, optionally granting brief immunity or absorption.
 *
 * Params:
 * - "radius" (double): range to include allies (default 15.0)
 * - "hp_cost" (float): optional HP cost (default 0, skipped)
 * - "grant_immunity_ticks" (int): ticks of Resistance II to grant (default 0)
 * - "absorption_amplifier" (int): Absorption amplifier to grant (default -1 = skip)
 * - "absorption_duration" (int): Absorption duration in ticks (default 0)
 */
public class AntiInvocationHandler implements InvocationHandler {

    @Override
    public boolean execute(ServerPlayer player, GodData god, JsonObject params) {
        double radius = params.has("radius") ? params.get("radius").getAsDouble() : 15.0;
        float hpCost = params.has("hp_cost") ? params.get("hp_cost").getAsFloat() : 0.0F;
        int immunityTicks = params.has("grant_immunity_ticks") ? params.get("grant_immunity_ticks").getAsInt() : 0;
        int absorptionAmp = params.has("absorption_amplifier") ? params.get("absorption_amplifier").getAsInt() : -1;
        int absorptionDur = params.has("absorption_duration") ? params.get("absorption_duration").getAsInt() : 0;

        if (hpCost > 0 && player.getHealth() <= hpCost) return false;

        // Collect self + allies in radius
        List<LivingEntity> targets = new ArrayList<>();
        targets.add(player);

        AABB box = player.getBoundingBox().inflate(radius);
        for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (entity == player) continue;
            if (entity instanceof Player ally) {
                boolean isAlly = ally.getCapability(PlayerGodCapabilityProvider.CAPABILITY)
                        .map(cap -> cap.getDedicatedGod().equals(god.getId()))
                        .orElse(false);
                if (isAlly) targets.add(entity);
            }
        }

        for (LivingEntity target : targets) {
            // Remove all harmful effects
            List<MobEffectInstance> toRemove = new ArrayList<>(target.getActiveEffects());
            for (MobEffectInstance inst : toRemove) {
                if (inst.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                    target.removeEffect(inst.getEffect());
                }
            }

            // Grant brief Resistance II for immunity
            if (immunityTicks > 0) {
                target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, immunityTicks, 1, false, true, true));
            }

            // Grant Absorption if specified
            if (absorptionAmp >= 0 && absorptionDur > 0) {
                target.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, absorptionDur, absorptionAmp, false, true, true));
            }
        }

        if (hpCost > 0) {
            player.hurt(player.damageSources().magic(), hpCost);
        }

        return true;
    }
}
