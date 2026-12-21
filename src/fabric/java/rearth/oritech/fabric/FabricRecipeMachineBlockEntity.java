package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

public abstract class FabricRecipeMachineBlockEntity extends FabricPoweredBlockEntity {
    public static final long CAPACITY = 50_000L;
    public static final long MAX_INSERTION_PER_TICK = 1_024L;
    public static final int ENERGY_PER_TICK = 128;

    public enum MachineKind {
        FOUNDRY(2, "foundry"),
        ASSEMBLER(4, "assembler");

        private final int inputSlots;
        private final String recipeTypeId;

        MachineKind(int inputSlots, String recipeTypeId) {
            this.inputSlots = inputSlots;
            this.recipeTypeId = recipeTypeId;
        }

        public RecipeType<FabricOritechRecipe> recipeType() {
            return FabricOritechRecipes.type(recipeTypeId);
        }
    }

    private record RecipeMatch(FabricOritechRecipe recipe, int[] consumedBySlot) {}

    private final MachineKind machineKind;
    private final int outputSlot;
    private final MachineInventory inventory;
    private int progress;
    private String activeRecipeId = "";

    protected FabricRecipeMachineBlockEntity(
            BlockEntityType<?> type,
            BlockPos pos,
            BlockState state,
            MachineKind kind
    ) {
        super(type, pos, state, CAPACITY);
        this.machineKind = kind;
        this.outputSlot = kind.inputSlots;
        this.inventory = new MachineInventory(kind.inputSlots + 1);
    }

    @Override
    protected long getMaxEnergyInsertion() {
        return MAX_INSERTION_PER_TICK;
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        return super.receiveEnergy(Math.min(maxReceive, MAX_INSERTION_PER_TICK));
    }

    protected boolean canOperate() {
        return true;
    }

    public int getProgress() {
        return progress;
    }

    public SimpleContainer getAutomationInventory() {
        return inventory;
    }

    public boolean insertInput(ServerLevel level, ItemStack heldStack) {
        if (!canOperate() || heldStack.isEmpty()) return false;

        for (int slot = 0; slot < machineKind.inputSlots; slot++) {
            ItemStack existing = inventory.getItem(slot);
            if (!existing.isEmpty()
                    && ItemStack.isSameItemSameComponents(existing, heldStack)
                    && existing.getCount() < existing.getMaxStackSize()) {
                existing.grow(1);
                heldStack.shrink(1);
                inventory.setChanged();
                return true;
            }
        }

        for (int slot = 0; slot < machineKind.inputSlots; slot++) {
            if (inventory.getItem(slot).isEmpty()) {
                inventory.setItem(slot, heldStack.copyWithCount(1));
                heldStack.shrink(1);
                inventory.setChanged();
                return true;
            }
        }
        return false;
    }

    public boolean extractOutput(Player player) {
        ItemStack output = inventory.removeItemNoUpdate(outputSlot);
        if (output.isEmpty()) return false;
        if (!player.getInventory().add(output)) player.drop(output, false);
        inventory.setChanged();
        return true;
    }

    public boolean extractInputs(Player player) {
        boolean moved = false;
        for (int slot = 0; slot < machineKind.inputSlots; slot++) {
            ItemStack input = inventory.removeItemNoUpdate(slot);
            if (input.isEmpty()) continue;
            if (!player.getInventory().add(input)) player.drop(input, false);
            moved = true;
        }
        if (moved) {
            progress = 0;
            activeRecipeId = "";
            inventory.setChanged();
        }
        return moved;
    }

    public void serverTick(ServerLevel level) {
        if (!canOperate()) {
            if (progress != 0) {
                progress = 0;
                activeRecipeId = "";
                setChanged();
            }
            setWorking(false);
            return;
        }
        RecipeMatch match = findRecipe(level);
        if (match == null || storedEnergy < ENERGY_PER_TICK) {
            setWorking(false);
            if (match == null && progress != 0) {
                progress = 0;
                activeRecipeId = "";
                setChanged();
            }
            return;
        }

        ItemStack result = createOutput(match.recipe());
        if (result.isEmpty() || !canAcceptOutput(result)) {
            setWorking(false);
            return;
        }

        String recipeKey = match.recipe().toString();
        if (!activeRecipeId.equals(recipeKey)) {
            activeRecipeId = recipeKey;
            progress = 0;
        }

        storedEnergy -= ENERGY_PER_TICK;
        progress++;
        setWorking(true);
        setChanged();

        if (progress >= match.recipe().time()) {
            for (int slot = 0; slot < machineKind.inputSlots; slot++) {
                int amount = match.consumedBySlot()[slot];
                if (amount <= 0) continue;

                ItemStack stack = inventory.getItem(slot);
                stack.shrink(amount);
                if (stack.isEmpty()) inventory.setItem(slot, ItemStack.EMPTY);
            }

            inventory.setItem(outputSlot, merge(inventory.getItem(outputSlot), result));
            progress = 0;
            activeRecipeId = "";
            setChanged();
        }
    }

    private RecipeMatch findRecipe(ServerLevel level) {
        List<ItemStack> stacks = new ArrayList<>(machineKind.inputSlots);
        for (int slot = 0; slot < machineKind.inputSlots; slot++) {
            stacks.add(inventory.getItem(slot));
        }

        FabricOritechRecipeInput input = new FabricOritechRecipeInput(stacks);
        var holder = level.recipeAccess().getRecipeFor(machineKind.recipeType(), input, level);
        if (holder.isEmpty()) return null;

        FabricOritechRecipe recipe = holder.get().value();
        int[] matchedSlots = FabricOritechRecipe.findMatchingInputSlots(recipe.itemInputs(), stacks);
        if (matchedSlots == null) return null;

        int[] consumedBySlot = new int[machineKind.inputSlots];
        for (int slot : matchedSlots) {
            consumedBySlot[slot]++;
        }

        return new RecipeMatch(recipe, consumedBySlot);
    }

    /**
     * Foundry and Assembler expose one output slot in the upstream machine
     * layouts. Preserve every result when a recipe has multiple entries for
     * the same item; reject unsupported mixed outputs rather than discarding
     * secondary results.
     */
    private static ItemStack createOutput(FabricOritechRecipe recipe) {
        if (recipe.itemResults().isEmpty()) return ItemStack.EMPTY;

        ItemStack combined = recipe.itemResults().getFirst().create();
        if (combined.isEmpty()) return ItemStack.EMPTY;

        for (int index = 1; index < recipe.itemResults().size(); index++) {
            ItemStack next = recipe.itemResults().get(index).create();
            if (next.isEmpty() || !ItemStack.isSameItemSameComponents(combined, next)
                    || combined.getCount() + next.getCount() > combined.getMaxStackSize()) {
                return ItemStack.EMPTY;
            }
            combined.grow(next.getCount());
        }
        return combined;
    }

    private boolean canAcceptOutput(ItemStack result) {
        ItemStack current = inventory.getItem(outputSlot);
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

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (int slot = 0; slot < machineKind.inputSlots; slot++) {
            output.store("Input" + slot, ItemStack.OPTIONAL_CODEC, inventory.getItem(slot));
        }
        output.store("Output", ItemStack.OPTIONAL_CODEC, inventory.getItem(outputSlot));
        output.putInt("Progress", progress);
        output.putString("ActiveRecipe", activeRecipeId);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (int slot = 0; slot < machineKind.inputSlots; slot++) {
            inventory.setItem(slot, input.read("Input" + slot, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
        inventory.setItem(outputSlot, input.read("Output", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        progress = Math.max(0, input.getIntOr("Progress", 0));
        activeRecipeId = input.getStringOr("ActiveRecipe", "");
    }

    private final class MachineInventory extends SimpleContainer implements WorldlyContainer {
        private final int[] inputSlots;

        private MachineInventory(int size) {
            super(size);
            this.inputSlots = new int[machineKind.inputSlots];
            for (int i = 0; i < inputSlots.length; i++) inputSlots[i] = i;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return canOperate() && slot >= 0 && slot < machineKind.inputSlots && !stack.isEmpty();
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return side == Direction.DOWN ? new int[]{outputSlot} : inputSlots;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
            return side != Direction.DOWN && canPlaceItem(slot, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return side == Direction.DOWN && slot == outputSlot;
        }

        @Override
        public void setChanged() {
            FabricRecipeMachineBlockEntity.this.setChanged();
        }
    }
}
