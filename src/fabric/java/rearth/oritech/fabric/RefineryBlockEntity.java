package rearth.oritech.fabric;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ExtractionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class RefineryBlockEntity extends FabricPoweredBlockEntity {
    public static final long CAPACITY = 50_000L;
    public static final long MAX_INSERTION_PER_TICK = 512L;
    public static final long ENERGY_PER_TICK = 64L;
    public static final long TANK_CAPACITY = 8L * FluidConstants.BUCKET;

    private static final int INPUT_SLOT = 0;
    private static final int OUTPUT_SLOT = 1;
    private static final int[] INPUT_SLOTS = {INPUT_SLOT};
    private static final int[] OUTPUT_SLOTS = {OUTPUT_SLOT};

    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WORKING_ANIMATION = RawAnimation.begin().thenLoop("working");

    private final FabricFluidTank inputTank = new FabricFluidTank(TANK_CAPACITY, this::setChanged) {
        @Override
        protected boolean canInsert(FluidVariant variant) {
            return RECIPES.stream().anyMatch(recipe -> recipe.inputFluid().equals(variant));
        }
    };
    private final FabricFluidTank outputTank = new FabricFluidTank(TANK_CAPACITY, this::setChanged);

    private final Storage<FluidVariant> inputPort = new InsertionOnlyStorage<>() {
        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            return inputTank.insert(resource, maxAmount, transaction);
        }
    };
    private final Storage<FluidVariant> outputPort = new ExtractionOnlyStorage<>() {
        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            return outputTank.extract(resource, maxAmount, transaction);
        }

        @Override
        public Iterator<StorageView<FluidVariant>> iterator() {
            return outputTank.iterator();
        }
    };
    private final Storage<FluidVariant> combinedFluidPort =
            new CombinedStorage<>(List.of(inputPort, outputPort));

    private final RefineryInventory inventory = new RefineryInventory();
    private int progress;
    private String activeRecipe = "";

    private record Recipe(
            String id,
            FluidVariant inputFluid,
            long inputAmount,
            @Nullable String itemInput,
            @Nullable TagKey<Item> itemInputTag,
            @Nullable FluidVariant outputFluid,
            long outputAmount,
            @Nullable String itemOutput,
            int itemOutputCount,
            int duration
    ) {
        boolean matchesItem(ItemStack stack) {
            if (itemInput == null && itemInputTag == null) return stack.isEmpty();
            if (stack.isEmpty()) return false;
            if (itemInputTag != null) return stack.is(itemInputTag);
            return stack.getItem() == item(itemInput);
        }

        boolean requiresItem() {
            return itemInput != null || itemInputTag != null;
        }
    }

    private static FluidVariant fluid(String path) {
        String id = path.contains(":") ? path : "oritech:" + path;
        int separator = id.indexOf(':');
        Identifier identifier = Identifier.fromNamespaceAndPath(
                id.substring(0, separator), id.substring(separator + 1));
        return FluidVariant.of(net.minecraft.core.registries.BuiltInRegistries.FLUID.getValue(identifier));
    }

    private static long mb(long amount) {
        return amount * FluidConstants.BUCKET / 1000L;
    }

    private static Item item(String itemId) {
        String id = itemId.contains(":") ? itemId : "oritech:" + itemId;
        int separator = id.indexOf(':');
        Identifier identifier = Identifier.fromNamespaceAndPath(id.substring(0, separator), id.substring(separator + 1));
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(identifier);
    }

    private static TagKey<Item> itemTag(String namespace, String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(namespace, path));
    }

    private static Recipe fluidRecipe(String id, String in, long inAmount,
                                      String out, long outAmount, int duration) {
        return new Recipe(id, fluid(in), mb(inAmount), null, null,
                fluid(out), mb(outAmount), null, 0, duration);
    }

    private static Recipe catalystRecipe(String id, String in, long inAmount,
                                         String catalyst, String out, long outAmount, int duration) {
        return new Recipe(id, fluid(in), mb(inAmount), catalyst, null,
                fluid(out), mb(outAmount), null, 0, duration);
    }

    private static Recipe sandRecipe(String id, String in, long inAmount,
                                     String out, long outAmount, String itemOut,
                                     int itemCount, int duration) {
        return new Recipe(id, fluid(in), mb(inAmount), "minecraft:sand", null,
                out == null ? null : fluid(out), mb(outAmount), itemOut, itemCount, duration);
    }

    private static Recipe itemTagRecipe(String id, String in, long inAmount,
                                        String tagPath, String out, long outAmount,
                                        String itemOut, int itemCount, int duration) {
        return new Recipe(id, fluid(in), mb(inAmount), null, itemTag("c", tagPath),
                out == null ? null : fluid(out), mb(outAmount), itemOut, itemCount, duration);
    }

    private static final List<Recipe> RECIPES = List.of(
            // Original refinery recipes, using the base machine output rule:
            // without chamber modules, the first fluid output is doubled.
            fluidRecipe("oil_base", "still_oil", 1000, "still_heavy_oil", 1000, 50),
            catalystRecipe("oil_alt", "still_oil", 1000, "clay_catalyst_beads", "still_diesel", 1000, 80),
            sandRecipe("heavy_oil", "still_heavy_oil", 1000, "still_diesel", 2000, null, 0, 50),
            catalystRecipe("biodiesel", "still_biofuel", 1000, "clay_catalyst_beads", "still_diesel", 1000, 50),

            new Recipe("carbon_sheet", fluid("still_naphtha"), mb(500),
                    "carbon_fibre_strands", null, null, 0, "reinforced_carbon_sheet", 1, 150),
            sandRecipe("silicon_washing", "still_silicon_wash", 1000, null, 0, "silicon", 4, 100),
            catalystRecipe("quartz", "still_mineral_slurry", 250, "clay_catalyst_beads", null, 0, 100),

            itemTagRecipe("sheol_iron", "still_sheol_fire", 250, "raw_materials/iron",
                    "minecraft:lava", 200, "iron_clump", 2, 50),
            itemTagRecipe("sheol_copper", "still_sheol_fire", 250, "raw_materials/copper",
                    "minecraft:lava", 200, "copper_clump", 2, 50),
            itemTagRecipe("sheol_gold", "still_sheol_fire", 250, "raw_materials/gold",
                    "minecraft:lava", 200, "gold_clump", 2, 50),
            itemTagRecipe("sheol_nickel", "still_sheol_fire", 250, "raw_materials/nickel",
                    "minecraft:lava", 200, "nickel_clump", 2, 50),
            itemTagRecipe("sheol_platinum", "still_sheol_fire", 250, "raw_materials/platinum",
                    "minecraft:lava", 200, "platinum_clump", 2, 75)
    );

    public RefineryBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.REFINERY_TYPE, pos, state, CAPACITY);
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        return super.receiveEnergy(Math.min(maxReceive, MAX_INSERTION_PER_TICK));
    }

    public SimpleContainer getAutomationInventory() {
        return inventory;
    }

    public Storage<FluidVariant> getFluidStorage(@Nullable Direction side) {
        if (side == Direction.UP) return inputPort;
        if (side == Direction.DOWN) return outputPort;
        return combinedFluidPort;
    }

    public long getInputFluidAmount() {
        return inputTank.amount;
    }

    public long getOutputFluidAmount() {
        return outputTank.amount;
    }

    public String getInputFluidName() {
        return inputTank.variant.isBlank() ? "empty" : inputTank.variant.getFluid().getFluidType().toString();
    }

    public int getProgress() {
        return progress;
    }

    public int getProgressDuration() {
        Recipe recipe = findRecipe();
        return recipe == null ? 50 : recipe.duration();
    }

    public boolean insertInput(ItemStack stack) {
        if (stack.isEmpty() || !matchesAnyItemInput(stack)) return false;
        ItemStack current = inventory.getItem(INPUT_SLOT);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, stack)) return false;
        if (current.isEmpty()) inventory.setItem(INPUT_SLOT, stack.copyWithCount(1));
        else if (current.getCount() < current.getMaxStackSize()) {
            current.grow(1);
            inventory.setChanged();
        } else {
            return false;
        }
        stack.shrink(1);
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
        Recipe recipe = findRecipe();
        if (recipe == null || storedEnergy < ENERGY_PER_TICK || !canAcceptOutputs(recipe)) {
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

        if (progress >= recipe.duration()) {
            completeRecipe(recipe);
            progress = 0;
            activeRecipe = "";
            setChanged();
        }
    }

    private Recipe findRecipe() {
        if (inputTank.isResourceBlank() || inputTank.amount <= 0) return null;
        ItemStack inputItem = inventory.getItem(INPUT_SLOT);
        for (Recipe recipe : RECIPES) {
            if (!recipe.inputFluid().equals(inputTank.variant)
                    || inputTank.amount < recipe.inputAmount()
                    || !recipe.matchesItem(inputItem)) {
                continue;
            }
            return recipe;
        }
        return null;
    }

    private boolean matchesAnyItemInput(ItemStack stack) {
        return RECIPES.stream().anyMatch(recipe -> recipe.requiresItem() && recipe.matchesItem(stack));
    }

    private boolean canAcceptOutputs(Recipe recipe) {
        if (recipe.outputFluid() != null) {
            try (Transaction transaction = Transaction.openOuter()) {
                if (outputTank.insert(recipe.outputFluid(), recipe.outputAmount(), transaction) != recipe.outputAmount()) {
                    return false;
                }
            }
        }

        if (recipe.itemOutput() == null) return true;
        Item outputItem = item(recipe.itemOutput());
        if (outputItem == null || outputItem == net.minecraft.world.item.Items.AIR) return false;
        ItemStack current = inventory.getItem(OUTPUT_SLOT);
        return current.isEmpty()
                || ItemStack.isSameItemSameComponents(current, new ItemStack(outputItem))
                && current.getCount() + recipe.itemOutputCount() <= current.getMaxStackSize();
    }

    private void completeRecipe(Recipe recipe) {
        try (Transaction transaction = Transaction.openOuter()) {
            long extracted = inputTank.extract(recipe.inputFluid(), recipe.inputAmount(), transaction);
            if (extracted != recipe.inputAmount()) return;

            if (recipe.outputFluid() != null) {
                long inserted = outputTank.insert(recipe.outputFluid(), recipe.outputAmount(), transaction);
                if (inserted != recipe.outputAmount()) return;
            }

            transaction.commit();
        }

        if (recipe.requiresItem()) {
            ItemStack input = inventory.getItem(INPUT_SLOT);
            input.shrink(1);
            if (input.isEmpty()) inventory.setItem(INPUT_SLOT, ItemStack.EMPTY);
        }

        if (recipe.itemOutput() != null) {
            Item outputItem = item(recipe.itemOutput());
            ItemStack produced = new ItemStack(outputItem, recipe.itemOutputCount());
            ItemStack current = inventory.getItem(OUTPUT_SLOT);
            if (current.isEmpty()) inventory.setItem(OUTPUT_SLOT, produced);
            else {
                current.grow(recipe.itemOutputCount());
                inventory.setChanged();
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        inputTank.write(output, "InputFluid");
        outputTank.write(output, "OutputFluid");
        output.store("InputItem", ItemStack.OPTIONAL_CODEC, inventory.getItem(INPUT_SLOT));
        output.store("OutputItem", ItemStack.OPTIONAL_CODEC, inventory.getItem(OUTPUT_SLOT));
        output.putInt("Progress", progress);
        output.putString("ActiveRecipe", activeRecipe);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        inputTank.read(input, "InputFluid");
        outputTank.read(input, "OutputFluid");
        inventory.setItem(INPUT_SLOT, input.read("InputItem", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        inventory.setItem(OUTPUT_SLOT, input.read("OutputItem", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        progress = Math.max(0, input.getIntOr("Progress", 0));
        activeRecipe = input.getStringOr("ActiveRecipe", "");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<RefineryBlockEntity>(
                "machine", 0,
                state -> state.setAndContinue(isWorking() ? WORKING_ANIMATION : IDLE_ANIMATION)));
    }

    private final class RefineryInventory extends SimpleContainer implements WorldlyContainer {
        private RefineryInventory() {
            super(2);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot == INPUT_SLOT && matchesAnyItemInput(stack);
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
            RefineryBlockEntity.this.setChanged();
        }
    }
}
