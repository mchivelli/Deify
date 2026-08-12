package net.mchiavelli.godworship.block;

import net.mchiavelli.godworship.block.entity.SacrificialAltarBlockEntity;
import net.mchiavelli.godworship.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SacrificialAltarBlock extends BaseEntityBlock {
    public SacrificialAltarBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SacrificialAltarBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                   BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.SACRIFICIAL_ALTAR.get(),
                SacrificialAltarBlockEntity::tick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide()) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof SacrificialAltarBlockEntity altar) {
                // Check if player has a mob on a lead — rope it to the altar
                if (tryRopeEntity(level, pos, player, altar)) {
                    return InteractionResult.CONSUME;
                }
                // Otherwise open the GUI
                NetworkHooks.openScreen((ServerPlayer) player, altar, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * If the player is leading a mob, detach it and "rope" it to the altar.
     */
    private boolean tryRopeEntity(Level level, BlockPos pos, Player player,
                                  SacrificialAltarBlockEntity altar) {
        AABB searchBox = new AABB(pos).inflate(10);
        List<Mob> leashed = level.getEntitiesOfClass(Mob.class, searchBox,
                mob -> mob.getLeashHolder() == player);

        if (!leashed.isEmpty()) {
            Mob mob = leashed.get(0);
            mob.dropLeash(true, false); // broadcast packet, don't drop lead item
            altar.setRopedEntity(mob.getUUID());
            if (player instanceof ServerPlayer sp) {
                sp.sendSystemMessage(
                        Component.translatable("message.godworship.entity_roped", mob.getName()));
            }
            return true;
        }
        return false;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof SacrificialAltarBlockEntity altar) {
                altar.dropContents(level, pos);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
