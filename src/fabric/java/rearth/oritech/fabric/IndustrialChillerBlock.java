package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
