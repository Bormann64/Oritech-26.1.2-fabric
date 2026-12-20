package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

/**
 * Shared buffered Fluid Pipe segment. When an adjacent fluid handler is present,
 * the segment is promoted to FluidPipeConnectionBlock, whose six-sided state
 * controls exactly which adjacent handlers may be used as extraction sources.
 */
public class FluidPipeBlock extends BaseEntityBlock {
    public static final MapCodec<FluidPipeBlock> CODEC = simpleCodec(FluidPipeBlock::new);

    public static final int NO_CONNECTION = 0;
    public static final int CONNECTION = 1;
    public static final IntegerProperty NORTH = IntegerProperty.create("north", 0, 2);
    public static final IntegerProperty EAST = IntegerProperty.create("east", 0, 2);
    public static final IntegerProperty SOUTH = IntegerProperty.create("south", 0, 2);
    public static final IntegerProperty WEST = IntegerProperty.create("west", 0, 2);
    public static final IntegerProperty UP = IntegerProperty.create("up", 0, 2);
    public static final IntegerProperty DOWN = IntegerProperty.create("down", 0, 2);
    public static final BooleanProperty STRAIGHT = BooleanProperty.create("straight");

    private static final VoxelShape[] SHAPES = createShapes();

    public FluidPipeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(NORTH, NO_CONNECTION)
                .setValue(EAST, NO_CONNECTION)
                .setValue(SOUTH, NO_CONNECTION)
                .setValue(WEST, NO_CONNECTION)
                .setValue(UP, NO_CONNECTION)
                .setValue(DOWN, NO_CONNECTION)
                .setValue(STRAIGHT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, STRAIGHT);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                               BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
        return SHAPES[connectionMask(state)];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                                        BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
        return SHAPES[connectionMask(state)];
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return getPlacementState(context.getLevel(), context.getClickedPos());
    }

    public BlockState getPlacementState(Level level, BlockPos pos) {
        BlockState initial = hasFluidHandlerNeighbor(level, pos)
                ? OritechFabricContent.FLUID_PIPE_CONNECTION_BLOCK.defaultBlockState()
                : defaultBlockState();
        return updateConnections(initial, level, pos);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean notify) {
        if (oldState.getBlock() == state.getBlock()) return;
        FluidPipeNetworkCache.invalidate(level);

        if (!(this instanceof FluidPipeConnectionBlock) && hasFluidHandlerNeighbor(level, pos)) {
            BlockState interfaceState = updateConnections(
                    OritechFabricContent.FLUID_PIPE_CONNECTION_BLOCK.defaultBlockState(), level, pos);
            level.setBlockAndUpdate(pos, interfaceState);
            return;
        }

        if (this instanceof FluidPipeConnectionBlock && !hasFluidHandlerNeighbor(level, pos)) {
            BlockState pipeState = updateConnections(OritechFabricContent.FLUID_PIPE_BLOCK.defaultBlockState(), level, pos);
            level.setBlockAndUpdate(pos, pipeState);
            return;
        }

        BlockState updated = updateConnections(state, level, pos);
        if (!updated.equals(state)) {
            level.setBlock(pos, updated, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE, 0);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                                     BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos,
                                     BlockState neighbourState, RandomSource random) {
        if (!(level instanceof Level world)) return state;

        boolean hasHandler = hasFluidHandlerNeighbor(world, pos);
        BlockState updated;
        if (!(this instanceof FluidPipeConnectionBlock) && hasHandler) {
            BlockState interfaceState = OritechFabricContent.FLUID_PIPE_CONNECTION_BLOCK.defaultBlockState();
            updated = updateConnections(interfaceState, world, pos);
        } else if (this instanceof FluidPipeConnectionBlock && !hasHandler) {
            BlockState pipeState = OritechFabricContent.FLUID_PIPE_BLOCK.defaultBlockState();
            updated = updateConnections(pipeState, world, pos);
        } else {
            updated = updateConnections(state, world, pos);
        }
        if (!updated.equals(state)) FluidPipeNetworkCache.invalidate(world);
        return updated;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos,
                            BlockState newState, boolean movedByPiston) {
        if (newState.getBlock() != state.getBlock()) {
            FluidPipeNetworkCache.invalidate(level);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    public BlockState updateConnections(BlockState state, Level level, BlockPos pos) {
        boolean isInterface = state.getBlock() instanceof FluidPipeConnectionBlock;

        for (Direction side : Direction.values()) {
            BlockPos neighborPos = pos.relative(side);
            BlockState neighborState = level.getBlockState(neighborPos);
            boolean pipeNeighbor = neighborState.getBlock() instanceof FluidPipeBlock;
            boolean handlerNeighbor = !pipeNeighbor
                    && FluidStorage.SIDED.find(level, neighborPos, side.getOpposite()) != null;
            boolean connected = pipeNeighbor || handlerNeighbor;

            int previous = state.getValue(property(side));
            int next = !connected ? NO_CONNECTION
                    : isInterface && handlerNeighbor && previous == FluidPipeConnectionBlock.EXTRACT
                    ? FluidPipeConnectionBlock.EXTRACT
                    : CONNECTION;
            state = state.setValue(property(side), next);
        }

        return updateStraight(state);
    }

    private boolean hasFluidHandlerNeighbor(Level level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos neighborPos = pos.relative(side);
            if (level.getBlockState(neighborPos).getBlock() instanceof FluidPipeBlock) continue;
            if (FluidStorage.SIDED.find(level, neighborPos, side.getOpposite()) != null) return true;
        }
        return false;
    }

    private BlockState updateStraight(BlockState state) {
        boolean north = state.getValue(NORTH) != NO_CONNECTION;
        boolean east = state.getValue(EAST) != NO_CONNECTION;
        boolean south = state.getValue(SOUTH) != NO_CONNECTION;
        boolean west = state.getValue(WEST) != NO_CONNECTION;
        boolean up = state.getValue(UP) != NO_CONNECTION;
        boolean down = state.getValue(DOWN) != NO_CONNECTION;

        boolean straight = north && south && !east && !west && !up && !down
                || east && west && !north && !south && !up && !down
                || up && down && !north && !south && !east && !west;
        return state.setValue(STRAIGHT, straight);
    }

    public static IntegerProperty property(Direction direction) {
        return switch (direction) {
            case NORTH -> NORTH;
            case EAST -> EAST;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case UP -> UP;
            case DOWN -> DOWN;
        };
    }

    private static int connectionMask(BlockState state) {
        int mask = 0;
        if (state.getValue(NORTH) != NO_CONNECTION) mask |= 1;
        if (state.getValue(EAST) != NO_CONNECTION) mask |= 2;
        if (state.getValue(SOUTH) != NO_CONNECTION) mask |= 4;
        if (state.getValue(WEST) != NO_CONNECTION) mask |= 8;
        if (state.getValue(UP) != NO_CONNECTION) mask |= 16;
        if (state.getValue(DOWN) != NO_CONNECTION) mask |= 32;
        return mask;
    }

    private static VoxelShape[] createShapes() {
        VoxelShape center = Block.box(5, 5, 5, 11, 11, 11);
        VoxelShape north = Block.box(5, 5, 0, 11, 11, 5);
        VoxelShape east = Block.box(11, 5, 5, 16, 11, 11);
        VoxelShape south = Block.box(5, 5, 11, 11, 11, 16);
        VoxelShape west = Block.box(0, 5, 5, 5, 11, 11);
        VoxelShape up = Block.box(5, 11, 5, 11, 16, 11);
        VoxelShape down = Block.box(5, 0, 5, 11, 5, 11);

        VoxelShape[] shapes = new VoxelShape[64];
        for (int mask = 0; mask < shapes.length; mask++) {
            VoxelShape shape = center;
            if ((mask & 1) != 0) shape = Shapes.joinUnoptimized(shape, north, BooleanOp.OR);
            if ((mask & 2) != 0) shape = Shapes.joinUnoptimized(shape, east, BooleanOp.OR);
            if ((mask & 4) != 0) shape = Shapes.joinUnoptimized(shape, south, BooleanOp.OR);
            if ((mask & 8) != 0) shape = Shapes.joinUnoptimized(shape, west, BooleanOp.OR);
            if ((mask & 16) != 0) shape = Shapes.joinUnoptimized(shape, up, BooleanOp.OR);
            if ((mask & 32) != 0) shape = Shapes.joinUnoptimized(shape, down, BooleanOp.OR);
            shapes[mask] = shape.optimize();
        }
        return shapes;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidPipeBlockEntity(pos, state);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                   BlockEntityType<T> type) {
        if (level.isClientSide() || type != OritechFabricContent.FLUID_PIPE_TYPE) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<FluidPipeBlockEntity>) (world, pos, blockState, entity) -> {
            if (world instanceof ServerLevel serverLevel) entity.serverTick(serverLevel);
        };
    }
}
