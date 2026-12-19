package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class FabricMachineCoreBlockEntity extends BlockEntity implements FabricEnergyReceiver {
    private BlockPos controllerPos = BlockPos.ZERO;
    private boolean hasController;

    public FabricMachineCoreBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.MACHINE_CORE_TYPE, pos, state);
    }

    public boolean hasController() {
        return hasController;
    }

    public BlockPos getControllerPos() {
        return controllerPos;
    }

    public void setControllerPos(BlockPos pos) {
        controllerPos = pos.immutable();
        hasController = true;
        setChanged();
    }

    public void clearController() {
        controllerPos = BlockPos.ZERO;
        hasController = false;
        setChanged();
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        if (level == null || level.isClientSide() || !hasController) return 0;
        if (!(level.getBlockEntity(controllerPos) instanceof AtomicForgeBlockEntity forge)) return 0;
        return forge.receiveEnergy(maxReceive);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("HasController", hasController);
        if (hasController) output.putLong("ControllerPos", controllerPos.asLong());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        hasController = input.getBooleanOr("HasController", false);
        controllerPos = hasController
                ? BlockPos.of(input.getLongOr("ControllerPos", 0L))
                : BlockPos.ZERO;
    }
}
