package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

public final class RefineryChamberModuleBlock extends BaseEntityBlock {
    public static final MapCodec<RefineryChamberModuleBlock> CODEC = simpleCodec(RefineryChamberModuleBlock::new);
    public static final BooleanProperty ASSEMBLED = BooleanProperty.create("machine_assembled");

    public RefineryChamberModuleBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(ASSEMBLED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, ASSEMBLED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(
                BlockStateProperties.HORIZONTAL_FACING,
                context.getHorizontalDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RefineryChamberModuleBlockEntity(pos, state);
    }

    @Override
    public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                       Player player, net.minecraft.world.InteractionHand hand,
                                       BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel serverLevel)
                || !(level.getBlockEntity(pos) instanceof RefineryChamberModuleBlockEntity module)) {
            return InteractionResult.PASS;
        }

        if (!module.isAssembled() && stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof FabricMachineCoreBlock) {
            if (module.placeNextCore(serverLevel, stack, player)) {
                player.sendOverlayMessage(Component.literal("Refinery Chamber Module core placed"));
            } else {
                player.sendOverlayMessage(Component.literal("No remaining Chamber Module core position"));
            }
            return InteractionResult.SUCCESS;
        }

        Storage<FluidVariant> machineStorage = module.getFluidStorage();
        if (machineStorage != null) {
            ContainerItemContext context = ContainerItemContext.forPlayerInteraction(player, hand);
            Storage<FluidVariant> itemStorage = context.find(FluidStorage.ITEM);
            if (itemStorage != null && itemStorage.supportsInsertion() && machineStorage.supportsExtraction()) {
                long moved = StorageUtil.move(machineStorage, itemStorage,
                        variant -> true, FluidConstants.BUCKET, null);
                if (moved > 0) {
                    player.sendOverlayMessage(Component.literal("Chamber output drained: " + moved + " droplets"));
                    return InteractionResult.SUCCESS;
                }
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel serverLevel)
                || !(level.getBlockEntity(pos) instanceof RefineryChamberModuleBlockEntity module)) {
            return InteractionResult.PASS;
        }

        if (!module.isAssembled()) {
            if (module.assemble(serverLevel)) {
                player.sendOverlayMessage(Component.literal("Refinery Chamber Module assembled"));
            } else {
                player.sendOverlayMessage(Component.literal(
                        "Refinery Chamber Module requires five Machine Cores around the module"));
            }
            return InteractionResult.SUCCESS;
        }

        player.sendOverlayMessage(Component.literal(
                "Refinery Chamber Module · " + module.getFluidName() + " · " +
                module.getFluidAmount() + "/" + RefineryBlockEntity.MODULE_TANK_CAPACITY + " droplets"));
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof RefineryChamberModuleBlockEntity module) {
            module.releaseCores(level);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void destroy(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockState state) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof RefineryChamberModuleBlockEntity module) {
            module.releaseCores(level);
        }
        super.destroy(level, pos, state);
    }
}
