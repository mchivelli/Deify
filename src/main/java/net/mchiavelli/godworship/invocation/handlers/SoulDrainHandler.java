package net.mchiavelli.godworship.invocation.handlers;

import com.google.gson.JsonObject;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.invocation.InvocationHandler;
import net.mchiavelli.godworship.util.InvocationHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.Optional;

/**
 * Handler for Soul Drain — damages a target and heals the caster.
 * Params:
 * - "damage" (float): HP damage dealt to target (default 4.0)
 * - "range" (double): raytrace range to find target (default 10.0)
 */
public class SoulDrainHandler implements InvocationHandler {

    @Override
    public boolean execute(ServerPlayer player, GodData god, JsonObject params) {
        float damage = params.has("damage") ? params.get("damage").getAsFloat() : 4.0F;
        double range = params.has("range") ? params.get("range").getAsDouble() : 10.0;

        Optional<LivingEntity> targetOpt = InvocationHelper.getTargetEntity(player, range);
        if (targetOpt.isEmpty()) return false;

        LivingEntity target = targetOpt.get();
        if (target == player) return false;

        boolean hurt = target.hurt(player.damageSources().playerAttack(player), damage);
        if (hurt) {
            player.heal(damage * 0.5F);
        }
        return true;
    }
}
