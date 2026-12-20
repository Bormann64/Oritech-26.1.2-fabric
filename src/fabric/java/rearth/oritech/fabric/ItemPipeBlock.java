package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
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
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Base item-pipe segment. Its six connection properties drive the same multipart
 * models as the original Oritech pipe; inventory-facing segments are promoted to
 * ItemPipeConnectionBlock so the interface has its own model/state identity.
 */
public class ItemPipeBlock extends BaseEntityBlock implements PipeWrenchable {
    public static final MapCodec<ItemPipeBlock> CODEC = simpleCodec(ItemPipeBlock::new);

    public static final IntegerProperty NORTH = IntegerProperty.create("north", 0, 2);
    public static final IntegerProperty EAST = IntegerProperty.create("east", 0, 2);
    public static final IntegerProperty SOUTH = IntegerProperty.create("south", 0, 2);
    public static final IntegerProperty WEST = IntegerProperty.create("west", 0, 2);
    public static final IntegerProperty UP = IntegerProperty.create("up", 0, 2);
    public static final IntegerProperty DOWN = IntegerProperty.create("down", 0, 2);
    public static final BooleanProperty STRAIGHT = BooleanProperty.create("straight");

    private static final VoxelShape[] THIN_SHAPES = createShapes(6, 10);
    protected static final VoxelShape[] THICK_SHAPES = createShapes(5, 11);

    public ItemPipeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(NORTH, 0)
                .setValue(EAST, 0)
                .setValue(SOUTH, 0)
                .setValue(WEST, 0)
                .setValue(UP, 0)
                .setValue(DOWN, 0)
                .setValue(STRAIGHT, false));
    }

    protected BlockState normalVariantState() {
        return OritechFabricContent.ITEM_PIPE_BLOCK.defaultBlockState();
    }

    protected BlockState connectionVariantState() {
        return OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK.defaultBlockState();
    }

    protected VoxelShape shapeFor(BlockState state) {
        return THIN_SHAPES[connectionMask(state)];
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
    public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
                               net.minecraft.world.phys.shapes.CollisionContext context) {
        return shapeFor(state);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
                                        net.minecraft.world.phys.shapes.CollisionContext context) {
        return shapeFor(state);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return getPlacementState(context.getLevel(), context.getClickedPos());
    }

    public BlockState getPlacementState(Level level, BlockPos pos) {
        if (!(this instanceof ItemPipeConnectionBlock) && hasInventoryNeighbor(level, pos)) {
            BlockState connectionState = connectionVariantState();
            return updateConnections(connectionState, level, pos);
        }
        return updateConnections(defaultBlockState(), level, pos);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean notify) {
        if (oldState.getBlock() == state.getBlock()) return;
        ItemPipeNetworkCache.invalidate(level);
        if (level.isClientSide()) return;

        if (!(this instanceof ItemPipeConnectionBlock) && hasInventoryNeighbor(level, pos)) {
            BlockState connectionState = connectionVariantState();
            level.setBlockAndUpdate(pos, updateConnections(connectionState, level, pos));
            syncAdjacentPipeConnections(level, pos);
            return;
        }

        BlockState updated = updateConnections(state, level, pos);
        if (!updated.equals(state)) {
            level.setBlock(pos, updated, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE, 0);
        }
        syncAdjacentPipeConnections(level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                                     BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos,
                                     BlockState neighbourState, RandomSource random) {
        if (!(level instanceof Level world)) return state;

        BlockState updated = updateConnectionForNeighbor(state, world, pos,
                directionToNeighbour, neighbourState);
        boolean hasInventory = hasInventoryNeighbor(world, pos);
        if (!(updated.getBlock() instanceof ItemPipeConnectionBlock) && hasInventory) {
            updated = copyConnections(updated, connectionVariantState());
        } else if (updated.getBlock() instanceof ItemPipeConnectionBlock && !hasInventory) {
            updated = copyConnections(updated, normalVariantState());
        }
        if (!updated.equals(state)) ItemPipeNetworkCache.invalidate(world);
        return updated;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state,
                                        net.minecraft.world.entity.player.Player player) {
        if (!level.isClientSide()) ItemPipeNetworkCache.invalidate(level);
        return super.playerWillDestroy(level, pos, state, player);
    }

    public BlockState updateConnections(BlockState state, LevelReader level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos neighborPos = pos.relative(direction);
            BlockState neighborState = level.getBlockState(neighborPos);
            boolean connected = neighborState.getBlock() instanceof ItemPipeBlock
                    || neighborState.getBlock() instanceof ItemPipeDuctBlock
                    || level.getBlockEntity(neighborPos) instanceof Container;

            if (!connected && level instanceof Level world) {
                connected = ItemStorage.SIDED.find(world, neighborPos, direction.getOpposite()) != null;
            }
            int currentConnection = state.getValue(property(direction));
            int nextConnection = connected ? 1 : 0;
            if (connected && state.getBlock() instanceof ItemPipeConnectionBlock
                    && currentConnection == ItemPipeConnectionBlock.EXTRACT) {
                nextConnection = ItemPipeConnectionBlock.EXTRACT;
            }
            state = state.setValue(property(direction), nextConnection);
        }
        return updateStraight(state);
    }

    private BlockState updateConnectionForNeighbor(BlockState state, Level level, BlockPos pos,
                                                    Direction side, BlockState neighborState) {
        int current = state.getValue(property(side));
        int next;
        if (neighborState.getBlock() instanceof ItemPipeBlock) {
            next = neighborState.getValue(property(side.getOpposite())) == 0 ? 0 : 1;
        } else if (neighborState.getBlock() instanceof ItemPipeDuctBlock) {
            next = current;
        } else {
            boolean hasStorage = ItemStorage.SIDED.find(level, pos.relative(side), side.getOpposite()) != null
                    || level.getBlockEntity(pos.relative(side)) instanceof Container;
            next = hasStorage ? (current == 0 ? 1 : current) : 0;
        }
        return updateStraight(state.setValue(property(side), next));
    }

    private static BlockState copyConnections(BlockState source, BlockState target) {
        for (Direction side : Direction.values()) {
            target = target.setValue(property(side), source.getValue(property(side)));
        }
        return target.setValue(STRAIGHT, source.getValue(STRAIGHT));
    }

    private void syncAdjacentPipeConnections(Level level, BlockPos pos) {
        BlockState ownState = level.getBlockState(pos);
        for (Direction side : Direction.values()) {
            BlockPos neighborPos = pos.relative(side);
            BlockState neighborState = level.getBlockState(neighborPos);
            if (!(neighborState.getBlock() instanceof ItemPipeBlock neighborPipe)) continue;
            int connection = ownState.getValue(property(side)) == 0 ? 0 : 1;
            BlockState updatedNeighbor = neighborState.setValue(property(side.getOpposite()), connection);
            updatedNeighbor = neighborPipe.updateStraight(updatedNeighbor);
            if (!updatedNeighbor.equals(neighborState)) {
                level.setBlock(neighborPos, updatedNeighbor,
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE, 0);
            }
        }
    }

    public boolean toggleSideConnection(Level level, BlockPos pos, Direction side) {
        if (level.isClientSide()) return false;
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ItemPipeBlock currentPipe)) return false;

        boolean createConnection = state.getValue(property(side)) == 0;
        BlockPos targetPos = pos.relative(side);
        BlockState targetState = level.getBlockState(targetPos);
        if (createConnection && !(targetState.getBlock() instanceof ItemPipeBlock)
                && !(targetState.getBlock() instanceof ItemPipeDuctBlock)
                && ItemStorage.SIDED.find(level, targetPos, side.getOpposite()) == null
                && !(level.getBlockEntity(targetPos) instanceof Container)) {
            return false;
        }

        int next = createConnection ? 1 : 0;
        BlockState updated = currentPipe.updateStraight(state.setValue(property(side), next));
        if (createConnection && ItemStorage.SIDED.find(level, targetPos, side.getOpposite()) != null
                && !(updated.getBlock() instanceof ItemPipeConnectionBlock)) {
            updated = copyConnections(updated, connectionVariantState());
        }
        level.setBlock(pos, updated, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE, 0);

        if (targetState.getBlock() instanceof ItemPipeBlock neighborPipe) {
            BlockState updatedNeighbor = targetState.setValue(property(side.getOpposite()), next);
            updatedNeighbor = neighborPipe.updateStraight(updatedNeighbor);
            level.setBlock(targetPos, updatedNeighbor,
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE, 0);
        }
        ItemPipeNetworkCache.invalidate(level);
        return true;
    }

    @Override
    public InteractionResult onWrenchUse(BlockState state, Level level, BlockPos pos,
                                         Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            level.destroyBlock(pos, true, player);
            ItemPipeNetworkCache.invalidate(level);
            return InteractionResult.SUCCESS;
        }
        Direction selected = PipeWrenching.getInteractDirection(state, pos, player, 4,
                side -> state.getValue(property(side)) != 0);
        return toggleSideConnection(level, pos, selected)
                ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    @Override
    public InteractionResult onWrenchUseNeighbor(BlockState state, BlockState neighborState,
                                                  Level level, BlockPos pos, BlockPos neighborPos,
                                                  Direction neighborFace, Player player, InteractionHand hand) {
        return toggleSideConnection(level, pos, neighborFace.getOpposite())
                ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    private boolean hasInventoryNeighbor(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos neighborPos = pos.relative(direction);
            if (level.getBlockState(neighborPos).getBlock() instanceof ItemPipeBlock
                    || level.getBlockState(neighborPos).getBlock() instanceof ItemPipeDuctBlock) continue;
            if (level.getBlockEntity(neighborPos) instanceof Container) return true;
            if (ItemStorage.SIDED.find(level, neighborPos, direction.getOpposite()) != null) return true;
        }
        return false;
    }

    BlockState updateStraight(BlockState state) {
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

    static IntegerProperty property(Direction direction) {
        return switch (direction) {
            case NORTH -> NORTH;
            case EAST -> EAST;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case UP -> UP;
            case DOWN -> DOWN;
        };
    }

    protected static int connectionMask(BlockState state) {
        int mask = 0;
        if (state.getValue(NORTH) != 0) mask |= 1;
        if (state.getValue(EAST) != 0) mask |= 2;
        if (state.getValue(SOUTH) != 0) mask |= 4;
        if (state.getValue(WEST) != 0) mask |= 8;
        if (state.getValue(UP) != 0) mask |= 16;
        if (state.getValue(DOWN) != 0) mask |= 32;
        return mask;
    }

    private static VoxelShape[] createShapes(int min, int max) {
        VoxelShape center = Block.box(min, min, min, max, max, max);
        VoxelShape north = Block.box(min, min, 0, max, max, min);
        VoxelShape east = Block.box(max, min, min, 16, max, max);
        VoxelShape south = Block.box(min, min, max, max, max, 16);
        VoxelShape west = Block.box(0, min, min, min, max, max);
        VoxelShape up = Block.box(min, max, min, max, 16, max);
        VoxelShape down = Block.box(min, 0, min, max, min, max);
        VoxelShape[] shapes = new VoxelShape[64];
        for (int i = 0; i < shapes.length; i++) {
            VoxelShape shape = center;
            if ((i & 1) != 0) shape = Shapes.joinUnoptimized(shape, north, BooleanOp.OR);
            if ((i & 2) != 0) shape = Shapes.joinUnoptimized(shape, east, BooleanOp.OR);
            if ((i & 4) != 0) shape = Shapes.joinUnoptimized(shape, south, BooleanOp.OR);
            if ((i & 8) != 0) shape = Shapes.joinUnoptimized(shape, west, BooleanOp.OR);
            if ((i & 16) != 0) shape = Shapes.joinUnoptimized(shape, up, BooleanOp.OR);
            if ((i & 32) != 0) shape = Shapes.joinUnoptimized(shape, down, BooleanOp.OR);
            shapes[i] = shape.optimize();
        }
        return shapes;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ItemPipeBlockEntity(pos, state);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != OritechFabricContent.ITEM_PIPE_TYPE) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<ItemPipeBlockEntity>) (world, pos, blockState, entity) -> {
            if (world instanceof ServerLevel serverLevel) entity.serverTick(serverLevel);
        };
    }

    public static final class FramedItemPipeBlock extends ItemPipeBlock {
        public static final MapCodec<FramedItemPipeBlock> CODEC = simpleCodec(FramedItemPipeBlock::new);
        public FramedItemPipeBlock(Properties properties) { super(properties); }
        @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
        @Override protected BlockState normalVariantState() {
            return OritechFabricContent.FRAMED_ITEM_PIPE_BLOCK.defaultBlockState();
        }
        @Override protected BlockState connectionVariantState() {
            return OritechFabricContent.FRAMED_ITEM_PIPE_CONNECTION_BLOCK.defaultBlockState();
        }
        @Override protected VoxelShape shapeFor(BlockState state) { return Shapes.block(); }
    }

    public static final class TransparentItemPipeBlock extends ItemPipeBlock {
        public static final MapCodec<TransparentItemPipeBlock> CODEC = simpleCodec(TransparentItemPipeBlock::new);
        public TransparentItemPipeBlock(Properties properties) { super(properties); }
        @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
        @Override protected BlockState normalVariantState() {
            return OritechFabricContent.TRANSPARENT_ITEM_PIPE_BLOCK.defaultBlockState();
        }
        @Override protected BlockState connectionVariantState() {
            return OritechFabricContent.TRANSPARENT_ITEM_PIPE_CONNECTION_BLOCK.defaultBlockState();
        }
        @Override protected VoxelShape shapeFor(BlockState state) {
            return THICK_SHAPES[connectionMask(state)];
        }
    }

}
