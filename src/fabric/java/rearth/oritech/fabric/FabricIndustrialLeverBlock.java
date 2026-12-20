package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Original Oritech industrial lever collision profile. */
public final class FabricIndustrialLeverBlock extends LeverBlock {
    private static final VoxelShape CEILING_SHAPE = Block.box(2.0, 10.0, 2.0, 14.0, 16.0, 14.0);
    private static final VoxelShape FLOOR_SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 6.0, 14.0);
    private static final VoxelShape NORTH_SHAPE = Block.box(2.0, 2.0, 10.0, 14.0, 14.0, 16.0);
    private static final VoxelShape SOUTH_SHAPE = Block.box(2.0, 2.0, 0.0, 14.0, 14.0, 6.0);
    private static final VoxelShape WEST_SHAPE = Block.box(10.0, 2.0, 2.0, 16.0, 14.0, 14.0);
    private static final VoxelShape EAST_SHAPE = Block.box(0.0, 2.0, 2.0, 6.0, 14.0, 14.0);

    public FabricIndustrialLeverBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACE)) {
            case FLOOR -> FLOOR_SHAPE;
            case WALL -> switch (state.getValue(FACING)) {
                case EAST -> EAST_SHAPE;
                case WEST -> WEST_SHAPE;
                case SOUTH -> SOUTH_SHAPE;
                default -> NORTH_SHAPE;
            };
            default -> CEILING_SHAPE;
        };
    }
}
