package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public final class BigSolarPanelBlock extends BaseEntityBlock {
    public static final MapCodec<BigSolarPanelBlock> CODEC = simpleCodec(BigSolarPanelBlock::new);
    public static final BooleanProperty ASSEMBLED = BooleanProperty.create("machine_assembled");

    public BigSolarPanelBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ASSEMBLED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(ASSEMBLED);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BigSolarPanelBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof BigSolarPanelBlockEntity solarPanel
                && !state.getValue(ASSEMBLED)
                && stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof FabricMachineCoreBlock) {
            if (solarPanel.placeNextCore(serverLevel, stack, player)) {
                player.sendOverlayMessage(Component.literal("Big Solar Panel core placed"));
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel serverLevel)
                || !(level.getBlockEntity(pos) instanceof BigSolarPanelBlockEntity solarPanel)) return InteractionResult.PASS;
        if (!state.getValue(ASSEMBLED)) {
            if (solarPanel.assembleMultiblock(serverLevel)) {
                player.sendOverlayMessage(Component.literal("Big Solar Panel assembled"));
            } else {
                player.sendSystemMessage(Component.translatable("message.oritech.machine.missing_core"));
            }
            return InteractionResult.SUCCESS;
        }
        player.sendSystemMessage(Component.translatable(
                "message.oritech.generator.production_rate", solarPanel.getProductionRate(), solarPanel.getCoreQuality()));
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof BigSolarPanelBlockEntity solarPanel) {
            solarPanel.onControllerBroken();
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos,
                                  net.minecraft.world.level.Explosion explosion,
                                  java.util.function.BiConsumer<ItemStack, BlockPos> onHit) {
        if (level.getBlockEntity(pos) instanceof BigSolarPanelBlockEntity solarPanel) solarPanel.onControllerBroken();
        super.onExplosionHit(state, level, pos, explosion, onHit);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != OritechFabricContent.BIG_SOLAR_PANEL_TYPE) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BigSolarPanelBlockEntity>)
                (world, pos, blockState, solarPanel) -> {
                    if (world instanceof ServerLevel serverLevel) solarPanel.serverTick(serverLevel);
                };
    }
}
