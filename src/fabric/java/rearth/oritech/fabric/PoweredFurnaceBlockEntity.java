package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class PoweredFurnaceBlockEntity extends FabricPoweredBlockEntity {
    public static final long CAPACITY = 10_000L;
    public static final long MAX_INSERTION_PER_TICK = 256L;
    public static final int ENERGY_PER_TICK = 32;
    public static final double SPEED_MULTIPLIER = 0.5;

    private static final int INPUT_SLOT = 0;
    private static final int OUTPUT_SLOT = 1;
    private static final int[] INPUT_SLOTS = {INPUT_SLOT};
    private static final int[] OUTPUT_SLOTS = {OUTPUT_SLOT};

    private final FurnaceInventory inventory = new FurnaceInventory();
    private int progress;

    private record SmeltingTask(ItemStack output, int duration) {}

    public PoweredFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.POWERED_FURNACE_TYPE, pos, state, CAPACITY);
    }

    @Override
    protected long getMaxEnergyInsertion() {
        return MAX_INSERTION_PER_TICK;
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        return super.receiveEnergy(Math.min(maxReceive, MAX_INSERTION_PER_TICK));
    }

    public boolean insertInput(ServerLevel level, ItemStack heldStack) {
        if (heldStack.isEmpty() || findTask(level, heldStack) == null) return false;

        ItemStack current = inventory.getItem(INPUT_SLOT);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, heldStack)) return false;
        if (current.isEmpty()) inventory.setItem(INPUT_SLOT, heldStack.copyWithCount(1));
        else if (current.getCount() < current.getMaxStackSize()) {
            current.grow(1);
            inventory.setChanged();
        } else {
            return false;
        }

        heldStack.shrink(1);
        setChanged();
        return true;
    }

    public boolean extractOutput(Player player) {
        ItemStack output = inventory.removeItemNoUpdate(OUTPUT_SLOT);
        if (output.isEmpty()) return false;
        if (!player.getInventory().add(output)) player.drop(output, false);
        inventory.setChanged();
        return true;
    }

    public void serverTick(ServerLevel level) {
        ItemStack input = inventory.getItem(INPUT_SLOT);
        SmeltingTask task = input.isEmpty() ? null : findTask(level, input);

        if (task == null || storedEnergy < ENERGY_PER_TICK || !canAcceptOutput(task.output())) {
            setWorking(false);
            if (task == null && progress != 0) {
                progress = 0;
                setChanged();
            }
            return;
        }

        storedEnergy -= ENERGY_PER_TICK;
        progress++;
        setWorking(true);
        setChanged();

        if (progress >= task.duration()) {
            input.shrink(1);
            inventory.setItem(OUTPUT_SLOT, merge(inventory.getItem(OUTPUT_SLOT), task.output()));
            progress = 0;
            setChanged();
        }
    }

    private SmeltingTask findTask(ServerLevel level, ItemStack input) {
        var candidate = level.recipeAccess().getRecipeFor(
                RecipeType.SMELTING, new SingleRecipeInput(input), level);
        if (candidate.isEmpty()) return null;

        var recipe = candidate.get().value();
        int duration = Math.max(1, (int) Math.ceil(recipe.cookingTime() / SPEED_MULTIPLIER));
        return new SmeltingTask(recipe.assemble(new SingleRecipeInput(input)), duration);
    }

    private boolean canAcceptOutput(ItemStack result) {
        ItemStack current = inventory.getItem(OUTPUT_SLOT);
        return current.isEmpty()
                || (ItemStack.isSameItemSameComponents(current, result)
                    && current.getCount() + result.getCount() <= current.getMaxStackSize());
    }

    private static ItemStack merge(ItemStack current, ItemStack result) {
        if (current.isEmpty()) return result.copy();
        ItemStack merged = current.copy();
        merged.grow(result.getCount());
        return merged;
    }

    public int getProgress() {
        return progress;
    }

    public SimpleContainer getAutomationInventory() {
        return inventory;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Input", ItemStack.OPTIONAL_CODEC, inventory.getItem(INPUT_SLOT));
        output.store("Output", ItemStack.OPTIONAL_CODEC, inventory.getItem(OUTPUT_SLOT));
        output.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        inventory.setItem(INPUT_SLOT, input.read("Input", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        inventory.setItem(OUTPUT_SLOT, input.read("Output", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        progress = Math.max(0, input.getIntOr("Progress", 0));
    }

    private final class FurnaceInventory extends SimpleContainer implements WorldlyContainer {
        private FurnaceInventory() {
            super(2);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            if (slot != INPUT_SLOT || level == null || !(level instanceof ServerLevel serverLevel)) return false;
            return findTask(serverLevel, stack) != null;
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return side == Direction.DOWN ? OUTPUT_SLOTS : INPUT_SLOTS;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
            return side != Direction.DOWN && canPlaceItem(slot, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return side == Direction.DOWN && slot == OUTPUT_SLOT;
        }

        @Override
        public void setChanged() {
            PoweredFurnaceBlockEntity.this.setChanged();
        }
    }
}
