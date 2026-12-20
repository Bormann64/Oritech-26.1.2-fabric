package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class SuperConductorConnectionBlock extends SuperConductorBlock implements EntityBlock {
    public static final MapCodec<SuperConductorConnectionBlock> CODEC = simpleCodec(SuperConductorConnectionBlock::new);

    public SuperConductorConnectionBlock(Properties properties) {
        super(properties, true);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EnergyPipeBlockEntity(pos, state);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                   BlockEntityType<T> type) {
        if (level.isClientSide() || type != OritechFabricContent.ENERGY_PIPE_TYPE) return null;
        return (BlockEntityTicker<T>) (world, pos, blockState, entity) -> {
            if (world instanceof ServerLevel serverLevel && entity instanceof EnergyPipeBlockEntity pipe) {
                pipe.serverTick(serverLevel);
            }
        };
    }
}
