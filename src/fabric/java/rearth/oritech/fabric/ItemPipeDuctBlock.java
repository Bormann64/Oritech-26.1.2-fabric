package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;

/**
 * Full-cube bridge segment for the item-pipe network.
 *
 * Like the original Oritech duct, this block has no block entity or item buffer.
 * It only joins adjacent item-pipe segments; transport remains owned by the
 * regular pipe/interface segments on either side.
 */
public final class ItemPipeDuctBlock extends Block implements PipeWrenchable {
    public static final MapCodec<ItemPipeDuctBlock> CODEC = simpleCodec(ItemPipeDuctBlock::new);

    public ItemPipeDuctBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean notify) {
        if (oldState.getBlock() == state.getBlock()) return;
        refreshAdjacentPipes(level, pos, true);
        ItemPipeNetworkCache.invalidate(level);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level,
                                               BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        refreshAdjacentPipes(level, pos, false);
        ItemPipeNetworkCache.invalidate(level);
    }

    private static void refreshAdjacentPipes(Level level, BlockPos pos, boolean connect) {
        for (Direction direction : Direction.values()) {
            BlockPos neighborPos = pos.relative(direction);
            BlockState neighborState = level.getBlockState(neighborPos);
            if (!(neighborState.getBlock() instanceof ItemPipeBlock pipeBlock)) continue;

            BlockState updatedState = neighborState.setValue(
                    ItemPipeBlock.property(direction.getOpposite()), connect ? 1 : 0);
            updatedState = pipeBlock.updateStraight(updatedState);
            if (!updatedState.equals(neighborState)) {
                level.setBlock(neighborPos, updatedState,
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE, 0);
            }
        }
    }

    @Override
    public InteractionResult onWrenchUse(BlockState state, Level level, BlockPos pos,
                                         Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;
        level.destroyBlock(pos, true, player);
        ItemPipeNetworkCache.invalidate(level);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult onWrenchUseNeighbor(BlockState state, BlockState neighborState,
                                                  Level level, BlockPos pos, BlockPos neighborPos,
                                                  Direction neighborFace, Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }
}
