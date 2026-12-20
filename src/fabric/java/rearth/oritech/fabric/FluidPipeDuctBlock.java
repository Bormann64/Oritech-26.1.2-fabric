package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Full-cube bridge segment for Fluid Pipe networks.
 *
 * The duct deliberately has no BlockEntity or fluid buffer: transport remains
 * owned by adjacent normal/interface Fluid Pipe segments.
 */
public final class FluidPipeDuctBlock extends Block implements PipeWrenchable {
    public static final MapCodec<FluidPipeDuctBlock> CODEC = simpleCodec(FluidPipeDuctBlock::new);

    public FluidPipeDuctBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean notify) {
        super.onPlace(state, level, pos, oldState, notify);
        if (oldState.getBlock() == state.getBlock()) return;
        refreshAdjacentPipes(level, pos, true);
        FluidPipeNetworkCache.invalidate(level);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel level,
                                               BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        refreshAdjacentPipes(level, pos, false);
        FluidPipeNetworkCache.invalidate(level);
    }

    private static void refreshAdjacentPipes(Level level, BlockPos pos, boolean connect) {
        for (Direction direction : Direction.values()) {
            BlockPos neighborPos = pos.relative(direction);
            BlockState neighborState = level.getBlockState(neighborPos);
            if (!(neighborState.getBlock() instanceof FluidPipeBlock pipeBlock)) continue;

            BlockState updatedState = neighborState.setValue(
                    FluidPipeBlock.property(direction.getOpposite()),
                    connect ? FluidPipeBlock.CONNECTION : FluidPipeBlock.NO_CONNECTION);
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
        FluidPipeNetworkCache.invalidate(level);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult onWrenchUseNeighbor(BlockState state, BlockState neighborState,
                                                  Level level, BlockPos pos, BlockPos neighborPos,
                                                  Direction neighborFace, Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }
}
