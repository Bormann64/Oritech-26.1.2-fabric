package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import team.reborn.energy.api.EnergyStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared directional segment implementation for the two physically separate
 * Oritech energy tiers. Only connection variants own an energy buffer.
 */
public class EnergyPipeBlock extends BaseEntityBlock implements SimpleWaterloggedBlock, EnergyPipeWrenchable {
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
        return updateConnections(base, level, pos, true, null);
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

    private boolean hasConnectedMachine(BlockState state, Level level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            if (!isConnected(state, side)) continue;
            BlockPos targetPos = pos.relative(side);
            if (isNetworkBlock(level.getBlockState(targetPos).getBlock())) continue;
            if (EnergyStorage.SIDED.find(level, targetPos, side.getOpposite()) != null) return true;
        }
        return false;
    }

    private BlockState refreshTopology(BlockState state, Level level, BlockPos pos,
                                       boolean createAllConnections, @Nullable Direction createDirection) {
        BlockState updated = updateConnections(state, level, pos, createAllConnections, createDirection);
        boolean shouldBeInterface = hasConnectedMachine(updated, level, pos);
        boolean isCurrentlyInterface = updated.getBlock() instanceof EnergyPipeBlock pipe
                && pipe.interfaceVariant;

        if (shouldBeInterface != isCurrentlyInterface) {
            EnergyPipeBlock replacement = shouldBeInterface ? getConnectionBlock() : getNormalBlock();
            updated = copyPipeState(updated, replacement);
        }
        return updateStraight(updated);
    }

    private BlockState updateConnections(BlockState state, Level level, BlockPos pos,
                                         boolean createAllConnections, @Nullable Direction createDirection) {
        for (Direction side : Direction.values()) {
            BlockPos neighborPos = pos.relative(side);
            BlockState neighborState = level.getBlockState(neighborPos);
            Block neighborBlock = neighborState.getBlock();
            boolean forceConnection = createAllConnections || side == createDirection;
            boolean connected;

            if (isSameTierNode(neighborBlock, superConductor)) {
                if (neighborBlock instanceof EnergyPipeDuctBlock) {
                    connected = forceConnection || isConnected(state, side);
                } else {
                    connected = forceConnection || (isConnected(state, side)
                            && neighborState.getValue(property(side.getOpposite())) != 0);
                }
            } else if (isNetworkBlock(neighborBlock)) {
                connected = false;
            } else {
                boolean hasHandler = EnergyStorage.SIDED.find(
                        level, neighborPos, side.getOpposite()) != null;
                connected = hasHandler && (forceConnection || isConnected(state, side));
            }

            state = state.setValue(property(side), connected ? 1 : 0);
        }
        return updateStraight(state);
    }

    private static BlockState copyPipeState(BlockState source, EnergyPipeBlock targetBlock) {
        BlockState result = targetBlock.defaultBlockState()
                .setValue(BlockStateProperties.WATERLOGGED, source.getValue(BlockStateProperties.WATERLOGGED));
        for (Direction side : Direction.values()) {
            result = result.setValue(property(side), source.getValue(property(side)));
        }
        return updateStraight(result);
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

        // Segment <-> interface swaps are presentation/BE variants of the same logical node.
        // Do not rebuild the node while the outer placement/toggle operation is still syncing its faces.
        if (isSameTierNode(oldState.getBlock(), superConductor)
                && isSameTierNode(state.getBlock(), superConductor)) {
            return;
        }

        boolean replacingSameTierNode = isSameTierNode(oldState.getBlock(), superConductor);
        BlockState current = level.getBlockState(pos);
        BlockState updated = refreshTopology(current, level, pos, !replacingSameTierNode, null);
        if (!updated.equals(current)) {
            replacePipeState(level, pos, current, updated);
        }
        syncAdjacentPipeConnections(level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                                     BlockPos pos, Direction directionToNeighbour, BlockPos neighborPos,
                                     BlockState neighborState, RandomSource random) {
        if (!(level instanceof Level world)) return state;
        if (state.getValue(BlockStateProperties.WATERLOGGED) && world instanceof ServerLevel serverLevel) {
            serverLevel.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(world));
        }
        boolean newMachineEndpoint = !isNetworkBlock(neighborState.getBlock())
                && EnergyStorage.SIDED.find(world, neighborPos, directionToNeighbour.getOpposite()) != null;
        BlockState updated = refreshTopology(state, world, pos, false,
                newMachineEndpoint ? directionToNeighbour : null);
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
            BlockState updated = pipe.refreshTopology(current, level, pos, false, null);
            if (!updated.equals(current)) replacePipeState(level, pos, current, updated);
        }
    }

    private static void replacePipeState(Level level, BlockPos pos, BlockState current, BlockState updated) {
        boolean currentlyHasInterface = current.getBlock() instanceof EnergyPipeBlock pipe
                && pipe.interfaceVariant;
        boolean willHaveInterface = updated.getBlock() instanceof EnergyPipeBlock pipe
                && pipe.interfaceVariant;
        if (currentlyHasInterface && !willHaveInterface) {
            // A normal segment is not part of ENERGY_PIPE_TYPE's valid block set.
            // Remove the old interface entity explicitly before changing its block state.
            level.removeBlockEntity(pos);
        }
        level.setBlockAndUpdate(pos, updated);
    }

    /** Called when a same-tier duct is placed beside an existing pipe node. */
    public static void connectToNewDuct(Level level, BlockPos pipePos, Direction side, boolean superConductor) {
        if (level.isClientSide()) return;
        BlockState current = level.getBlockState(pipePos);
        if (!(current.getBlock() instanceof EnergyPipeBlock pipe)
                || pipe.superConductor != superConductor) {
            return;
        }

        BlockState updated = current.setValue(property(side), 1);
        updated = pipe.refreshTopology(updated, level, pipePos, false, null);
        if (!updated.equals(current)) {
            replacePipeState(level, pipePos, current, updated);
        }
        pipe.syncAdjacentPipeConnections(level, pipePos);
        EnergyPipeNetworkCache.invalidate(level);
    }

    private void syncAdjacentPipeConnections(Level level, BlockPos pos) {
        BlockState ownState = level.getBlockState(pos);
        if (!(ownState.getBlock() instanceof EnergyPipeBlock ownPipe)) return;
        for (Direction side : Direction.values()) {
            BlockPos neighborPos = pos.relative(side);
            BlockState neighborState = level.getBlockState(neighborPos);
            if (!(neighborState.getBlock() instanceof EnergyPipeBlock neighborPipe)
                    || neighborPipe.superConductor != ownPipe.superConductor) {
                continue;
            }
            int desired = ownState.getValue(property(side));
            BlockState updatedNeighbor = neighborState
                    .setValue(property(side.getOpposite()), desired);
            updatedNeighbor = updateStraight(updatedNeighbor);
            if (!updatedNeighbor.equals(neighborState)) {
                level.setBlockAndUpdate(neighborPos, updatedNeighbor);
            }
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

    /** Toggles one pipe face. A newly enabled face must lead to a compatible network or energy endpoint. */
    public boolean toggleSideConnection(Level level, BlockPos pos, Direction side) {
        if (level.isClientSide()) return false;
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof EnergyPipeBlock currentPipe)
                || currentPipe.superConductor != superConductor) {
            return false;
        }

        boolean createConnection = !isConnected(state, side);
        BlockPos targetPos = pos.relative(side);
        if (createConnection && !isValidConnectionTarget(level, targetPos, side.getOpposite())) return false;

        BlockState updated = state.setValue(property(side), createConnection ? 1 : 0);
        updated = refreshTopology(updated, level, pos, false, createConnection ? side : null);
        replacePipeState(level, pos, state, updated);
        syncAdjacentPipeConnections(level, pos);
        EnergyPipeNetworkCache.invalidate(level);

        var sound = getSoundType(state);
        level.playSound(null, pos, sound.getPlaceSound(), net.minecraft.sounds.SoundSource.BLOCKS,
                sound.getVolume() * 0.5f, sound.getPitch());
        return true;
    }

    private boolean isValidConnectionTarget(Level level, BlockPos targetPos, Direction insertedFrom) {
        Block targetBlock = level.getBlockState(targetPos).getBlock();
        if (isSameTierNode(targetBlock, superConductor)) return true;
        if (isNetworkBlock(targetBlock)) return false;
        return EnergyStorage.SIDED.find(level, targetPos, insertedFrom) != null;
    }

    @Override
    public InteractionResult onWrenchUse(BlockState state, Level level, BlockPos pos,
                                         Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            level.destroyBlock(pos, true, player);
            EnergyPipeNetworkCache.invalidate(level);
            return InteractionResult.SUCCESS;
        }
        return toggleSideConnection(level, pos, getInteractDirection(state, pos, player))
                ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    @Override
    public InteractionResult onWrenchUseNeighbor(BlockState state, BlockState neighborState,
                                                  Level level, BlockPos pos, BlockPos neighborPos,
                                                  Direction neighborFace, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            level.destroyBlock(pos, true, player);
            EnergyPipeNetworkCache.invalidate(level);
            return InteractionResult.SUCCESS;
        }
        return toggleSideConnection(level, pos, neighborFace.getOpposite())
                ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    private Direction getInteractDirection(BlockState state, BlockPos pos, Player player) {
        List<VoxelShape> activeShapes = new ArrayList<>();
        if (isConnected(state, Direction.NORTH)) activeShapes.add(Block.box(5, 5, 0, 11, 11, 5));
        if (isConnected(state, Direction.EAST)) activeShapes.add(Block.box(11, 5, 5, 16, 11, 11));
        if (isConnected(state, Direction.SOUTH)) activeShapes.add(Block.box(5, 5, 11, 11, 11, 16));
        if (isConnected(state, Direction.WEST)) activeShapes.add(Block.box(0, 5, 5, 5, 11, 11));
        if (isConnected(state, Direction.UP)) activeShapes.add(Block.box(5, 11, 5, 11, 16, 11));
        if (isConnected(state, Direction.DOWN)) activeShapes.add(Block.box(5, 0, 5, 11, 5, 11));
        activeShapes.add(Block.box(5, 5, 5, 11, 11, 11));

        VoxelShape targetShape = activeShapes.getFirst();
        double nearestDistance = Double.MAX_VALUE;
        Vec3 hitPosition = Vec3.ZERO;
        Vec3 start = player.getEyePosition(0.0f);
        Vec3 end = start.add(player.getViewVector(0.0f).scale(5.0));

        for (VoxelShape shape : activeShapes) {
            var hit = shape.clip(start, end, pos);
            if (hit == null) continue;
            if (shape == activeShapes.getLast() && nearestDistance < Double.MAX_VALUE) continue;

            double distance = hit.getLocation().distanceTo(start);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                targetShape = shape;
                hitPosition = hit.getLocation();
            }
        }

        Vec3 center = targetShape.bounds().getCenter();
        Vec3 difference = center.subtract(new Vec3(0.5, 0.5, 0.5));
        if (difference.equals(Vec3.ZERO)) {
            difference = hitPosition.subtract(center.add(Vec3.atLowerCornerOf(pos)));
        }
        return Direction.getApproximateNearest(difference.x, difference.y, difference.z);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return interfaceVariant ? new EnergyPipeBlockEntity(pos, state) : null;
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
