package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class FluidTankBlockEntity extends BlockEntity {
    public static final long CAPACITY = 16L * 81_000L;
    private final FabricFluidTank tank = new FabricFluidTank(CAPACITY, this::onFluidChanged);

    public FluidTankBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.FLUID_TANK_TYPE, pos, state);
    }

    public Storage<FluidVariant> getFluidStorage() {
        return tank;
    }

    public long getStoredAmount() {
        return tank.amount;
    }

    private void onFluidChanged() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        tank.write(output, "Fluid");
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        tank.read(input, "Fluid");
    }
}
