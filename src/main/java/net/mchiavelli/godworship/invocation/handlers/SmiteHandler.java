package net.mchiavelli.godworship.invocation.handlers;

import com.google.gson.JsonObject;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.invocation.InvocationHandler;
import net.mchiavelli.godworship.util.InvocationHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Handler for summoning lightning strikes (Smite).
 * Params:
 * - "damage" (float): Not really used by lightning itself (hardcoded 5?), but
 * maybe future custom damage?
 * - "range" (double): Max range (default 64)
 */
public class SmiteHandler implements InvocationHandler {

    @Override
    public boolean execute(ServerPlayer player, GodData god, JsonObject params) {
        double range = params.has("range") ? params.get("range").getAsDouble() : 64.0;

        HitResult hit = InvocationHelper.rayTrace(player, range, false);

        Vec3 targetPos;
        if (hit.getType() == HitResult.Type.BLOCK) {
            targetPos = hit.getLocation();
        } else if (hit.getType() == HitResult.Type.ENTITY) {
            targetPos = hit.getLocation();
        } else {
            player.displayClientMessage(Component.translatable("message.godworship.no_target"), true);
            return false;
        }

        ServerLevel level = player.serverLevel();
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(targetPos);
            bolt.setVisualOnly(false); // Causes damage and fire
            level.addFreshEntity(bolt);
        }

        return true;
    }
}
