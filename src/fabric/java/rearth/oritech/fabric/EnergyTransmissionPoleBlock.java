package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public final class EnergyTransmissionPoleBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<EnergyTransmissionPoleBlock> CODEC =
            simpleCodec(EnergyTransmissionPoleBlock::new);
    public static final BooleanProperty ASSEMBLED = BooleanProperty.create("machine_assembled");
    public static final EnumProperty<ColorVariant> COLOR = EnumProperty.create("color", ColorVariant.class);

    public EnergyTransmissionPoleBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(ASSEMBLED, false)
                .setValue(COLOR, ColorVariant.ORANGE));
    }

    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ASSEMBLED, COLOR);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING,
                        context.getHorizontalDirection().getClockWise().getOpposite())
                .setValue(ASSEMBLED, false)
                .setValue(COLOR, ColorVariant.ORANGE);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EnergyTransmissionPoleBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, net.minecraft.world.InteractionHand hand,
                                          BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof EnergyTransmissionPoleBlockEntity pole
                && stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof FabricMachineCoreBlock) {
            if (pole.placeNextCore(serverLevel, player, stack)) {
                player.sendOverlayMessage(Component.literal("Energy Transmission Pole core placed"));
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel serverLevel)
                || !(level.getBlockEntity(pos) instanceof EnergyTransmissionPoleBlockEntity pole)) {
            return InteractionResult.PASS;
        }
        if (!state.getValue(ASSEMBLED)) {
            if (pole.assembleMultiblock(serverLevel)) {
                player.sendOverlayMessage(Component.literal("Energy Transmission Pole assembled"));
            } else {
                player.sendSystemMessage(Component.translatable("message.oritech.machine.missing_core"));
            }
            return InteractionResult.SUCCESS;
        }
        player.sendOverlayMessage(Component.literal("Energy Transmission Pole · "
                + pole.getDisplayedEnergy() + " / "
                + OritechFabricConfig.energyTransmissionPoleCapacity() + " FE · "
                + pole.getConnections().size() + " pole links"));
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()
                && level.getBlockEntity(pos) instanceof EnergyTransmissionPoleBlockEntity pole) {
            pole.onControllerBroken();
            pole.onRemoved();
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos,
                                  net.minecraft.world.level.Explosion explosion,
                                  java.util.function.BiConsumer<ItemStack, BlockPos> onHit) {
        if (level.getBlockEntity(pos) instanceof EnergyTransmissionPoleBlockEntity pole) {
            pole.onControllerBroken();
            pole.onRemoved();
        }
        super.onExplosionHit(state, level, pos, explosion, onHit);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                   BlockEntityType<T> type) {
        if (level.isClientSide() || type != OritechFabricContent.ENERGY_TRANSMISSION_POLE_TYPE) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<EnergyTransmissionPoleBlockEntity>)
                (world, pos, blockState, pole) -> {
                    if (world instanceof ServerLevel serverLevel) pole.serverTick(serverLevel);
                };
    }

    public enum ColorVariant implements StringRepresentable {
        ORANGE, DIAMOND, CAMO, FLUXITE, WHITE, INDUSTRIAL, NETHERITE, REDSTONE, SCULK;
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }
}
