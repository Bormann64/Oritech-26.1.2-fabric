package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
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
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public final class FluidTankBlock extends BaseEntityBlock {
    public static final MapCodec<FluidTankBlock> CODEC = simpleCodec(FluidTankBlock::new);

    public FluidTankBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidTankBlockEntity(pos, state);
    }

    @Override
    public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                       Player player, net.minecraft.world.InteractionHand hand,
                                       BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel) || !(level.getBlockEntity(pos) instanceof FluidTankBlockEntity tank)) {
            return InteractionResult.PASS;
        }

        ContainerItemContext context = ContainerItemContext.forPlayerInteraction(player, hand);
        Storage<FluidVariant> itemStorage = context.find(FluidStorage.ITEM);
        if (itemStorage == null) return InteractionResult.PASS;

        Storage<FluidVariant> tankStorage = tank.getFluidStorage();
        long moved = 0;
        if (itemStorage.supportsExtraction()) {
            moved = StorageUtil.move(itemStorage, tankStorage, variant -> true, FluidConstants.BUCKET, null);
        }
        if (moved == 0 && itemStorage.supportsInsertion()) {
            moved = StorageUtil.move(tankStorage, itemStorage, variant -> true, FluidConstants.BUCKET, null);
        }

        if (moved > 0) {
            player.sendOverlayMessage(Component.literal("Fluid transferred: " + moved + " droplets"));
            return InteractionResult.SUCCESS;
        }
        player.sendOverlayMessage(Component.literal("Fluid Tank · " + tank.getStoredAmount() +
                "/" + FluidTankBlockEntity.CAPACITY + " droplets"));
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof FluidTankBlockEntity tank) {
            player.sendOverlayMessage(Component.literal("Fluid Tank · " + tank.getStoredAmount() +
                    "/" + FluidTankBlockEntity.CAPACITY + " droplets"));
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }
}
