package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Original Oritech wall/floor/ceiling light geometry, adapted for Fabric registration. */
public final class FabricWallMountedLightBlock extends FaceAttachedHorizontalDirectionalBlock {
    private final VoxelShape northWallShape;
    private final VoxelShape southWallShape;
    private final VoxelShape westWallShape;
    private final VoxelShape eastWallShape;
    private final VoxelShape floorZAxisShape;
    private final VoxelShape floorXAxisShape;
    private final VoxelShape ceilingZAxisShape;
    private final VoxelShape ceilingXAxisShape;

    public FabricWallMountedLightBlock(Properties properties, int height) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(FACE, AttachFace.FLOOR));

        southWallShape = Block.box(5.0, 0, 0.0, 11.0, 16.0, height);
        northWallShape = Block.box(5.0, 0, 16 - height, 11.0, 16.0, 16.0);
        westWallShape = Block.box(16 - height, 0, 5.0, 16.0, 16.0, 11.0);
        eastWallShape = Block.box(0.0, 0, 5.0, height, 16.0, 11.0);
        floorZAxisShape = Block.box(5.0, 0.0, 0, 11.0, height, 16.0);
        floorXAxisShape = Block.box(0.0, 0.0, 5.0, 16.0, height, 11.0);
        ceilingZAxisShape = Block.box(5.0, 16 - height, 0, 11.0, 16.0, 16.0);
        ceilingXAxisShape = Block.box(0.0, 16 - height, 5.0, 16.0, 16.0, 11.0);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACE)) {
            case FLOOR -> switch (state.getValue(FACING).getAxis()) {
                case X -> floorXAxisShape;
                default -> floorZAxisShape;
            };
            case WALL -> switch (state.getValue(FACING)) {
                case EAST -> eastWallShape;
                case WEST -> westWallShape;
                case SOUTH -> southWallShape;
                default -> northWallShape;
            };
            default -> switch (state.getValue(FACING).getAxis()) {
                case X -> ceilingXAxisShape;
                default -> ceilingZAxisShape;
            };
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FACE);
    }

    @Override
    protected MapCodec<? extends FaceAttachedHorizontalDirectionalBlock> codec() {
        return null;
    }
}
