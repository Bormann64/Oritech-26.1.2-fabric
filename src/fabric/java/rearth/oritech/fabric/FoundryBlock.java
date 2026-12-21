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
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public final class FoundryBlock extends FabricRecipeMachineBlock {
    public static final MapCodec<FoundryBlock> CODEC = simpleCodec(FoundryBlock::new);
    public static final BooleanProperty ASSEMBLED = BooleanProperty.create("machine_assembled");

    public FoundryBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(ASSEMBLED, false));
    }

    @Override
    protected MapCodec<? extends FoundryBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, ASSEMBLED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : state
                .setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite())
                .setValue(ASSEMBLED, false);
    }

    @Override
    protected BlockEntityType<? extends FabricRecipeMachineBlockEntity> machineType() {
        return OritechFabricContent.FOUNDRY_TYPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FoundryBlockEntity(pos, state);
    }

    @Override
    public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                       Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel)
                || !(level.getBlockEntity(pos) instanceof FoundryBlockEntity foundry)) {
            return InteractionResult.PASS;
        }

        if (!state.getValue(ASSEMBLED)
                && stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof FabricMachineCoreBlock
                && foundry.placeNextCore(player)) {
            return InteractionResult.SUCCESS;
        }

        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel serverLevel)
                || !(level.getBlockEntity(pos) instanceof FoundryBlockEntity foundry)) {
            return InteractionResult.PASS;
        }

        if (!state.getValue(ASSEMBLED)) {
            if (foundry.assembleMultiblock(serverLevel)) {
                player.sendOverlayMessage(Component.literal("Foundry assembled"));
            } else {
                player.sendSystemMessage(Component.translatable("message.oritech.machine.missing_core"));
            }
            return InteractionResult.SUCCESS;
        }

        return super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        resetMultiblock(state, level, pos);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              BlockEntity blockEntity, ItemStack tool) {
        resetMultiblock(state, level, pos);
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
    }

    @Override
    public void destroy(LevelAccessor level, BlockPos pos, BlockState state) {
        resetMultiblock(state, level, pos);
        super.destroy(level, pos, state);
    }

    @Override
    protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos,
                                  net.minecraft.world.level.Explosion explosion,
                                  java.util.function.BiConsumer<ItemStack, BlockPos> onHit) {
        resetMultiblock(state, level, pos);
        super.onExplosionHit(state, level, pos, explosion, onHit);
    }

    private static void resetMultiblock(BlockState state, LevelAccessor level, BlockPos pos) {
        if (!level.isClientSide() && state.getValue(ASSEMBLED)
                && level.getBlockEntity(pos) instanceof FoundryBlockEntity foundry) {
            foundry.onControllerBroken();
        }
    }
}
