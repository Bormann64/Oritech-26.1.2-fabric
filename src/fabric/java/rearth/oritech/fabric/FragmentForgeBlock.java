package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public final class FragmentForgeBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<FragmentForgeBlock> CODEC = simpleCodec(FragmentForgeBlock::new);
    public static final BooleanProperty ASSEMBLED = BooleanProperty.create("machine_assembled");

    public FragmentForgeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(ASSEMBLED, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, ASSEMBLED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite())
                .setValue(ASSEMBLED, false);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FragmentForgeBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, net.minecraft.world.InteractionHand hand,
                                          BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof FragmentForgeBlockEntity forge) {
            if (!state.getValue(ASSEMBLED)
                    && stack.getItem() instanceof BlockItem blockItem
                    && blockItem.getBlock() instanceof FabricMachineCoreBlock coreBlock) {
                if (forge.placeNextCore(serverLevel, stack, coreBlock)) {
                    player.sendOverlayMessage(Component.literal("Fragment Forge core placed"));
                    return InteractionResult.SUCCESS;
                }
                return InteractionResult.PASS;
            }
            if (!state.getValue(ASSEMBLED)) {
                player.sendOverlayMessage(Component.literal("Fragment Forge requires seven machine cores"));
                return InteractionResult.SUCCESS;
            }
            if (forge.insertInput(stack)) {
                player.sendOverlayMessage(Component.literal("Fragment Forge input loaded"));
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof FragmentForgeBlockEntity forge) {
            if (!state.getValue(ASSEMBLED)) {
                if (forge.assembleMultiblock(serverLevel)) {
                    player.sendOverlayMessage(Component.literal("Fragment Forge assembled"));
                } else {
                    player.sendOverlayMessage(Component.literal("Fragment Forge: missing or invalid machine cores"));
                }
                return InteractionResult.SUCCESS;
            }
            forge.refreshYieldAddons(null);
            if (forge.extractOutputs(player)) {
                player.sendOverlayMessage(Component.literal("Fragment Forge products collected"));
            } else {
                player.sendOverlayMessage(Component.literal(
                        "Oritech Fragment Forge · " + forge.getStoredEnergy() + "/" +
                        forge.getEnergyCapacity() + " RF · progress " +
                        forge.getProgress() + "/" + forge.getProgressDuration()));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FragmentForgeBlockEntity forge) {
            forge.onControllerBroken();
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos,
                                  net.minecraft.world.level.Explosion explosion,
                                  java.util.function.BiConsumer<ItemStack, BlockPos> onHit) {
        if (level.getBlockEntity(pos) instanceof FragmentForgeBlockEntity forge) {
            forge.onControllerBroken();
        }
        super.onExplosionHit(state, level, pos, explosion, onHit);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                   BlockEntityType<T> type) {
        if (level.isClientSide() || type != OritechFabricContent.FRAGMENT_FORGE_TYPE) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<FragmentForgeBlockEntity>) (world, pos, blockState, entity) -> {
            if (world instanceof ServerLevel serverLevel) entity.serverTick(serverLevel);
        };
    }
}
