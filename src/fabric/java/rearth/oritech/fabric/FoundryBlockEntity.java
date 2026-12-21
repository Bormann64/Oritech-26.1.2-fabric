package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public final class FoundryBlockEntity extends FabricRecipeMachineBlockEntity {
    public FoundryBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.FOUNDRY_TYPE, pos, state, MachineKind.FOUNDRY);
    }

    @Override
    public boolean supportRecoloring() {
        return true;
    }
}
