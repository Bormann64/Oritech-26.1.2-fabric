package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class FabricMachineYieldAddonBlockEntity extends BlockEntity {
    private BlockPos controllerOffset = BlockPos.ZERO;

    public FabricMachineYieldAddonBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.MACHINE_YIELD_ADDON_TYPE, pos, state);
    }

    public BlockPos getControllerPos() {
        return worldPosition.offset(controllerOffset);
    }

    public void setControllerPos(BlockPos controllerPos) {
        BlockPos offset = controllerPos.subtract(worldPosition);
        if (controllerOffset.equals(offset)) return;
        controllerOffset = offset;
        setChanged();
    }

    public void clearController() {
        if (controllerOffset.equals(BlockPos.ZERO)) return;
        controllerOffset = BlockPos.ZERO;
        setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("controller", BlockPos.CODEC, controllerOffset);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        controllerOffset = input.read("controller", BlockPos.CODEC).orElse(BlockPos.ZERO);
    }
}
