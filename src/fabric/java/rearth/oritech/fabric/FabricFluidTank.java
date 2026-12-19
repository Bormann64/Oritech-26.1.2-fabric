package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;

/**
 * One-variant transactional tank backed by Fabric Transfer API.
 * Amounts are expressed in Fabric's standard fluid units (droplets).
 */
public final class FabricFluidTank extends SingleFluidStorage {
    private final long capacity;
    private final Runnable onChange;

    public FabricFluidTank(long capacity, Runnable onChange) {
        if (capacity <= 0) throw new IllegalArgumentException("Tank capacity must be positive");
        this.capacity = capacity;
        this.onChange = onChange == null ? () -> {} : onChange;
    }

    @Override
    protected long getCapacity(FluidVariant variant) {
        return capacity;
    }

    @Override
    protected void onFinalCommit() {
        onChange.run();
    }

    public long capacity() {
        return capacity;
    }

    public long amount() {
        return getAmount();
    }

    public FluidVariant fluid() {
        return getResource();
    }

    public void writeTank(net.minecraft.world.level.storage.ValueOutput output, String key) {
        var child = output.child(key);
        writeValue(child);
    }

    public void readTank(net.minecraft.world.level.storage.ValueInput input, String key) {
        input.child(key).ifPresent(this::readValue);
    }
}
