package net.mchiavelli.godworship.util;

import net.mchiavelli.godworship.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Utility for detecting divine structures (Altars, Shrines) near a player.
 * Used for gating powerful invocations.
 */
public final class StructureHelper {

    private StructureHelper() {
    } // Utility class

    public enum Tier {
        NONE(0),
        ALTAR(1),
        SHRINE(2);

        private final int level;

        Tier(int level) {
            this.level = level;
        }

        public boolean satisfies(String requiredTierName) {
            try {
                Tier required = Tier.valueOf(requiredTierName.toUpperCase());
                return this.level >= required.level;
            } catch (IllegalArgumentException e) {
                return true; // Default to allowing if unknown tier
            }
        }
    }

    /**
     * strict radius check for structure detection.
     */
    private static final int CHECK_RADIUS = 8;

    /**
     * Determines the highest structure tier near the player.
     */
    public static Tier getStructureTier(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos playerPos = player.blockPosition();

        Tier maxTier = Tier.NONE;

        // Scan area around player
        // Optimization: Spiral out or just iterate? For 8 radius (17x17x9), iteration
        // is fine.
        // We limit height check to +/- 4 blocks.

        for (BlockPos pos : BlockPos.betweenClosed(
                playerPos.offset(-CHECK_RADIUS, -4, -CHECK_RADIUS),
                playerPos.offset(CHECK_RADIUS, 4, CHECK_RADIUS))) {

            BlockState state = level.getBlockState(pos);

            // Tier 1 Check: Any Altar Block
            if (state.is(ModBlocks.WORSHIPPING_ALTAR.get()) || state.is(ModBlocks.SACRIFICIAL_ALTAR.get())) {

                // Tier 2 Check: Altar must be on a Gold Block (Placeholder for multiblock)
                // In future: Check for pillars, specific flooring, etc.
                BlockPos below = pos.below();
                if (level.getBlockState(below).is(Blocks.GOLD_BLOCK)) {
                    return Tier.SHRINE; // Found max tier, return immediately
                }

                maxTier = Tier.ALTAR; // Found at least an altar
            }
        }

        return maxTier;
    }
}
