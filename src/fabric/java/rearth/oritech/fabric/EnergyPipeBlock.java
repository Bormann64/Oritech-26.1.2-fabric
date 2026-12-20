package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import team.reborn.energy.api.EnergyStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Shared directional segment implementation for the two physically separate
 * Oritech energy tiers. Only connection variants own an energy buffer.
 */
public class EnergyPipeBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
    public static final MapCodec<EnergyPipeBlock> CODEC = simpleCodec(EnergyPipeBlock::new);

    public static final IntegerProperty NORTH = IntegerProperty.create("north", 0, 1);
    public static final IntegerProperty EAST = IntegerProperty.create("east", 0, 1);
    public static final IntegerProperty SOUTH = IntegerProperty.create("south", 0, 1);
    public static final IntegerProperty WEST = IntegerProperty.create("west", 0, 1);
    public static final IntegerProperty UP = IntegerProperty.create("up", 0, 1);
    public static final IntegerProperty DOWN = IntegerProperty.create("down", 0, 1);
    public static final BooleanProperty STRAIGHT = BooleanProperty.create("straight");

    private static final VoxelShape[] THIN_SHAPES = createShapes(4);
    private static final VoxelShape[] EXTRA_THICK_SHAPES = createShapes(8);

    private final boolean superConductor;
    private final boolean interfaceVariant;

    public EnergyPipeBlock(Properties properties) {
        this(properties, false, false);
    }

    protected EnergyPipeBlock(Properties properties, boolean superConductor, boolean interfaceVariant) {
        super(properties);
        this.superConductor = superConductor;
        this.interfaceVariant = interfaceVariant;
        registerDefaultState(defaultBlockState()
                .setValue(NORTH, 0).setValue(EAST, 0).setValue(SOUTH, 0)
                .setValue(WEST, 0).setValue(UP, 0).setValue(DOWN, 0)
                .setValue(STRAIGHT, false).setValue(BlockStateProperties.WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, STRAIGHT, BlockStateProperties.WATERLOGGED);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               net.minecraft.world.phys.shapes.CollisionContext context) {
        return shapeFor(state);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        net.minecraft.world.phys.shapes.CollisionContext context) {
        return shapeFor(state);
    }

    private VoxelShape shapeFor(BlockState state) {
        return (superConductor ? EXTRA_THICK_SHAPES : THIN_SHAPES)[connectionMask(state)];
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return getPlacementState(context.getLevel(), context.getClickedPos());
    }

    public BlockState getPlacementState(Level level, BlockPos pos) {
        boolean waterlogged = level.getFluidState(pos).getType() == Fluids.WATER;
        boolean hasMachine = hasAdjacentEnergyHandler(level, pos);
        BlockState base = (hasMachine ? getConnectionBlock() : getNormalBlock()).defaultBlockState()
                .setValue(BlockStateProperties.WATERLOGGED, waterlogged);
        return updateConnections(base, level, pos);
    }

    protected EnergyPipeBlock getNormalBlock() {
        return superConductor
                ? (EnergyPipeBlock) OritechFabricContent.SUPERCONDUCTOR_BLOCK
                : (EnergyPipeBlock) OritechFabricContent.ENERGY_PIPE_BLOCK;
    }

    protected EnergyPipeBlock getConnectionBlock() {
        return superConductor
                ? (EnergyPipeBlock) OritechFabricContent.SUPERCONDUCTOR_CONNECTION_BLOCK
                : (EnergyPipeBlock) OritechFabricContent.ENERGY_PIPE_CONNECTION_BLOCK;
    }

    public boolean isSuperConductor() {
        return superConductor;
    }

    public boolean isInterfaceVariant() {
        return interfaceVariant;
    }

    public boolean isConnected(BlockState state, Direction direction) {
        return state.getValue(property(direction)) != 0;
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

    public static boolean isNetworkBlock(Block block) {
        return block instanceof EnergyPipeBlock || block instanceof EnergyPipeDuctBlock;
    }

    public static boolean isSameTierNode(Block block, boolean superConductor) {
        if (block instanceof EnergyPipeBlock pipe) return pipe.superConductor == superConductor;
        if (block instanceof EnergyPipeDuctBlock duct) return duct.isSuperConductor() == superConductor;
        return false;
    }

    private boolean hasAdjacentEnergyHandler(Level level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos targetPos = pos.relative(side);
            Block targetBlock = level.getBlockState(targetPos).getBlock();
            if (isNetworkBlock(targetBlock)) continue;
            if (EnergyStorage.SIDED.find(level, targetPos, side.getOpposite()) != null) return true;
        }
        return false;
    }

    private BlockState refreshTopology(BlockState state, Level level, BlockPos pos) {
        boolean shouldBeInterface = hasAdjacentEnergyHandler(level, pos);
        BlockState updated = state;
        if (shouldBeInterface != interfaceVariant) {
            EnergyPipeBlock replacement = shouldBeInterface ? getConnectionBlock() : getNormalBlock();
            updated = replacement.defaultBlockState()
                    .setValue(BlockStateProperties.WATERLOGGED, state.getValue(BlockStateProperties.WATERLOGGED));
        }
        return updateConnections(updated, level, pos);
    }

    private BlockState updateConnections(BlockState state, Level level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos neighborPos = pos.relative(side);
            Block neighborBlock = level.getBlockState(neighborPos).getBlock();
            boolean connected;
            if (isSameTierNode(neighborBlock, superConductor)) {
                connected = true;
            } else if (isNetworkBlock(neighborBlock)) {
                connected = false;
            } else {
                connected = EnergyStorage.SIDED.find(level, neighborPos, side.getOpposite()) != null;
            }
            state = state.setValue(property(side), connected ? 1 : 0);
        }
        return updateStraight(state);
    }

    private static BlockState updateStraight(BlockState state) {
        boolean north = state.getValue(NORTH) != 0;
        boolean east = state.getValue(EAST) != 0;
        boolean south = state.getValue(SOUTH) != 0;
        boolean west = state.getValue(WEST) != 0;
        boolean up = state.getValue(UP) != 0;
        boolean down = state.getValue(DOWN) != 0;
        boolean straight = north && south && !east && !west && !up && !down
                || east && west && !north && !south && !up && !down
                || up && down && !north && !south && !east && !west;
        return state.setValue(STRAIGHT, straight);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean notify) {
        if (oldState.getBlock() == state.getBlock()) return;
        EnergyPipeNetworkCache.invalidate(level);
        if (level.isClientSide()) return;
        BlockState current = level.getBlockState(pos);
        BlockState updated = refreshTopology(current, level, pos);
        if (!updated.equals(current)) level.setBlockAndUpdate(pos, updated);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                                     BlockPos pos, Direction directionToNeighbour, BlockPos neighborPos,
                                     BlockState neighborState, RandomSource random) {
        if (!(level instanceof Level world)) return state;
        if (state.getValue(BlockStateProperties.WATERLOGGED) && world instanceof ServerLevel serverLevel) {
            serverLevel.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(world));
        }
        BlockState updated = refreshTopology(state, world, pos);
        if (!updated.equals(state)) EnergyPipeNetworkCache.invalidate(world);
        return updated;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block sourceBlock,
                                   net.minecraft.world.level.redstone.Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, sourceBlock, orientation, movedByPiston);
        EnergyPipeNetworkCache.invalidate(level);
        if (level.isClientSide()) return;
        BlockState current = level.getBlockState(pos);
        if (current.getBlock() instanceof EnergyPipeBlock pipe) {
            BlockState updated = pipe.refreshTopology(current, level, pos);
            if (!updated.equals(current)) level.setBlockAndUpdate(pos, updated);
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) EnergyPipeNetworkCache.invalidate(level);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED)
                ? Fluids.WATER.getSource(false)
                : super.getFluidState(state);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return interfaceVariant ? new EnergyPipeBlockEntity(pos, state) : null;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state,
                                       boolean includeData, Player player) {
        return new ItemStack(getNormalBlock());
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                   BlockEntityType<T> type) {
        if (level.isClientSide() || !interfaceVariant || type != OritechFabricContent.ENERGY_PIPE_TYPE) return null;
        return (BlockEntityTicker<T>) (world, pos, blockState, entity) -> {
            if (world instanceof ServerLevel serverLevel && entity instanceof EnergyPipeBlockEntity pipe) {
                pipe.serverTick(serverLevel);
            }
        };
    }

    private static int connectionMask(BlockState state) {
        int mask = 0;
        if (state.getValue(NORTH) != 0) mask |= 1;
        if (state.getValue(EAST) != 0) mask |= 2;
        if (state.getValue(SOUTH) != 0) mask |= 4;
        if (state.getValue(WEST) != 0) mask |= 8;
        if (state.getValue(UP) != 0) mask |= 16;
        if (state.getValue(DOWN) != 0) mask |= 32;
        return mask;
    }

    private static VoxelShape[] createShapes(int width) {
        int min = (16 - width) / 2;
        int max = min + width;
        VoxelShape center = Block.box(min, min, min, max, max, max);
        VoxelShape north = Block.box(min, min, 0, max, max, min);
        VoxelShape east = Block.box(max, min, min, 16, max, max);
        VoxelShape south = Block.box(min, min, max, max, max, 16);
        VoxelShape west = Block.box(0, min, min, min, max, max);
        VoxelShape up = Block.box(min, max, min, max, 16, max);
        VoxelShape down = Block.box(min, 0, min, max, min, max);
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
}
