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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.List;

public final class RefineryBlockEntity extends FabricPoweredBlockEntity {
    public static final long CAPACITY = 50_000L;
    public static final long MAX_INSERTION_PER_TICK = 512L;
    public static final long ENERGY_PER_TICK = 64L;
    public static final long TANK_CAPACITY = 8L * FluidConstants.BUCKET;
    public static final long MODULE_TANK_CAPACITY = 4L * FluidConstants.BUCKET;

    private static final int INPUT_SLOT = 0;
    private static final int OUTPUT_SLOT = 1;
    private static final int[] INPUT_SLOTS = {INPUT_SLOT};
    private static final int[] OUTPUT_SLOTS = {OUTPUT_SLOT};

    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WORKING_ANIMATION = RawAnimation.begin().thenLoop("working");

    private final FabricFluidTank inputTank = new FabricFluidTank(TANK_CAPACITY, this::setChanged);
    private final FabricFluidTank outputTank = new FabricFluidTank(TANK_CAPACITY, this::setChanged);
    private final FabricFluidTank nodeA = new FabricFluidTank(MODULE_TANK_CAPACITY, this::setChanged);
    private final FabricFluidTank nodeB = new FabricFluidTank(MODULE_TANK_CAPACITY, this::setChanged);
    private int moduleCount;

    private final Storage<FluidVariant> inputPort = new InsertionOnlyStorage<>() {
        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            boolean accepted = RECIPES.stream().anyMatch(recipe -> recipe.inputFluid().equals(resource));
            return accepted ? inputTank.insert(resource, maxAmount, transaction) : 0;
        }
    };
    private final Storage<FluidVariant> outputPort = extractionPort(outputTank);
    private final Storage<FluidVariant> nodeAPort = extractionPort(nodeA);
    private final Storage<FluidVariant> nodeBPort = extractionPort(nodeB);
    private final Storage<FluidVariant> combinedFluidPort =
            new CombinedStorage<>(List.of(inputPort, outputPort));

    private final RefineryInventory inventory = new RefineryInventory();
    private int progress;
    private String activeRecipe = "";

    private record FluidOutput(FluidVariant variant, long amount) {
        FluidOutput multiplied(long multiplier) {
            return new FluidOutput(variant, amount * multiplier);
        }
    }

    private record Recipe(
            String id,
            FluidVariant inputFluid,
            long inputAmount,
            @Nullable String itemInput,
            @Nullable TagKey<Item> itemInputTag,
            List<FluidOutput> fluidOutputs,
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

    private static Storage<FluidVariant> extractionPort(FabricFluidTank tank) {
        return new ExtractionOnlyStorage<>() {
            @Override
            public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
                return tank.extract(resource, maxAmount, transaction);
            }

            @Override
            public Iterator<StorageView<FluidVariant>> iterator() {
                return tank.iterator();
            }
        };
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

    private static FluidOutput fluidOutput(String fluidId, long amountMb) {
        return new FluidOutput(fluid(fluidId), mb(amountMb));
    }

    private static Recipe fluidRecipe(String id, String in, long inAmount, int duration,
                                      FluidOutput... fluidOutputs) {
        return new Recipe(id, fluid(in), mb(inAmount), null, null,
                List.of(fluidOutputs), null, 0, duration);
    }

    private static Recipe catalystRecipe(String id, String in, long inAmount,
                                         String catalyst, int duration, FluidOutput... fluidOutputs) {
        return new Recipe(id, fluid(in), mb(inAmount), catalyst, null,
                List.of(fluidOutputs), null, 0, duration);
    }

    private static Recipe sandRecipe(String id, String in, long inAmount,
                                     String itemOut, int itemCount, int duration,
                                     FluidOutput... fluidOutputs) {
        return new Recipe(id, fluid(in), mb(inAmount), "minecraft:sand", null,
                List.of(fluidOutputs), itemOut, itemCount, duration);
    }

    private static Recipe itemTagRecipe(String id, String in, long inAmount,
                                        String tagPath, String fluidOut, long fluidAmount,
                                        String itemOut, int itemCount, int duration) {
        List<FluidOutput> outputs = fluidOut == null ? List.of() : List.of(fluidOutput(fluidOut, fluidAmount));
        return new Recipe(id, fluid(in), mb(inAmount), null, itemTag("c", tagPath),
                outputs, itemOut, itemCount, duration);
    }

    private static final List<Recipe> RECIPES = List.of(
            // Original refinery recipe yields. Chamber modules unlock secondary and tertiary outputs.
            fluidRecipe("oil_base", "still_oil", 1000, 50,
                    fluidOutput("still_heavy_oil", 500),
                    fluidOutput("still_naphtha", 250),
                    fluidOutput("still_sulfuric_acid", 250)),
            catalystRecipe("oil_alt", "still_oil", 1000, "clay_catalyst_beads", 80,
                    fluidOutput("still_diesel", 500),
                    fluidOutput("still_naphtha", 500),
                    fluidOutput("still_sulfuric_acid", 500)),
            sandRecipe("heavy_oil", "still_heavy_oil", 1000, null, 0, 50,
                    fluidOutput("still_diesel", 1000),
                    fluidOutput("still_naphtha", 250),
                    fluidOutput("still_sulfuric_acid", 250)),
            catalystRecipe("biodiesel", "still_biofuel", 1000, "clay_catalyst_beads", 50,
                    fluidOutput("still_diesel", 500),
                    fluidOutput("still_naphtha", 200)),
            fluidRecipe("lava", "minecraft:lava", 1000, 50,
                    fluidOutput("still_steam", 4000),
                    fluidOutput("still_sulfuric_acid", 100),
                    fluidOutput("still_sheol_fire", 200)),
            catalystRecipe("lava_alt", "minecraft:lava", 1000, "enderic_compound", 80,
                    fluidOutput("still_sulfuric_acid", 1000),
                    fluidOutput("still_sheol_fire", 250),
                    fluidOutput("still_strange_matter", 100)),

            new Recipe("carbon_sheet", fluid("still_naphtha"), mb(500),
                    "carbon_fibre_strands", null, List.of(), "reinforced_carbon_sheet", 1, 150),
            sandRecipe("silicon_washing", "still_silicon_wash", 1000, "silicon", 4, 100),
            new Recipe("quartz", fluid("still_mineral_slurry"), mb(250),
                    "clay_catalyst_beads", null, List.of(), "minecraft:quartz", 1, 100),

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

    public Storage<FluidVariant> getFluidStorageForModule(BlockPos modulePos) {
        int yDistance = modulePos.getY() - worldPosition.getY();
        if (yDistance == 2) return nodeAPort;
        if (yDistance == 3) return nodeBPort;
        return null;
    }

    public long getModuleFluidAmount(BlockPos modulePos) {
        int yDistance = modulePos.getY() - worldPosition.getY();
        if (yDistance == 2) return nodeA.amount;
        if (yDistance == 3) return nodeB.amount;
        return 0;
    }

    public String getModuleFluidName(BlockPos modulePos) {
        int yDistance = modulePos.getY() - worldPosition.getY();
        FabricFluidTank tank = yDistance == 2 ? nodeA : yDistance == 3 ? nodeB : null;
        if (tank == null) return "disconnected";
        return tank.variant.isBlank() ? "empty" : tank.variant.toString();
    }

    public long getInputFluidAmount() {
        return inputTank.amount;
    }

    public long getOutputFluidAmount() {
        return outputTank.amount;
    }

    public String getInputFluidName() {
        return inputTank.variant.isBlank() ? "empty" : inputTank.variant.toString();
    }

    public int getModuleCount() {
        return moduleCount;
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
        if (level.getGameTime() % 25 == 0) refreshModules(level);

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

    private void refreshModules(ServerLevel level) {
        int count = 0;
        for (int y = 2; y <= 3; y++) {
            BlockEntity candidate = level.getBlockEntity(worldPosition.above(y));
            if (!(candidate instanceof RefineryChamberModuleBlockEntity module) || !module.isAssembled()) break;
            count++;
        }
        if (count != moduleCount) {
            moduleCount = count;
            setChanged();
        }
    }

    private List<FluidOutput> calculateOutputFluids(Recipe recipe) {
        List<FluidOutput> outputs = recipe.fluidOutputs();
        if (outputs.isEmpty()) return List.of();
        if (outputs.size() == 1) return outputs;

        return switch (moduleCount) {
            case 0 -> List.of(outputs.getFirst().multiplied(2));
            case 1 -> List.of(outputs.getFirst(), outputs.get(1).multiplied(2));
            default -> outputs;
        };
    }

    private FabricFluidTank outputTank(int index) {
        return switch (index) {
            case 0 -> outputTank;
            case 1 -> nodeA;
            case 2 -> nodeB;
            default -> throw new IllegalArgumentException("Refinery supports at most three fluid outputs");
        };
    }

    private boolean findAndCheckFluidOutputs(Recipe recipe) {
        List<FluidOutput> outputs = calculateOutputFluids(recipe);
        if (outputs.size() > moduleCount + 1) return false;

        try (Transaction transaction = Transaction.openOuter()) {
            for (int i = 0; i < outputs.size(); i++) {
                FluidOutput output = outputs.get(i);
                if (outputTank(i).insert(output.variant(), output.amount(), transaction) != output.amount()) {
                    return false;
                }
            }
        }
        return true;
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
        if (!findAndCheckFluidOutputs(recipe)) return false;

        if (recipe.itemOutput() == null) return true;
        Item outputItem = item(recipe.itemOutput());
        if (outputItem == null || outputItem == net.minecraft.world.item.Items.AIR) return false;
        int multiplier = recipe.fluidOutputs().size() > 1 && moduleCount == 0 ? 2 : 1;
        ItemStack current = inventory.getItem(OUTPUT_SLOT);
        return current.isEmpty()
                || ItemStack.isSameItemSameComponents(current, new ItemStack(outputItem))
                && current.getCount() + recipe.itemOutputCount() * multiplier <= current.getMaxStackSize();
    }

    private void completeRecipe(Recipe recipe) {
        List<FluidOutput> outputs = calculateOutputFluids(recipe);
        int itemMultiplier = recipe.fluidOutputs().size() > 1 && moduleCount == 0 ? 2 : 1;

        try (Transaction transaction = Transaction.openOuter()) {
            long extracted = inputTank.extract(recipe.inputFluid(), recipe.inputAmount(), transaction);
            if (extracted != recipe.inputAmount()) return;

            for (int i = 0; i < outputs.size(); i++) {
                FluidOutput output = outputs.get(i);
                long inserted = outputTank(i).insert(output.variant(), output.amount(), transaction);
                if (inserted != output.amount()) return;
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
            ItemStack produced = new ItemStack(outputItem, recipe.itemOutputCount() * itemMultiplier);
            ItemStack current = inventory.getItem(OUTPUT_SLOT);
            if (current.isEmpty()) inventory.setItem(OUTPUT_SLOT, produced);
            else {
                current.grow(produced.getCount());
                inventory.setChanged();
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        inputTank.write(output, "InputFluid");
        outputTank.write(output, "OutputFluid");
        nodeA.write(output, "ModuleFluidA");
        nodeB.write(output, "ModuleFluidB");
        output.store("InputItem", ItemStack.OPTIONAL_CODEC, inventory.getItem(INPUT_SLOT));
        output.store("OutputItem", ItemStack.OPTIONAL_CODEC, inventory.getItem(OUTPUT_SLOT));
        output.putInt("Progress", progress);
        output.putString("ActiveRecipe", activeRecipe);
        output.putInt("ModuleCount", moduleCount);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        inputTank.read(input, "InputFluid");
        outputTank.read(input, "OutputFluid");
        nodeA.read(input, "ModuleFluidA");
        nodeB.read(input, "ModuleFluidB");
        inventory.setItem(INPUT_SLOT, input.read("InputItem", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        inventory.setItem(OUTPUT_SLOT, input.read("OutputItem", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        progress = Math.max(0, input.getIntOr("Progress", 0));
        activeRecipe = input.getStringOr("ActiveRecipe", "");
        moduleCount = Math.max(0, Math.min(2, input.getIntOr("ModuleCount", 0)));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<RefineryBlockEntity>(
                "machine", 0,
                state -> state.setAndContinue(isWorking() ? WORKING_ANIMATION : IDLE_ANIMATION)));
    }

    private final class RefineryInventory extends SimpleContainer implements WorldlyContainer {
        private RefineryInventory() { super(2); }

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
