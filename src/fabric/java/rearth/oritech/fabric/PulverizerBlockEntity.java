package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

public final class PulverizerBlockEntity extends FabricPoweredBlockEntity {
    public static final long CAPACITY = 25_000L;
    public static final long ENERGY_PER_TICK = 32L;
    public static final int DEFAULT_RECIPE_TIME = 50;

    private static final int INPUT_SLOT = 0;
    private static final int PRIMARY_OUTPUT_SLOT = 1;
    private static final int SECONDARY_OUTPUT_SLOT = 2;
    private static final int[] INPUT_SLOTS = {INPUT_SLOT};
    private static final int[] OUTPUT_SLOTS = {PRIMARY_OUTPUT_SLOT, SECONDARY_OUTPUT_SLOT};

    private final MachineInventory inventory = new MachineInventory();
    private int progress;
    private int activeRecipeTime = DEFAULT_RECIPE_TIME;
    private String activeRecipeId = "";

    public PulverizerBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.PULVERIZER_TYPE, pos, state, CAPACITY);
    }

    @Override
    protected long getMaxEnergyInsertion() {
        return 256L;
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        // Original Oritech pulverizer insertion rate: 32 * 8 energy per tick.
        return super.receiveEnergy(Math.min(maxReceive, 256L));
    }

    public boolean insertInput(ItemStack heldStack) {
        if (heldStack.isEmpty() || !(level instanceof ServerLevel serverLevel)
                || findRecipe(serverLevel, heldStack) == null) {
            return false;
        }

        ItemStack current = inventory.getItem(INPUT_SLOT);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, heldStack)) return false;

        if (current.isEmpty()) {
            inventory.setItem(INPUT_SLOT, heldStack.copyWithCount(1));
        } else if (current.getCount() < current.getMaxStackSize()) {
            current.grow(1);
            inventory.setChanged();
        } else {
            return false;
        }

        heldStack.shrink(1);
        setChanged();
        return true;
    }

    public boolean extractOutputs(Player player) {
        boolean extracted = false;
        for (int slot : OUTPUT_SLOTS) {
            ItemStack stack = inventory.removeItemNoUpdate(slot);
            if (stack.isEmpty()) continue;
            if (!player.getInventory().add(stack)) player.drop(stack, false);
            extracted = true;
        }
        if (extracted) inventory.setChanged();
        return extracted;
    }

    public void serverTick(ServerLevel level) {
        ItemStack input = inventory.getItem(INPUT_SLOT);
        RecipeHolder<FabricOritechRecipe> holder = input.isEmpty() ? null : findRecipe(level, input);
        if (holder == null || storedEnergy < ENERGY_PER_TICK) {
            setWorking(false);
            if (holder == null && progress != 0) {
                progress = 0;
                activeRecipeId = "";
                activeRecipeTime = DEFAULT_RECIPE_TIME;
                setChanged();
            }
            return;
        }

        FabricOritechRecipe recipe = holder.value();
        List<ItemStack> outputs = createOutputs(recipe);
        if (outputs == null || !canAcceptOutputs(outputs)) {
            setWorking(false);
            return;
        }

        String recipeId = holder.id().toString();
        if (!activeRecipeId.equals(recipeId)) {
            activeRecipeId = recipeId;
            activeRecipeTime = recipe.time();
            progress = 0;
        }

        storedEnergy -= ENERGY_PER_TICK;
        progress++;
        setWorking(true);
        setChanged();

        if (progress >= recipe.time()) {
            int[] matchedSlots = FabricOritechRecipe.findMatchingInputSlots(
                    recipe.itemInputs(),
                    List.of(input)
            );
            if (matchedSlots == null || matchedSlots.length == 0) {
                progress = 0;
                activeRecipeId = "";
                setChanged();
                return;
            }

            // Pulverizer recipes use one input slot. Consume exactly the
            // ingredient count assigned to that slot by the shared matcher.
            int consumed = 0;
            for (int slot : matchedSlots) {
                if (slot == 0) consumed++;
            }
            if (consumed <= 0 || input.getCount() < consumed) {
                progress = 0;
                activeRecipeId = "";
                setChanged();
                return;
            }

            input.shrink(consumed);
            if (input.isEmpty()) inventory.setItem(INPUT_SLOT, ItemStack.EMPTY);

            for (int index = 0; index < outputs.size(); index++) {
                int outputSlot = PRIMARY_OUTPUT_SLOT + index;
                inventory.setItem(outputSlot, merge(inventory.getItem(outputSlot), outputs.get(index)));
            }

            progress = 0;
            activeRecipeId = "";
            setChanged();
        }

        // Match the upstream Pulverizer: nine small dusts can be crafted into
        // their full dust and moved from the secondary output to the primary.
        combineSmallDusts(level);
    }

    private static RecipeHolder<FabricOritechRecipe> findRecipe(ServerLevel level, ItemStack stack) {
        FabricOritechRecipeInput input = new FabricOritechRecipeInput(List.of(stack));
        return level.recipeAccess()
                .getRecipeFor(FabricOritechRecipes.type("pulverizer"), input, level)
                .orElse(null);
    }

    /**
     * Pulverizer's original JSON recipes use one or two itemResults. They map
     * directly to the primary and secondary output slots respectively.
     */
    private static List<ItemStack> createOutputs(FabricOritechRecipe recipe) {
        if (recipe.itemResults().isEmpty() || recipe.itemResults().size() > OUTPUT_SLOTS.length) {
            return null;
        }

        List<ItemStack> outputs = recipe.itemResults().stream()
                .map(template -> template.create())
                .toList();
        if (outputs.stream().anyMatch(ItemStack::isEmpty)) return null;
        return outputs;
    }

    private boolean canAcceptOutputs(List<ItemStack> outputs) {
        for (int index = 0; index < outputs.size(); index++) {
            ItemStack current = inventory.getItem(PRIMARY_OUTPUT_SLOT + index);
            ItemStack result = outputs.get(index);
            if (!current.isEmpty()
                    && (!ItemStack.isSameItemSameComponents(current, result)
                        || current.getCount() + result.getCount() > current.getMaxStackSize())) {
                return false;
            }
        }
        return true;
    }

    private static ItemStack merge(ItemStack current, ItemStack result) {
        if (current.isEmpty()) return result.copy();
        ItemStack merged = current.copy();
        merged.grow(result.getCount());
        return merged;
    }

    private void combineSmallDusts(ServerLevel level) {
        ItemStack smallDust = inventory.getItem(SECONDARY_OUTPUT_SLOT);
        if (smallDust.isEmpty() || smallDust.getCount() < 9) return;

        List<ItemStack> grid = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) {
            grid.add(smallDust.copyWithCount(1));
        }

        CraftingInput craftingInput = CraftingInput.of(3, 3, grid);
        var recipeHolder = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, craftingInput, level);
        if (recipeHolder.isEmpty()) return;

        ItemStack crafted = recipeHolder.get().value().assemble(craftingInput);
        if (crafted.isEmpty() || !canAcceptOutput(inventory.getItem(PRIMARY_OUTPUT_SLOT), crafted)) return;

        smallDust.shrink(9);
        if (smallDust.isEmpty()) inventory.setItem(SECONDARY_OUTPUT_SLOT, ItemStack.EMPTY);
        inventory.setItem(PRIMARY_OUTPUT_SLOT, merge(inventory.getItem(PRIMARY_OUTPUT_SLOT), crafted));
        inventory.setChanged();
    }

    private static boolean canAcceptOutput(ItemStack current, ItemStack result) {
        return current.isEmpty()
                || (ItemStack.isSameItemSameComponents(current, result)
                    && current.getCount() + result.getCount() <= current.getMaxStackSize());
    }

    public int getProgress() {
        return progress;
    }

    public int getRecipeTime() {
        return activeRecipeTime;
    }

    public ItemStack getInput() {
        return inventory.getItem(INPUT_SLOT);
    }

    public ItemStack getPrimaryOutput() {
        return inventory.getItem(PRIMARY_OUTPUT_SLOT);
    }

    public ItemStack getSecondaryOutput() {
        return inventory.getItem(SECONDARY_OUTPUT_SLOT);
    }

    public SimpleContainer getAutomationInventory() {
        return inventory;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Input", ItemStack.OPTIONAL_CODEC, inventory.getItem(INPUT_SLOT));
        output.store("PrimaryOutput", ItemStack.OPTIONAL_CODEC, inventory.getItem(PRIMARY_OUTPUT_SLOT));
        output.store("SecondaryOutput", ItemStack.OPTIONAL_CODEC, inventory.getItem(SECONDARY_OUTPUT_SLOT));
        output.putInt("Progress", progress);
        output.putInt("RecipeTime", activeRecipeTime);
        output.putString("ActiveRecipe", activeRecipeId);
    }

    @Override
    protected void loadAdditional(ValueInput inputData) {
        super.loadAdditional(inputData);
        inventory.setItem(INPUT_SLOT, inputData.read("Input", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        inventory.setItem(PRIMARY_OUTPUT_SLOT, inputData.read("PrimaryOutput", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        inventory.setItem(SECONDARY_OUTPUT_SLOT, inputData.read("SecondaryOutput", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        progress = Math.max(0, inputData.getIntOr("Progress", 0));
        activeRecipeTime = Math.max(1, inputData.getIntOr("RecipeTime", DEFAULT_RECIPE_TIME));
        activeRecipeId = inputData.getStringOr("ActiveRecipe", "");
    }

    private final class MachineInventory extends SimpleContainer implements WorldlyContainer {
        private MachineInventory() {
            super(3);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            if (slot != INPUT_SLOT || stack.isEmpty() || !(level instanceof ServerLevel serverLevel)) {
                return false;
            }
            return findRecipe(serverLevel, stack) != null;
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return side == Direction.DOWN ? OUTPUT_SLOTS : INPUT_SLOTS;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
            return side != Direction.DOWN && slot == INPUT_SLOT && canPlaceItem(slot, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return side == Direction.DOWN
                    && (slot == PRIMARY_OUTPUT_SLOT || slot == SECONDARY_OUTPUT_SLOT);
        }

        @Override
        public void setChanged() {
            PulverizerBlockEntity.this.setChanged();
        }
    }
}
