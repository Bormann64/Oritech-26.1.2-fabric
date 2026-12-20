package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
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

    private static final int[] FUEL_SLOT = {0};
    private final FuelInventory fuelInventory = new FuelInventory();
    private int burnTime;
    private int maxBurnTime;

    public BasicGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.BASIC_GENERATOR_TYPE, pos, state, CAPACITY);
    }

    private boolean isFuel(ItemStack stack) {
        return !stack.isEmpty()
                && !(stack.getItem() instanceof BucketItem)
                && level instanceof ServerLevel serverLevel
                && serverLevel.fuelValues().burnDuration(stack) > 0;
    }

    public boolean insertFuel(ServerLevel level, ItemStack heldStack) {
        if (heldStack.isEmpty() || heldStack.getItem() instanceof BucketItem
                || level.fuelValues().burnDuration(heldStack) <= 0) return false;

        ItemStack current = fuelInventory.getItem(0);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, heldStack)) return false;
        if (current.isEmpty()) fuelInventory.setItem(0, heldStack.copyWithCount(1));
        else if (current.getCount() < current.getMaxStackSize()) {
            current.grow(1);
            fuelInventory.setChanged();
        } else {
            return false;
        }

        heldStack.shrink(1);
        setChanged();
        return true;
    }

    @Override
    protected long getMaxEnergyInsertion() {
        return 0L;
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        // Basic generators are sources, not storage sinks.
        return 0;
    }

    public void serverTick(ServerLevel level) {
        ItemStack fuel = fuelInventory.getItem(0);
        if (storedEnergy < energyCapacity && burnTime <= 0 && !fuel.isEmpty()) {
            int duration = level.fuelValues().burnDuration(fuel);
            if (duration > 0) {
                fuelInventory.removeItem(0, 1);
                burnTime = duration;
                maxBurnTime = duration;
            }
        }

        // The upstream basic generator produces 64 RF/t and stores up to 100,000 RF.
        if (burnTime > 0 && storedEnergy < energyCapacity) {
            storedEnergy = Math.min(energyCapacity, storedEnergy + PRODUCTION_PER_TICK);
            burnTime--;
            setChanged();
        }

        // Push no more than 512 RF/t into adjacent Oritech energy receivers.
        long offered = Math.min(storedEnergy, MAX_EXTRACTION_PER_TICK);
        long remaining = offered;
        for (Direction direction : Direction.values()) {
            if (remaining <= 0) break;
            var target = level.getBlockEntity(worldPosition.relative(direction));
            if (target instanceof FabricEnergyReceiver receiver) {
                long moved = Math.max(0, Math.min(remaining, receiver.receiveEnergy(remaining)));
                remaining -= moved;
            }
        }

        long extracted = offered - remaining;
        if (extracted > 0) {
            storedEnergy -= extracted;
            setChanged();
        }

        setWorking(burnTime > 0);
    }

    public int getBurnTime() {
        return burnTime;
    }

    public int getMaxBurnTime() {
        return maxBurnTime;
    }

    public ItemStack getFuel() {
        return fuelInventory.getItem(0);
    }

    public SimpleContainer getAutomationInventory() {
        return fuelInventory;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Fuel", ItemStack.OPTIONAL_CODEC, fuelInventory.getItem(0));
        output.putInt("BurnTime", burnTime);
        output.putInt("MaxBurnTime", maxBurnTime);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        fuelInventory.setItem(0, input.read("Fuel", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        burnTime = Math.max(0, input.getIntOr("BurnTime", 0));
        maxBurnTime = Math.max(0, input.getIntOr("MaxBurnTime", 0));
    }

    private final class FuelInventory extends SimpleContainer implements WorldlyContainer {
        private FuelInventory() {
            super(1);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot == 0 && isFuel(stack);
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return FUEL_SLOT;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
            return canPlaceItem(slot, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return false;
        }

        @Override
        public void setChanged() {
            BasicGeneratorBlockEntity.this.setChanged();
        }
    }
}
