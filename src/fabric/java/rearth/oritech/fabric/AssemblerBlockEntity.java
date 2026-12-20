package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public final class AssemblerBlockEntity extends FabricRecipeMachineBlockEntity {
    public AssemblerBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.ASSEMBLER_TYPE, pos, state, MachineKind.ASSEMBLER);
    }
}
