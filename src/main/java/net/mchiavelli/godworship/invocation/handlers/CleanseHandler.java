package net.mchiavelli.godworship.invocation.handlers;

import com.google.gson.JsonObject;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.invocation.InvocationHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Handler for removing effects from entities in an area.
 * Params:
 * - "radius" (double): search radius (default 10.0)
 * - "target" (string): "self", "allies", or "enemies" (default "self")
 * - "remove_type" (string): "harmful", "beneficial", or "all" (default "harmful")
 */
public class CleanseHandler implements InvocationHandler {

    @Override
    public boolean execute(ServerPlayer player, GodData god, JsonObject params) {
        double radius = params.has("radius") ? params.get("radius").getAsDouble() : 10.0;
        String target = params.has("target") ? params.get("target").getAsString() : "self";
        String removeType = params.has("remove_type") ? params.get("remove_type").getAsString() : "harmful";

        List<LivingEntity> targets = new ArrayList<>();

        if ("self".equalsIgnoreCase(target)) {
            targets.add(player);
        } else {
            AABB box = player.getBoundingBox().inflate(radius);
            List<LivingEntity> nearby = player.level().getEntitiesOfClass(LivingEntity.class, box);

            if ("allies".equalsIgnoreCase(target)) {
                targets.add(player);
                for (LivingEntity entity : nearby) {
                    if (entity == player) continue;
                    if (entity instanceof Player ally) {
                        boolean isAlly = ally.getCapability(PlayerGodCapabilityProvider.CAPABILITY)
                                .map(cap -> cap.getDedicatedGod().equals(god.getId()))
                                .orElse(false);
                        if (isAlly) targets.add(entity);
                    }
                }
            } else if ("enemies".equalsIgnoreCase(target)) {
                for (LivingEntity entity : nearby) {
                    if (entity == player) continue;
                    boolean isAlly = entity instanceof Player ally &&
                            ally.getCapability(PlayerGodCapabilityProvider.CAPABILITY)
                                    .map(cap -> cap.getDedicatedGod().equals(god.getId()))
                                    .orElse(false);
                    if (!isAlly) targets.add(entity);
                }
            }
        }

        for (LivingEntity entity : targets) {
            List<MobEffectInstance> toRemove = new ArrayList<>(entity.getActiveEffects());
            for (MobEffectInstance inst : toRemove) {
                boolean shouldRemove = switch (removeType.toLowerCase()) {
                    case "beneficial" -> inst.getEffect().getCategory() == MobEffectCategory.BENEFICIAL;
                    case "all" -> true;
                    default -> inst.getEffect().getCategory() == MobEffectCategory.HARMFUL;
                };
                if (shouldRemove) {
                    entity.removeEffect(inst.getEffect());
                }
            }
        }

        return true;
    }
}
