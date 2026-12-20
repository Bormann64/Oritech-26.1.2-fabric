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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class RefineryChamberModuleBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<RefineryChamberModuleBlock> CODEC = simpleCodec(RefineryChamberModuleBlock::new);
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty ASSEMBLED = RefineryBlock.ASSEMBLED;

    public RefineryChamberModuleBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(ASSEMBLED, false));
    }

    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, ASSEMBLED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                context.getHorizontalDirection().getOpposite()).setValue(ASSEMBLED, false);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RefineryChamberModuleBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof RefineryChamberModuleBlockEntity module) {
            FabricFluidTank tank = module.getFluidStorage();
            if (tank != null && FabricFluidContainerInteraction.tryFluidBlockItemInteraction(
                    level, pos, player, hand, List.of(tank), List.of(tank))) {
                return InteractionResult.SUCCESS;
            }
        }

        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel serverLevel)
                || !(level.getBlockEntity(pos) instanceof RefineryChamberModuleBlockEntity module)) return InteractionResult.PASS;

        if (!state.getValue(ASSEMBLED) && stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof FabricMachineCoreBlock coreBlock) {
            if (module.placeNextCore(serverLevel, stack, coreBlock)) {
                player.sendOverlayMessage(Component.literal("Refinery chamber core placed"));
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }
        if (!state.getValue(ASSEMBLED)) {
            player.sendOverlayMessage(Component.literal("Refinery chamber requires five machine cores"));
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel serverLevel)
                || !(level.getBlockEntity(pos) instanceof RefineryChamberModuleBlockEntity module)) return InteractionResult.PASS;
        if (!state.getValue(ASSEMBLED)) {
            if (module.assembleMultiblock(serverLevel))
                player.sendOverlayMessage(Component.literal("Refinery chamber deployed"));
            else player.sendOverlayMessage(Component.literal("Refinery chamber: missing or invalid machine cores"));
            return InteractionResult.SUCCESS;
        }
        player.sendOverlayMessage(Component.literal(module.getStatusLine()));
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof RefineryChamberModuleBlockEntity module)
            module.onControllerBroken();
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos,
                                  net.minecraft.world.level.Explosion explosion,
                                  java.util.function.BiConsumer<ItemStack, BlockPos> onHit) {
        if (level.getBlockEntity(pos) instanceof RefineryChamberModuleBlockEntity module)
            module.onControllerBroken();
        super.onExplosionHit(state, level, pos, explosion, onHit);
    }
}
