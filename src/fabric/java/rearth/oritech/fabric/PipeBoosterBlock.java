package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import org.jetbrains.annotations.Nullable;

/**
 * Horizontal-facing controller for the Item Pipe booster.
 * The attached pipe is directly behind the block, matching the original Geometry helper.
 */
public final class PipeBoosterBlock extends BaseEntityBlock {
    public static final MapCodec<PipeBoosterBlock> CODEC = simpleCodec(PipeBoosterBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public PipeBoosterBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    public static BlockPos getTargetPipePos(BlockPos boosterPos, Direction facing) {
        return boosterPos.relative(facing.getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        // Original Booster uses a GeckoLib block-entity renderer, ported separately from server logic.
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PipeBoosterBlockEntity(pos, state);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != OritechFabricContent.PIPE_BOOSTER_TYPE) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<PipeBoosterBlockEntity>)
                (world, pos, blockState, entity) -> {
                    if (world instanceof ServerLevel serverLevel) entity.serverTick(serverLevel);
                };
    }
}
