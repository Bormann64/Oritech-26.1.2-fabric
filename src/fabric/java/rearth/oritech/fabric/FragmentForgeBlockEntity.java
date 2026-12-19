package rearth.oritech.fabric;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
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

public final class FragmentForgeBlockEntity extends FabricPoweredBlockEntity {
    public static final long CAPACITY = 50_000L;
    public static final long MAX_INSERTION_PER_TICK = 2_048L;
    public static final long ENERGY_PER_TICK = 256L;
    private static final int DEFAULT_RECIPE_TIME = 60;

    private static final int INPUT_SLOT = 0;
    private static final int PRIMARY_OUTPUT_SLOT = 1;
    private static final int SECONDARY_OUTPUT_SLOT = 2;
    private static final int[] INPUT_SLOTS = {INPUT_SLOT};
    private static final int[] OUTPUT_SLOTS = {
            PRIMARY_OUTPUT_SLOT, SECONDARY_OUTPUT_SLOT, 3
    };

    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WORKING_ANIMATION = RawAnimation.begin().thenLoop("working");

    private final MachineInventory inventory = new MachineInventory();
    private int progress;
    private String activeRecipe = "";

    public FragmentForgeBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.FRAGMENT_FORGE_TYPE, pos, state, CAPACITY);
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        return super.receiveEnergy(Math.min(maxReceive, MAX_INSERTION_PER_TICK));
    }

    public SimpleContainer getAutomationInventory() {
        return inventory;
    }

    public int getProgress() {
        return progress;
    }

    public int getProgressDuration() {
        if (level instanceof ServerLevel serverLevel) {
            RecipeHolder<FabricOritechRecipe> holder = findRecipe(serverLevel, inventory.getItem(INPUT_SLOT));
            if (holder != null) return holder.value().time();
        }
        return DEFAULT_RECIPE_TIME;
    }

    public boolean insertInput(ItemStack heldStack) {
        if (!canAddInput(heldStack)) return false;

        ItemStack current = inventory.getItem(INPUT_SLOT);
        if (current.isEmpty()) {
            inventory.setItem(INPUT_SLOT, heldStack.copyWithCount(1));
        } else {
            current.grow(1);
            inventory.setChanged();
        }

        heldStack.shrink(1);
        setChanged();
        return true;
    }

    private boolean canAddInput(ItemStack incoming) {
        if (incoming.isEmpty() || !(level instanceof ServerLevel serverLevel)) return false;

        ItemStack current = inventory.getItem(INPUT_SLOT);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, incoming)) return false;
        if (!current.isEmpty() && current.getCount() + incoming.getCount() > current.getMaxStackSize()) {
            return false;
        }

        ItemStack combined = current.isEmpty() ? incoming.copy() : current.copy();
        if (!current.isEmpty()) combined.grow(incoming.getCount());
        return findRecipe(serverLevel, combined) != null;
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

    public void serverTick(ServerLevel serverLevel) {
        RecipeHolder<FabricOritechRecipe> holder = findRecipe(serverLevel, inventory.getItem(INPUT_SLOT));
        if (holder == null || storedEnergy < ENERGY_PER_TICK) {
            setWorking(false);
            if (holder == null && progress != 0) {
                progress = 0;
                activeRecipe = "";
                setChanged();
            }
            return;
        }

        FabricOritechRecipe recipe = holder.value();
        int[] matchedSlots = FabricOritechRecipe.findMatchingInputSlots(
                recipe.itemInputs(), List.of(inventory.getItem(INPUT_SLOT)));
        if (matchedSlots == null || matchedSlots.length == 0) {
            setWorking(false);
            return;
        }

        List<ItemStack> outputs = createOutputs(recipe);
        if (outputs == null || !canFitOutputs(outputs)) {
            setWorking(false);
            return;
        }

        String recipeId = holder.id().toString();
        if (!activeRecipe.equals(recipeId)) {
            activeRecipe = recipeId;
            progress = 0;
        }

        storedEnergy -= ENERGY_PER_TICK;
        progress++;
        setWorking(true);
        setChanged();

        if (progress >= recipe.time()) {
            ItemStack input = inventory.getItem(INPUT_SLOT);
            input.shrink(matchedSlots.length);
            if (input.isEmpty()) inventory.setItem(INPUT_SLOT, ItemStack.EMPTY);

            for (int index = 0; index < outputs.size(); index++) {
                int outputSlot = OUTPUT_SLOTS[index];
                inventory.setItem(outputSlot, merge(inventory.getItem(outputSlot), outputs.get(index)));
            }

            progress = 0;
            activeRecipe = "";
            combineSmallDusts(serverLevel);
            setChanged();
        }
    }

    private RecipeHolder<FabricOritechRecipe> findRecipe(ServerLevel serverLevel, ItemStack input) {
        if (input.isEmpty()) return null;

        FabricOritechRecipeInput recipeInput = new FabricOritechRecipeInput(List.of(input));
        var candidate = serverLevel.recipeAccess().getRecipeFor(
                FabricOritechRecipes.type("fragment_forge"), recipeInput, serverLevel);
        if (candidate.isEmpty()) return null;

        FabricOritechRecipe recipe = candidate.get().value();
        int[] matchedSlots = FabricOritechRecipe.findMatchingInputSlots(recipe.itemInputs(), List.of(input));
        if (matchedSlots == null || matchedSlots.length > input.getCount()) return null;
        return candidate.get();
    }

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

    private boolean canFitOutputs(List<ItemStack> outputs) {
        for (int index = 0; index < outputs.size(); index++) {
            ItemStack current = inventory.getItem(OUTPUT_SLOTS[index]);
            ItemStack result = outputs.get(index);
            if (!current.isEmpty()
                    && (!ItemStack.isSameItemSameComponents(current, result)
                    || current.getCount() + result.getCount() > current.getMaxStackSize())) {
                return false;
            }
        }
        return true;
    }

    /**
     * The original Fragment Forge also combines nine matching small byproducts
     * from its second output slot through the normal 3x3 crafting recipe system.
     */
    private void combineSmallDusts(ServerLevel serverLevel) {
        ItemStack smallDust = inventory.getItem(SECONDARY_OUTPUT_SLOT);
        if (smallDust.isEmpty() || smallDust.getCount() < 9) return;

        List<ItemStack> grid = new ArrayList<>(9);
        for (int index = 0; index < 9; index++) {
            grid.add(smallDust.copyWithCount(1));
        }

        CraftingInput craftingInput = CraftingInput.of(3, 3, grid);
        var recipeCandidate = serverLevel.recipeAccess().getRecipeFor(
                RecipeType.CRAFTING, craftingInput, serverLevel);
        if (recipeCandidate.isEmpty()) return;

        ItemStack crafted = recipeCandidate.get().value().assemble(craftingInput);
        if (crafted.isEmpty() || !canAccept(PRIMARY_OUTPUT_SLOT, crafted)) return;

        smallDust.shrink(9);
        if (smallDust.isEmpty()) inventory.setItem(SECONDARY_OUTPUT_SLOT, ItemStack.EMPTY);
        inventory.setItem(PRIMARY_OUTPUT_SLOT, merge(inventory.getItem(PRIMARY_OUTPUT_SLOT), crafted));
    }

    private boolean canAccept(int slot, ItemStack incoming) {
        ItemStack current = inventory.getItem(slot);
        return current.isEmpty()
                || ItemStack.isSameItemSameComponents(current, incoming)
                && current.getCount() + incoming.getCount() <= current.getMaxStackSize();
    }

    private static ItemStack merge(ItemStack current, ItemStack incoming) {
        if (current.isEmpty()) return incoming.copy();
        ItemStack merged = current.copy();
        merged.grow(incoming.getCount());
        return merged;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Input", ItemStack.OPTIONAL_CODEC, inventory.getItem(INPUT_SLOT));
        for (int slot : OUTPUT_SLOTS) {
            output.store("Output" + slot, ItemStack.OPTIONAL_CODEC, inventory.getItem(slot));
        }
        output.putInt("Progress", progress);
        output.putString("ActiveRecipe", activeRecipe);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        inventory.setItem(INPUT_SLOT, input.read("Input", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        for (int slot : OUTPUT_SLOTS) {
            inventory.setItem(slot, input.read("Output" + slot, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
        progress = Math.max(0, input.getIntOr("Progress", 0));
        activeRecipe = input.getStringOr("ActiveRecipe", "");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<FragmentForgeBlockEntity>(
                "machine", 0,
                state -> state.setAndContinue(isWorking() ? WORKING_ANIMATION : IDLE_ANIMATION)));
    }

    private final class MachineInventory extends SimpleContainer implements WorldlyContainer {
        private MachineInventory() {
            super(4);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot == INPUT_SLOT && canAddInput(stack);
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
            return side == Direction.DOWN
                    && (slot == PRIMARY_OUTPUT_SLOT || slot == SECONDARY_OUTPUT_SLOT || slot == 3);
        }

        @Override
        public void setChanged() {
            FragmentForgeBlockEntity.this.setChanged();
        }
    }
}
