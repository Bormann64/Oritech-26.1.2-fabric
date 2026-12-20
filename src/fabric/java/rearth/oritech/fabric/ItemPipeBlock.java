package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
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
public class ItemPipeBlock extends BaseEntityBlock {
    public static final MapCodec<ItemPipeBlock> CODEC = simpleCodec(ItemPipeBlock::new);

    public static final IntegerProperty NORTH = IntegerProperty.create("north", 0, 2);
    public static final IntegerProperty EAST = IntegerProperty.create("east", 0, 2);
    public static final IntegerProperty SOUTH = IntegerProperty.create("south", 0, 2);
    public static final IntegerProperty WEST = IntegerProperty.create("west", 0, 2);
    public static final IntegerProperty UP = IntegerProperty.create("up", 0, 2);
    public static final IntegerProperty DOWN = IntegerProperty.create("down", 0, 2);
    public static final BooleanProperty STRAIGHT = BooleanProperty.create("straight");

    private static final VoxelShape[] SHAPES = createShapes();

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
        return SHAPES[connectionMask(state)];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
                                        net.minecraft.world.phys.shapes.CollisionContext context) {
        return SHAPES[connectionMask(state)];
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return getPlacementState(context.getLevel(), context.getClickedPos());
    }

    public BlockState getPlacementState(Level level, BlockPos pos) {
        if (!(this instanceof ItemPipeConnectionBlock) && hasInventoryNeighbor(level, pos)) {
            BlockState connectionState = OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK.defaultBlockState();
            return updateConnections(connectionState, level, pos);
        }
        return updateConnections(defaultBlockState(), level, pos);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean notify) {
        if (oldState.getBlock() == state.getBlock()) return;
        ItemPipeNetworkCache.invalidate(level);

        if (!(this instanceof ItemPipeConnectionBlock) && hasInventoryNeighbor(level, pos)) {
            BlockState connectionState = OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK.defaultBlockState();
            level.setBlockAndUpdate(pos, updateConnections(connectionState, level, pos));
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

        boolean hasInventory = hasInventoryNeighbor(world, pos);
        BlockState updated;
        if (!(this instanceof ItemPipeConnectionBlock) && hasInventory) {
            BlockState connectionState = OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK.defaultBlockState();
            updated = updateConnections(connectionState, world, pos);
        } else if (this instanceof ItemPipeConnectionBlock && !hasInventory) {
            updated = updateConnections(OritechFabricContent.ITEM_PIPE_BLOCK.defaultBlockState(), world, pos);
        } else {
            updated = updateConnections(state, world, pos);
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

    private BlockState updateStraight(BlockState state) {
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

    private static VoxelShape[] createShapes() {
        VoxelShape center = Block.box(6, 6, 6, 10, 10, 10);
        VoxelShape north = Block.box(6, 6, 0, 10, 10, 6);
        VoxelShape east = Block.box(10, 6, 6, 16, 10, 10);
        VoxelShape south = Block.box(6, 6, 10, 10, 10, 16);
        VoxelShape west = Block.box(0, 6, 6, 6, 10, 10);
        VoxelShape up = Block.box(6, 10, 6, 10, 16, 10);
        VoxelShape down = Block.box(6, 0, 6, 10, 6, 10);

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
}
