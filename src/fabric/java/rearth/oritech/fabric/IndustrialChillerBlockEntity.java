package rearth.oritech.fabric;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

public final class IndustrialChillerBlockEntity extends FabricPoweredBlockEntity {
    public static final long CAPACITY = 50_000L;
    public static final long MAX_INSERTION_PER_TICK = 256L;
    public static final long ENERGY_PER_TICK = 32L;
    public static final long FLUID_CAPACITY = 4L * FluidConstants.BUCKET;
    public static final long FLUID_PER_RECIPE = FluidConstants.BUCKET;
    public static final int RECIPE_TIME = 200;

    private static final int OUTPUT_SLOT = 0;
    private static final int[] OUTPUT_SLOTS = {OUTPUT_SLOT};

    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WORKING_ANIMATION = RawAnimation.begin().thenLoop("working");

    private final FabricFluidTank inputTank = new FabricFluidTank(FLUID_CAPACITY, this::setChanged);
    private final Storage<FluidVariant> fluidInputPort = new InsertionOnlyStorage<>() {
        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            return isSupportedFluid(resource) ? inputTank.insert(resource, maxAmount, transaction) : 0;
        }
    };

    private final ChillerInventory inventory = new ChillerInventory();
    private int progress;
    private String activeRecipe = "";

    private record Recipe(String id, FluidVariant input, Item output, int count) {}

    private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);
    private static final FluidVariant LAVA = FluidVariant.of(Fluids.LAVA);
    private static final FluidVariant STEAM = FluidVariant.of(OritechFabricFluids.get("still_steam"));

    private static final List<Recipe> RECIPES = List.of(
            new Recipe("water_to_ice", WATER, net.minecraft.world.item.Items.ICE, 3),
            new Recipe("lava_to_obsidian", LAVA, net.minecraft.world.item.Items.OBSIDIAN, 2),
            new Recipe("steam_to_snow", STEAM, net.minecraft.world.item.Items.SNOW_BLOCK, 3)
    );

    public IndustrialChillerBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.INDUSTRIAL_CHILLER_TYPE, pos, state, CAPACITY);
    }

    private static boolean isSupportedFluid(FluidVariant fluid) {
        return fluid.equals(WATER) || fluid.equals(LAVA) || fluid.equals(STEAM);
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        return super.receiveEnergy(Math.min(maxReceive, MAX_INSERTION_PER_TICK));
    }

    public Storage<FluidVariant> getFluidInputStorage() {
        return fluidInputPort;
    }

    public SimpleContainer getAutomationInventory() {
        return inventory;
    }

    public long getInputFluidAmount() {
        return inputTank.amount;
    }

    public int getProgress() {
        return progress;
    }

    public boolean extractOutput(Player player) {
        ItemStack stack = inventory.removeItemNoUpdate(OUTPUT_SLOT);
        if (stack.isEmpty()) return false;
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        inventory.setChanged();
        return true;
    }

    public void serverTick(ServerLevel level) {
        Recipe recipe = findRecipe();
        if (recipe == null || storedEnergy < ENERGY_PER_TICK || !canAcceptOutput(recipe)) {
            setWorking(false);
            if (recipe == null && progress != 0) {
                progress = 0;
                activeRecipe = "";
                setChanged();
            }
            return;
        }

        if (!activeRecipe.equals(recipe.id())) {
            activeRecipe = recipe.id();
            progress = 0;
        }

        storedEnergy -= ENERGY_PER_TICK;
        progress++;
        setWorking(true);
        setChanged();

        if (progress >= RECIPE_TIME) {
            completeRecipe(recipe);
            progress = 0;
            activeRecipe = "";
            setChanged();
        }
    }

    private Recipe findRecipe() {
        if (inputTank.isResourceBlank() || inputTank.amount < FLUID_PER_RECIPE) return null;
        for (Recipe recipe : RECIPES) {
            if (recipe.input().equals(inputTank.variant)) return recipe;
        }
        return null;
    }

    private boolean canAcceptOutput(Recipe recipe) {
        ItemStack current = inventory.getItem(OUTPUT_SLOT);
        return current.isEmpty()
                || current.getItem() == recipe.output()
                && current.getCount() + recipe.count() <= current.getMaxStackSize();
    }

    private void completeRecipe(Recipe recipe) {
        try (Transaction transaction = Transaction.openOuter()) {
            long extracted = inputTank.extract(recipe.input(), FLUID_PER_RECIPE, transaction);
            if (extracted != FLUID_PER_RECIPE) return;
            transaction.commit();
        }

        ItemStack current = inventory.getItem(OUTPUT_SLOT);
        if (current.isEmpty()) inventory.setItem(OUTPUT_SLOT, new ItemStack(recipe.output(), recipe.count()));
        else current.grow(recipe.count());
        inventory.setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        inputTank.write(output, "InputFluid");
        output.store("Output", ItemStack.OPTIONAL_CODEC, inventory.getItem(OUTPUT_SLOT));
        output.putInt("Progress", progress);
        output.putString("ActiveRecipe", activeRecipe);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        inputTank.read(input, "InputFluid");
        inventory.setItem(OUTPUT_SLOT, input.read("Output", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        progress = Math.max(0, input.getIntOr("Progress", 0));
        activeRecipe = input.getStringOr("ActiveRecipe", "");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<IndustrialChillerBlockEntity>(
                "machine", 0,
                state -> state.setAndContinue(isWorking() ? WORKING_ANIMATION : IDLE_ANIMATION)));
    }

    private final class ChillerInventory extends SimpleContainer implements WorldlyContainer {
        private ChillerInventory() {
            super(1);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return false;
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return OUTPUT_SLOTS;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
            return false;
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return slot == OUTPUT_SLOT;
        }

        @Override
        public void setChanged() {
            IndustrialChillerBlockEntity.this.setChanged();
        }
    }
}
