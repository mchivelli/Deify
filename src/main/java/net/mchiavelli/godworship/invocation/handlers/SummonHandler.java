package net.mchiavelli.godworship.invocation.handlers;

import com.google.gson.JsonObject;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.invocation.InvocationHandler;
import net.mchiavelli.godworship.util.InvocationHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Handler for spawning entities (Summons).
 * Params:
 * - "entity" (string): Entity ID (e.g., "minecraft:zombie")
 * - "count" (int): Number to spawn (default 1)
 * - "range" (double): Spawn distance (default 5.0 from target)
 */
public class SummonHandler implements InvocationHandler {

    @Override
    public boolean execute(ServerPlayer player, GodData god, JsonObject params) {
        String entityId = params.has("entity") ? params.get("entity").getAsString() : "minecraft:pig";
        int count = params.has("count") ? params.get("count").getAsInt() : 1;
        double range = params.has("range") ? params.get("range").getAsDouble() : 5.0;

        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(entityId));
        if (type == null)
            return false;

        // Target where the player is looking
        HitResult hit = InvocationHelper.rayTrace(player, 32.0, false);
        Vec3 spawnPosVec = hit.getLocation().add(0, 1, 0);
        BlockPos basePos = BlockPos.containing(spawnPosVec);

        ServerLevel level = player.serverLevel();

        for (int i = 0; i < count; i++) {
            // Randomize slightly
            double offsetX = (level.random.nextDouble() - 0.5) * range;
            double offsetZ = (level.random.nextDouble() - 0.5) * range;
            BlockPos spawnPos = basePos.offset((int) offsetX, 0, (int) offsetZ);

            // Find safe spot logic omitted for brevity, just spawn
            Entity entity = type.create(level);
            if (entity != null) {
                entity.moveTo(spawnPos, level.random.nextFloat() * 360F, 0.0F);
                if (entity instanceof Mob mob) {
                    mob.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.MOB_SUMMONED, null,
                            null);
                    // Make it target nearest hostile if possible?
                    // Future: Add AI goals to target enemies of god
                }
                level.addFreshEntity(entity);
            }
        }

        return true;
    }
}
