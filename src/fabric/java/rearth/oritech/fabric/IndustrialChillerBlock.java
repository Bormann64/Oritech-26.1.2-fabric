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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public final class IndustrialChillerBlock extends BaseEntityBlock {
    public static final MapCodec<IndustrialChillerBlock> CODEC = simpleCodec(IndustrialChillerBlock::new);

    public IndustrialChillerBlock(Properties properties) {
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
        return new IndustrialChillerBlockEntity(pos, state);
    }

    @Override
    public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                       Player player, net.minecraft.world.InteractionHand hand,
                                       BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel)
                || !(level.getBlockEntity(pos) instanceof IndustrialChillerBlockEntity chiller)) {
            return InteractionResult.PASS;
        }

        ContainerItemContext context = ContainerItemContext.forPlayerInteraction(player, hand);
        Storage<FluidVariant> itemStorage = context.find(FluidStorage.ITEM);
        if (itemStorage == null || !itemStorage.supportsExtraction()) return InteractionResult.PASS;

        long moved = StorageUtil.move(itemStorage, chiller.getFluidInputStorage(),
                variant -> true, FluidConstants.BUCKET, null);
        if (moved > 0) {
            player.sendOverlayMessage(Component.literal("Industrial Chiller fluid input: " + moved + " droplets"));
            return InteractionResult.SUCCESS;
        }
        player.sendOverlayMessage(Component.literal("Chiller accepts water, lava or Oritech steam"));
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof IndustrialChillerBlockEntity chiller) {
            if (chiller.extractOutput(player)) {
                player.sendOverlayMessage(Component.literal("Industrial Chiller output collected"));
            } else {
                player.sendOverlayMessage(Component.literal(
                        "Oritech Industrial Chiller · " + chiller.getStoredEnergy() + "/" +
                        chiller.getEnergyCapacity() + " RF · fluid " + chiller.getInputFluidAmount() +
                        "/" + IndustrialChillerBlockEntity.FLUID_CAPACITY +
                        " droplets · progress " + chiller.getProgress() + "/" +
                        IndustrialChillerBlockEntity.RECIPE_TIME));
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
        if (level.isClientSide() || type != OritechFabricContent.INDUSTRIAL_CHILLER_TYPE) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<IndustrialChillerBlockEntity>) (world, pos, blockState, entity) -> {
            if (world instanceof ServerLevel serverLevel) entity.serverTick(serverLevel);
        };
    }
}
