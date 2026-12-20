package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Full-cube bridge segment for the item-pipe network.
 *
 * Like the original Oritech duct, this block has no block entity or item buffer.
 * It only joins adjacent item-pipe segments; transport remains owned by the
 * regular pipe/interface segments on either side.
 */
public final class ItemPipeDuctBlock extends Block {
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
        refreshAdjacentPipes(level, pos);
        ItemPipeNetworkCache.invalidate(level);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level,
                                               BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        refreshAdjacentPipes(level, pos);
        ItemPipeNetworkCache.invalidate(level);
    }

    private static void refreshAdjacentPipes(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos neighborPos = pos.relative(direction);
            BlockState neighborState = level.getBlockState(neighborPos);
            if (!(neighborState.getBlock() instanceof ItemPipeBlock pipeBlock)) continue;

            BlockState updatedState = pipeBlock.updateConnections(neighborState, level, neighborPos);
            if (!updatedState.equals(neighborState)) {
                level.setBlock(neighborPos, updatedState,
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE, 0);
            }
        }
    }
}
