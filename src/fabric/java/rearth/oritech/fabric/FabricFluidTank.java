package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Transaction-safe single-variant fluid tank used by Fabric machine adapters.
 * All amounts use Fabric Transfer API droplets (81,000 per bucket).
 */
public final class FabricFluidTank extends SingleFluidStorage {
    private final long capacity;
    private final Runnable onChange;

    public FabricFluidTank(long capacity, Runnable onChange) {
        if (capacity < 0) throw new IllegalArgumentException("Fluid capacity cannot be negative");
        this.capacity = capacity;
        this.onChange = onChange;
    }

    @Override
    protected long getCapacity(FluidVariant variant) {
        return capacity;
    }

    @Override
    protected void onFinalCommit() {
        onChange.run();
    }

    public long getCapacity() {
        return capacity;
    }

    public void write(ValueOutput output, String key) {
        output.store(key, FluidVariant.CODEC, variant);
        output.putLong(key + "Amount", amount);
    }

    public void read(ValueInput input, String key) {
        variant = input.read(key, FluidVariant.CODEC).orElse(FluidVariant.blank());
        amount = Math.max(0, Math.min(capacity, input.getLongOr(key + "Amount", 0L)));
        if (amount == 0) variant = FluidVariant.blank();
    }
}
