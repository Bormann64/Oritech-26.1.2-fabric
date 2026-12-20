package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public final class ItemFilterBlock extends Block implements EntityBlock {
    public static final MapCodec<ItemFilterBlock> CODEC = simpleCodec(ItemFilterBlock::new);
    public static final EnumProperty<FilterColor> COLOR = EnumProperty.create("color", FilterColor.class);
    private static final VoxelShape[] SHAPES = createShapes();

    public enum FilterColor implements StringRepresentable {
        ORANGE, DIAMOND, CAMO, FLUXITE, WHITE, INDUSTRIAL, NETHERITE, REDSTONE, SCULK;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public ItemFilterBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(COLOR, FilterColor.ORANGE)
                .setValue(BlockStateProperties.FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COLOR, BlockStateProperties.FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null
                : state.setValue(BlockStateProperties.FACING, context.getClickedFace().getOpposite());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ItemFilterBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()
                && level.getBlockEntity(pos) instanceof ItemFilterBlockEntity filter) {
            player.openMenu(filter);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(BlockStateProperties.FACING).ordinal()];
    }

    @Override
    public VoxelShape getCollisionShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }

    private static VoxelShape[] createShapes() {
        VoxelShape[] parts = {
                Shapes.box(0.25, 0.25, -0.00375, 0.75, 0.75, 0.125),
                Shapes.box(0, 0.375, 0.375, 0.125, 0.625, 0.625),
                Shapes.box(0.375, 0.875, 0.375, 0.625, 1, 0.625),
                Shapes.box(0.875, 0.375, 0.375, 1, 0.625, 0.625),
                Shapes.box(0.375, 0, 0.375, 0.625, 0.125, 0.625),
                Shapes.box(0.375, 0.375, 0.875, 0.625, 0.625, 1),
                Shapes.box(0.1875, 0.1875, 0.1875, 0.8125, 0.8125, 0.8125),
                Shapes.box(0.4375, 0.1875, -0.03125, 0.5625, 0.8125, 0.1875),
                Shapes.box(0.1875, 0.4375, -0.03125, 0.8125, 0.5625, 0.1875),
                Shapes.box(0.125, 0.4375, 0.4375, 0.875, 0.5625, 0.5625),
                Shapes.box(0.4375, 0.125, 0.4375, 0.5625, 0.875, 0.5625),
                Shapes.box(0.4375, 0.4375, 0.8125, 0.5625, 0.5625, 0.875)
        };

        VoxelShape[] result = new VoxelShape[Direction.values().length];
        for (Direction facing : Direction.values()) {
            VoxelShape[] rotated = new VoxelShape[parts.length];
            for (int i = 0; i < parts.length; i++) {
                rotated[i] = rotatePart(parts[i], facing);
            }
            VoxelShape combined = rotated[0];
            for (int i = 1; i < rotated.length; i++) {
                combined = Shapes.or(combined, rotated[i]);
            }
            result[facing.ordinal()] = combined;
        }
        return result;
    }

    private static VoxelShape rotatePart(VoxelShape shape, Direction facing) {
        double minX = shape.min(Axis.X);
        double maxX = shape.max(Axis.X);
        double minY = shape.min(Axis.Y);
        double maxY = shape.max(Axis.Y);
        double minZ = shape.min(Axis.Z);
        double maxZ = shape.max(Axis.Z);
        return switch (facing) {
            case NORTH -> shape;
            case SOUTH -> Shapes.box(1 - maxX, minY, 1 - maxZ, 1 - minX, maxY, 1 - minZ);
            case EAST -> Shapes.box(1 - maxZ, minY, minX, 1 - minZ, maxY, maxX);
            case WEST -> Shapes.box(minZ, minY, 1 - maxX, maxZ, maxY, 1 - minX);
            case UP -> Shapes.box(minX, 1 - maxZ, minY, maxX, 1 - minZ, maxY);
            case DOWN -> Shapes.box(minX, minZ, minY, maxX, maxZ, maxY);
        };
    }
}
