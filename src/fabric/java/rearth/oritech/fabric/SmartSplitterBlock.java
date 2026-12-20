package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/** Original Oritech Smart Splitter block-side controls and four directional state properties. */
public final class SmartSplitterBlock extends Block implements EntityBlock, FabricPaintableBlock {
    public static final EnumProperty<SideMode> NORTH = EnumProperty.create("north", SideMode.class);
    public static final EnumProperty<SideMode> EAST = EnumProperty.create("east", SideMode.class);
    public static final EnumProperty<SideMode> SOUTH = EnumProperty.create("south", SideMode.class);
    public static final EnumProperty<SideMode> WEST = EnumProperty.create("west", SideMode.class);

    public SmartSplitterBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(COLOR, FabricPaintableBlock.ColorVariant.ORANGE)
                .setValue(NORTH, SideMode.CLOSED)
                .setValue(EAST, SideMode.CLOSED)
                .setValue(SOUTH, SideMode.CLOSED)
                .setValue(WEST, SideMode.CLOSED));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COLOR, NORTH, EAST, SOUTH, WEST);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SmartSplitterBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != OritechFabricContent.SMART_SPLITTER_TYPE) return null;
        return (tickerLevel, pos, tickerState, entity) -> {
            if (entity instanceof SmartSplitterBlockEntity splitter) {
                splitter.serverTick(tickerLevel);
            }
        };
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof SmartSplitterBlockEntity splitter)) {
            return InteractionResult.PASS;
        }

        Direction clickedSide = hit.getDirection();
        if (!player.isShiftKeyDown() && clickedSide.getAxis().isHorizontal()) {
            boolean enabled = getSideMode(state, clickedSide) != SideMode.OUTPUT;
            SideMode next = enabled ? SideMode.OUTPUT : SideMode.CLOSED;
            level.setBlock(pos, setSideMode(state, clickedSide, next), Block.UPDATE_ALL);
            splitter.onOutputConfigurationChanged();
            player.sendSystemMessage(Component.translatable(
                    enabled
                            ? "message.oritech.smart_splitter.output_enabled"
                            : "message.oritech.smart_splitter.output_disabled",
                    Component.translatable("tooltip.oritech.input_dir." + clickedSide.getName())));
        } else {
            SmartSplitterBlockEntity.SplitMode mode = splitter.cycleMode();
            player.sendSystemMessage(Component.translatable(
                    "message.oritech.smart_splitter.mode",
                    Component.translatable(mode.translationKey())));
        }

        level.playSound(null, pos, SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_ON,
                SoundSource.BLOCKS, 0.8F, 1.1F);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        List<ItemStack> drops = super.getDrops(state, builder);
        BlockEntity entity = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (entity instanceof SmartSplitterBlockEntity splitter) {
            ItemStack stored = splitter.getStoredStack();
            if (!stored.isEmpty()) drops.add(stored);
            splitter.clearStoredStackForDrop();
        }
        return drops;
    }

    public static boolean isOutput(BlockState state, Direction direction) {
        return getSideMode(state, direction) == SideMode.OUTPUT;
    }

    public static SideMode getSideMode(BlockState state, Direction direction) {
        return direction.getAxis().isHorizontal() ? state.getValue(propertyFor(direction)) : SideMode.CLOSED;
    }

    public static BlockState setSideMode(BlockState state, Direction direction, SideMode mode) {
        if (!direction.getAxis().isHorizontal()) return state;
        return state.setValue(propertyFor(direction), mode);
    }

    private static EnumProperty<SideMode> propertyFor(Direction direction) {
        return switch (direction) {
            case NORTH -> NORTH;
            case EAST -> EAST;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            default -> throw new IllegalArgumentException("Not a horizontal direction: " + direction);
        };
    }

    public enum SideMode implements StringRepresentable {
        CLOSED,
        INPUT,
        OUTPUT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
