package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class FoundryBlock extends FabricRecipeMachineBlock {
    public static final MapCodec<FoundryBlock> CODEC = simpleCodec(FoundryBlock::new);

    public FoundryBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends FoundryBlock> codec() {
        return CODEC;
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
}
