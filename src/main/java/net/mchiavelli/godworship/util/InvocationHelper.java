package net.mchiavelli.godworship.util;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Optional;

/**
 * Helper for invocation targeting (raytracing) on the server side.
 */
public class InvocationHelper {

    /**
     * Performs a server-side raytrace to find what the player is looking at.
     */
    public static HitResult rayTrace(ServerPlayer player, double range, boolean includeFluids) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 viewVec = player.getViewVector(1.0F);
        Vec3 endPos = eyePos.add(viewVec.scale(range));

        ClipContext context = new ClipContext(
                eyePos,
                endPos,
                ClipContext.Block.COLLIDER,
                includeFluids ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE,
                player);
        BlockHitResult blockHit = player.level().clip(context);

        double reachSq = range * range;
        Vec3 entityEndPos = endPos;

        if (blockHit.getType() != HitResult.Type.MISS) {
            reachSq = blockHit.getLocation().distanceToSqr(eyePos);
            entityEndPos = blockHit.getLocation();
        }

        AABB searchBox = player.getBoundingBox().expandTowards(viewVec.scale(range)).inflate(1.0D);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                player.level(),
                player,
                eyePos,
                entityEndPos,
                searchBox,
                (e) -> !e.isSpectator() && e.isPickable(),
                (float) reachSq);

        if (entityHit != null) {
            return entityHit;
        }
        return blockHit;
    }

    /**
     * Returns the BlockPos the player is looking at (or adjacent if placement logic
     * needed).
     */
    public static Optional<BlockPos> getTargetBlock(ServerPlayer player, double range) {
        HitResult hit = rayTrace(player, range, false);
        if (hit.getType() == HitResult.Type.BLOCK) {
            return Optional.of(((BlockHitResult) hit).getBlockPos());
        }
        return Optional.empty();
    }

    /**
     * Returns the LivingEntity the player is looking at.
     */
    public static Optional<LivingEntity> getTargetEntity(ServerPlayer player, double range) {
        HitResult hit = rayTrace(player, range, false);
        if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof LivingEntity living) {
            return Optional.of(living);
        }
        return Optional.empty();
    }
}
