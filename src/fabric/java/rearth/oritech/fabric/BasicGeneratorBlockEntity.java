package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class BasicGeneratorBlockEntity extends FabricPoweredBlockEntity {
    public static final long CAPACITY = 100_000L;
    public static final long PRODUCTION_PER_TICK = 64L;
    public static final long MAX_EXTRACTION_PER_TICK = 512L;

    private ItemStack fuel = ItemStack.EMPTY;
    private int burnTime;
    private int maxBurnTime;

    public BasicGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.BASIC_GENERATOR_TYPE, pos, state, CAPACITY);
    }

    public boolean insertFuel(ServerLevel level, ItemStack heldStack) {
        if (heldStack.isEmpty() || level.fuelValues().burnDuration(heldStack) <= 0 || heldStack.getItem() instanceof BucketItem)
            return false;

        if (!fuel.isEmpty() && fuel.getItem() != heldStack.getItem())
            return false;

        if (fuel.isEmpty()) fuel = heldStack.copyWithCount(1);
        else if (fuel.getCount() < fuel.getMaxStackSize()) fuel.grow(1);
        else return false;

        heldStack.shrink(1);
        setChanged();
        return true;
    }

    public void serverTick(ServerLevel level) {
        if (storedEnergy < energyCapacity && burnTime <= 0 && !fuel.isEmpty()) {
            int duration = level.fuelValues().burnDuration(fuel);
            if (duration > 0) {
                fuel.shrink(1);
                if (fuel.isEmpty()) fuel = ItemStack.EMPTY;
                burnTime = duration;
                maxBurnTime = duration;
            }
        }

        // The original basic generator produces 64 RF per burn tick and stores
        // up to 100,000 RF. It stops burning while full rather than voiding power.
        if (burnTime > 0 && storedEnergy < energyCapacity) {
            storedEnergy = Math.min(energyCapacity, storedEnergy + PRODUCTION_PER_TICK);
            burnTime--;
            setChanged();
        }

        long remaining = Math.min(storedEnergy, MAX_EXTRACTION_PER_TICK);
        if (remaining > 0) {
            for (Direction direction : Direction.values()) {
                var target = level.getBlockEntity(worldPosition.relative(direction));
                if (target instanceof FabricEnergyReceiver receiver) {
                    long moved = receiver.receiveEnergy(remaining);
                    remaining -= moved;
                    if (remaining <= 0) break;
                }
            }

            long extracted = Math.min(storedEnergy, Math.min(MAX_EXTRACTION_PER_TICK, storedEnergy - remaining));
            if (extracted > 0) {
                storedEnergy -= extracted;
                setChanged();
            }
        }

        working = burnTime > 0;
    }

    public int getBurnTime() {
        return burnTime;
    }

    public int getMaxBurnTime() {
        return maxBurnTime;
    }

    public ItemStack getFuel() {
        return fuel;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Fuel", ItemStack.OPTIONAL_CODEC, fuel);
        output.putInt("BurnTime", burnTime);
        output.putInt("MaxBurnTime", maxBurnTime);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        fuel = input.read("Fuel", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        burnTime = Math.max(0, input.getIntOr("BurnTime", 0));
        maxBurnTime = Math.max(0, input.getIntOr("MaxBurnTime", 0));
    }
}
