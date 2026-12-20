package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class AssemblerBlock extends FabricRecipeMachineBlock {
    public static final MapCodec<AssemblerBlock> CODEC = simpleCodec(AssemblerBlock::new);

    public AssemblerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends AssemblerBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends FabricRecipeMachineBlockEntity> machineType() {
        return OritechFabricContent.ASSEMBLER_TYPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AssemblerBlockEntity(pos, state);
    }
}
