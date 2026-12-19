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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class LavaGeneratorBlock extends FabricGeneratorBlock {
    public static final MapCodec<LavaGeneratorBlock> CODEC = simpleCodec(LavaGeneratorBlock::new);

    public LavaGeneratorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends net.minecraft.world.level.block.BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends FabricMultiblockGeneratorBlockEntity> generatorType() {
        return OritechFabricContent.LAVA_GENERATOR_TYPE;
    }

    @Override
    protected boolean insertInput(ServerLevel level, BlockPos pos, ItemStack stack, Player player,
                                  net.minecraft.world.InteractionHand hand) {
        if (!(level.getBlockEntity(pos) instanceof LavaGeneratorBlockEntity generator)) return false;
        ContainerItemContext context = ContainerItemContext.forPlayerInteraction(player, hand);
        Storage<FluidVariant> containerStorage = context.find(FluidStorage.ITEM);
        if (containerStorage == null || !containerStorage.supportsExtraction()) return false;

        long moved = StorageUtil.move(containerStorage, generator.getFluidStorage(),
                variant -> variant.equals(FluidVariant.of(net.minecraft.world.level.material.Fluids.LAVA))
                        || variant.equals(FluidVariant.of(OritechFabricFluids.get("still_sheol_fire"))),
                FluidConstants.BUCKET, null);
        return moved > 0;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LavaGeneratorBlockEntity(pos, state);
    }

    @Override
    public net.minecraft.world.InteractionResult useWithoutItem(BlockState state,
            net.minecraft.world.level.Level level, BlockPos pos, Player player,
            net.minecraft.world.phys.BlockHitResult hit) {
        if (level.isClientSide()) return net.minecraft.world.InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof LavaGeneratorBlockEntity generator)) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        if (!generator.isAssembled()) return super.useWithoutItem(state, level, pos, player, hit);
        player.sendOverlayMessage(Component.literal(
                "Oritech Lava Generator · " + generator.getStoredEnergy() + "/" +
                generator.getEnergyCapacity() + " RF · " + generator.getStoredFluidName() + " " +
                generator.getStoredFluidAmount() + "/" + LavaGeneratorBlockEntity.FLUID_CAPACITY +
                " droplets · burn " + generator.getBurnTime() + "/" + generator.getMaxBurnTime()));
        return net.minecraft.world.InteractionResult.SUCCESS;
    }
}
