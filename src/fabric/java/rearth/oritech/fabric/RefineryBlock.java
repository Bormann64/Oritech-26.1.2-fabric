package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public final class RefineryBlock extends BaseEntityBlock {
    public static final MapCodec<RefineryBlock> CODEC = simpleCodec(RefineryBlock::new);

    public RefineryBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RefineryBlockEntity(pos, state);
    }

    @Override
    public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                       Player player, net.minecraft.world.InteractionHand hand,
                                       BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof RefineryBlockEntity refinery
                && refinery.insertInput(stack)) {
            player.sendOverlayMessage(Component.literal("Refinery item input loaded"));
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                       Player player, net.minecraft.world.InteractionHand hand,
                                       BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel)
                || !(level.getBlockEntity(pos) instanceof RefineryBlockEntity refinery)) {
            return InteractionResult.PASS;
        }

        ContainerItemContext context = ContainerItemContext.forPlayerInteraction(player, hand);
        Storage<FluidVariant> itemStorage = context.find(FluidStorage.ITEM);
        if (itemStorage != null && itemStorage.supportsExtraction()) {
            long moved = StorageUtil.move(itemStorage, refinery.getFluidStorage(Direction.UP),
                    variant -> true, FluidConstants.BUCKET, null);
            if (moved > 0) {
                player.sendOverlayMessage(Component.literal("Refinery fluid input: " + moved + " droplets"));
                return InteractionResult.SUCCESS;
            }
        }

        if (refinery.insertInput(stack)) {
            player.sendOverlayMessage(Component.literal("Refinery item input loaded"));
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof RefineryBlockEntity refinery) {
            if (refinery.extractOutput(player)) {
                player.sendOverlayMessage(Component.literal("Refinery item output collected"));
            } else {
                player.sendOverlayMessage(Component.literal(
                        "Oritech Refinery · " + refinery.getStoredEnergy() + "/" +
                        refinery.getEnergyCapacity() + " RF · input " +
                        refinery.getInputFluidAmount() + "/" + RefineryBlockEntity.TANK_CAPACITY +
                        " · output " + refinery.getOutputFluidAmount() + "/" +
                        RefineryBlockEntity.TANK_CAPACITY + " droplets · progress " +
                        refinery.getProgress() + "/" + refinery.getProgressDuration()));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                   BlockEntityType<T> type) {
        if (level.isClientSide() || type != OritechFabricContent.REFINERY_TYPE) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<RefineryBlockEntity>) (world, blockPos, blockState, entity) -> {
            if (world instanceof ServerLevel serverLevel) entity.serverTick(serverLevel);
        };
    }
}
