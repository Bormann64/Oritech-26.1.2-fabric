package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

public final class RefineryBlockEntity extends FabricPoweredBlockEntity {
    public static final long CAPACITY = 100_000L;
    public static final long MAX_INSERTION_PER_TICK = 2_048L;
    public static final long ENERGY_PER_TICK = 256L;

    private static final long BUCKET_DROPLETS = 81_000L;
    private static final int INPUT_SLOT = 0;
    private static final int OUTPUT_SLOT = 1;
    private static final int[] INPUT_SLOTS = {INPUT_SLOT};
    private static final int[] OUTPUT_SLOTS = {OUTPUT_SLOT};

    private static final List<Vec3i> CORE_POSITIONS = List.of(
            new Vec3i(0, 1, 0),
            new Vec3i(0, 0, -1),
            new Vec3i(0, 1, -1),
            new Vec3i(1, 0, -1),
            new Vec3i(1, 1, -1),
            new Vec3i(1, 0, 0),
            new Vec3i(1, 1, 0),
            new Vec3i(2, 0, -1),
            new Vec3i(2, 1, -1)
    );

    private final MachineInventory inventory = new MachineInventory();
    private final List<BlockPos> connectedCores = new ArrayList<>();

    private final FabricFluidTank inputFluidTank =
            new FabricFluidTank(8 * BUCKET_DROPLETS, this::setChanged);
    private final FabricFluidTank outputFluidTank =
            new FabricFluidTank(8 * BUCKET_DROPLETS, this::setChanged);
    // The original refinery's two chamber modules will expose these buffers
    // in the next multiblock stage.
    private final FabricFluidTank moduleTankA =
            new FabricFluidTank(4 * BUCKET_DROPLETS, this::setChanged);
    private final FabricFluidTank moduleTankB =
            new FabricFluidTank(4 * BUCKET_DROPLETS, this::setChanged);

    private int progress;
    private String activeRecipe = "";
    private int moduleCount;
    private long lastModuleScan = Long.MIN_VALUE;

    public RefineryBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.REFINERY_TYPE, pos, state, CAPACITY);
    }

    @Override
    protected long getMaxEnergyInsertion() {
        return MAX_INSERTION_PER_TICK;
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        return super.receiveEnergy(Math.min(maxReceive, MAX_INSERTION_PER_TICK));
    }

    public SimpleContainer getAutomationInventory() {
        return inventory;
    }

    public FabricFluidTank getInputFluidTank() {
        return inputFluidTank;
    }

    public FabricFluidTank getOutputFluidTank() {
        return outputFluidTank;
    }

    public FabricFluidTank getModuleTank(int index) {
        return switch (index) {
            case 0 -> moduleTankA;
            case 1 -> moduleTankB;
            default -> null;
        };
    }

    public int getModuleCount() {
        return moduleCount;
    }

    public void refreshModules(ServerLevel serverLevel) {
        int previousCount = moduleCount;
        moduleCount = 0;
        BlockPos moduleAPos = worldPosition.above(2);
        if (serverLevel.getBlockEntity(moduleAPos) instanceof RefineryChamberModuleBlockEntity moduleA
                && moduleA.isActive(serverLevel.getBlockState(moduleAPos))) {
            moduleA.setOwningRefinery(this);
            moduleCount = 1;
            BlockPos moduleBPos = worldPosition.above(3);
            if (serverLevel.getBlockEntity(moduleBPos) instanceof RefineryChamberModuleBlockEntity moduleB
                    && moduleB.isActive(serverLevel.getBlockState(moduleBPos))) {
                moduleB.setOwningRefinery(this);
                moduleCount = 2;
            } else if (serverLevel.getBlockEntity(moduleBPos) instanceof RefineryChamberModuleBlockEntity moduleB) {
                moduleB.clearOwningRefinery();
            }
        } else {
            if (serverLevel.getBlockEntity(moduleAPos) instanceof RefineryChamberModuleBlockEntity moduleA)
                moduleA.clearOwningRefinery();
            BlockPos moduleBPos = worldPosition.above(3);
            if (serverLevel.getBlockEntity(moduleBPos) instanceof RefineryChamberModuleBlockEntity moduleB)
                moduleB.clearOwningRefinery();
        }
        if (previousCount != moduleCount) setChanged();
    }

    public FabricFluidTank getFluidStorage(Direction side) {
        return side == Direction.UP ? inputFluidTank : outputFluidTank;
    }

    public int getProgress() {
        return progress;
    }

    public int getProgressDuration() {
        if (level instanceof ServerLevel serverLevel) {
            RecipeHolder<FabricOritechRecipe> holder = findRecipe(serverLevel);
            if (holder != null) return holder.value().time();
        }
        return 50;
    }

    public boolean insertInput(ItemStack heldStack) {
        if (heldStack.isEmpty() || !getBlockState().getValue(RefineryBlock.ASSEMBLED)) return false;
        ItemStack current = inventory.getItem(INPUT_SLOT);
        if (!current.isEmpty()
                && (!ItemStack.isSameItemSameComponents(current, heldStack)
                || current.getCount() >= current.getMaxStackSize())) {
            return false;
        }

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

    public boolean extractItemOutput(Player player) {
        ItemStack stack = inventory.removeItemNoUpdate(OUTPUT_SLOT);
        if (stack.isEmpty()) return false;
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        inventory.setChanged();
        return true;
    }

    public String getStatusLine() {
        String inputName = inputFluidTank.fluid().isBlank()
                ? "empty"
                : BuiltInRegistries.FLUID.getKey(inputFluidTank.fluid().getFluid()).toString();
        String outputName = outputFluidTank.fluid().isBlank()
                ? "empty"
                : BuiltInRegistries.FLUID.getKey(outputFluidTank.fluid().getFluid()).toString();
        return "Refinery " + storedEnergy + "/" + energyCapacity + " RF · " +
                progress + "/" + getProgressDuration() + " ticks · input " +
                inputName + " " + inputFluidTank.amount() / 81 + "/8000 mB · output " +
                outputName + " " + outputFluidTank.amount() / 81 + "/8000 mB";
    }

    public boolean placeNextCore(ServerLevel serverLevel, ItemStack heldStack, FabricMachineCoreBlock coreBlock) {
        if (heldStack.isEmpty() || getBlockState().getValue(RefineryBlock.ASSEMBLED)) return false;
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        for (Vec3i offset : CORE_POSITIONS) {
            BlockPos target = worldPosition.offset(rotatePosition(offset, facing));
            BlockState targetState = serverLevel.getBlockState(target);
            if (!targetState.isAir() && !targetState.canBeReplaced()) continue;
            serverLevel.setBlockAndUpdate(target, coreBlock.defaultBlockState());
            heldStack.shrink(1);
            return true;
        }
        return false;
    }

    public boolean assembleMultiblock(ServerLevel serverLevel) {
        if (getBlockState().getValue(RefineryBlock.ASSEMBLED)) return true;
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        List<BlockPos> found = new ArrayList<>(CORE_POSITIONS.size());
        for (Vec3i offset : CORE_POSITIONS) {
            BlockPos corePos = worldPosition.offset(rotatePosition(offset, facing));
            BlockState state = serverLevel.getBlockState(corePos);
            if (!(state.getBlock() instanceof FabricMachineCoreBlock)
                    || state.getValue(FabricMachineCoreBlock.USED)
                    || !(serverLevel.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity)) {
                return false;
            }
            found.add(corePos);
        }

        connectedCores.clear();
        for (BlockPos corePos : found) {
            // Changing USED updates the core's blockstate. Reacquire its block
            // entity afterwards before writing the controller offset so the
            // reference belongs to the final state.
            serverLevel.setBlockAndUpdate(corePos,
                    serverLevel.getBlockState(corePos).setValue(FabricMachineCoreBlock.USED, true));
            if (!(serverLevel.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity core)) {
                disconnectCores(serverLevel);
                return false;
            }
            core.setControllerPos(worldPosition);
            connectedCores.add(corePos);
        }

        serverLevel.setBlockAndUpdate(worldPosition,
                getBlockState().setValue(RefineryBlock.ASSEMBLED, true));
        setChanged();
        return true;
    }

    public void onCoreBroken(BlockPos brokenCore) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        disconnectCores(serverLevel);
        progress = 0;
        activeRecipe = "";
        BlockState state = getBlockState();
        if (state.getValue(RefineryBlock.ASSEMBLED)) {
            serverLevel.setBlockAndUpdate(worldPosition,
                    state.setValue(RefineryBlock.ASSEMBLED, false));
        }
        setWorking(false);
        setChanged();
    }

    public void onControllerBroken() {
        if (!(level instanceof ServerLevel serverLevel)) return;
        disconnectCores(serverLevel);
        setChanged();
    }

    private void disconnectCores(ServerLevel serverLevel) {
        for (BlockPos corePos : List.copyOf(connectedCores)) {
            if (serverLevel.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity core) {
                BlockState state = serverLevel.getBlockState(corePos);
                if (state.getBlock() instanceof FabricMachineCoreBlock
                        && state.getValue(FabricMachineCoreBlock.USED)) {
                    serverLevel.setBlockAndUpdate(corePos,
                            state.setValue(FabricMachineCoreBlock.USED, false));
                }
                core.clearController();
            }
        }
        connectedCores.clear();
    }

    private static Vec3i rotatePosition(Vec3i relative, Direction facing) {
        return switch (facing) {
            case NORTH -> new BlockPos(relative.getZ(), relative.getY(), relative.getX());
            case WEST -> new BlockPos(relative.getX(), relative.getY(), -relative.getZ());
            case SOUTH -> new BlockPos(-relative.getZ(), relative.getY(), -relative.getX());
            case EAST -> new BlockPos(-relative.getX(), relative.getY(), relative.getZ());
            default -> relative;
        };
    }

    public void serverTick(ServerLevel serverLevel) {
        if (serverLevel.getGameTime() % 25 == 0 || lastModuleScan == Long.MIN_VALUE) {
            refreshModules(serverLevel);
            lastModuleScan = serverLevel.getGameTime();
        }
        if (!getBlockState().getValue(RefineryBlock.ASSEMBLED)) {
            setWorking(false);
            return;
        }

        RecipeHolder<FabricOritechRecipe> holder = findRecipe(serverLevel);
        if (holder == null) {
            if (progress != 0 || !activeRecipe.isEmpty()) {
                progress = 0;
                activeRecipe = "";
                setChanged();
            }
            setWorking(false);
            return;
        }

        FabricOritechRecipe recipe = holder.value();
        int[] matchedSlots = FabricOritechRecipe.findMatchingInputSlots(
                recipe.itemInputs(), List.of(inventory.getItem(INPUT_SLOT)));
        if (matchedSlots == null) {
            setWorking(false);
            return;
        }

        ItemStack itemOutput = createItemOutput(recipe);
        if (!canFitItemOutput(itemOutput) || !canFitFluidOutput(recipe)) {
            setWorking(false);
            return;
        }
        if (storedEnergy < ENERGY_PER_TICK) {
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
            if (!commitFluidInputsAndOutputs(recipe)) {
                progress = Math.max(0, recipe.time() - 1);
                setWorking(false);
                return;
            }

            ItemStack input = inventory.getItem(INPUT_SLOT);
            if (matchedSlots.length > 0) {
                input.shrink(matchedSlots.length);
                if (input.isEmpty()) inventory.setItem(INPUT_SLOT, ItemStack.EMPTY);
            }
            if (!itemOutput.isEmpty()) {
                inventory.setItem(OUTPUT_SLOT, merge(inventory.getItem(OUTPUT_SLOT), itemOutput));
            }
            progress = 0;
            activeRecipe = "";
            setChanged();
        }
    }

    private RecipeHolder<FabricOritechRecipe> findRecipe(ServerLevel serverLevel) {
        FabricOritechRecipeInput recipeInput = new FabricOritechRecipeInput(
                List.of(inventory.getItem(INPUT_SLOT)),
                inputFluidTank.fluid(),
                inputFluidTank.amount()
        );
        return serverLevel.recipeAccess().getRecipeFor(
                FabricOritechRecipes.type("refinery"), recipeInput, serverLevel).orElse(null);
    }

    private ItemStack createItemOutput(FabricOritechRecipe recipe) {
        if (recipe.itemResults().isEmpty()) return ItemStack.EMPTY;
        ItemStack result = recipe.itemResults().getFirst().create();
        if (recipe.fluidOutputs().size() > 1 && moduleCount == 0) {
            result.grow(result.getCount());
        }
        return result;
    }

    private boolean canFitItemOutput(ItemStack result) {
        if (result.isEmpty()) return true;
        ItemStack current = inventory.getItem(OUTPUT_SLOT);
        return current.isEmpty()
                || ItemStack.isSameItemSameComponents(current, result)
                && current.getCount() + result.getCount() <= current.getMaxStackSize();
    }

    private record FluidOutput(FabricFluidTank tank, FluidVariant variant, long amount) {}

    private List<FluidOutput> calculateFluidOutputs(FabricOritechRecipe recipe) {
        List<FabricFluidStackTemplate> templates = recipe.fluidOutputs();
        if (templates.isEmpty()) return List.of();
        FabricFluidStackTemplate first = templates.getFirst();
        if (templates.size() == 1) {
            return List.of(new FluidOutput(outputFluidTank, first.create(), first.amountDroplets()));
        }
        if (moduleCount == 0) {
            return List.of(new FluidOutput(outputFluidTank, first.create(),
                    Math.multiplyExact(first.amountDroplets(), 2L)));
        }
        if (moduleCount == 1) {
            FabricFluidStackTemplate second = templates.get(1);
            return List.of(
                    new FluidOutput(outputFluidTank, first.create(), first.amountDroplets()),
                    new FluidOutput(moduleTankA, second.create(), Math.multiplyExact(second.amountDroplets(), 2L))
            );
        }
        if (templates.size() > 3) return List.of();
        List<FluidOutput> outputs = new ArrayList<>(templates.size());
        for (int i = 0; i < templates.size(); i++) {
            FabricFluidStackTemplate template = templates.get(i);
            FabricFluidTank target = switch (i) {
                case 0 -> outputFluidTank;
                case 1 -> moduleTankA;
                case 2 -> moduleTankB;
                default -> throw new IllegalStateException("Unexpected Refinery output index " + i);
            };
            outputs.add(new FluidOutput(target, template.create(), template.amountDroplets()));
        }
        return outputs;
    }

    private boolean canFitFluidOutput(FabricOritechRecipe recipe) {
        for (FluidOutput output : calculateFluidOutputs(recipe)) {
            if (!output.tank().fluid().isBlank() && !output.tank().fluid().equals(output.variant())) return false;
            if (output.tank().amount() + output.amount() > output.tank().capacity()) return false;
        }
        return true;
    }

    private boolean commitFluidInputsAndOutputs(FabricOritechRecipe recipe) {
        try (Transaction transaction = Transaction.openOuter()) {
            if (recipe.fluidInput().isPresent()) {
                long required = recipe.fluidInput().get().requiredDroplets();
                FluidVariant resource = inputFluidTank.fluid();
                if (resource.isBlank()
                        || inputFluidTank.extract(resource, required, transaction) != required) return false;
            }
            for (FluidOutput output : calculateFluidOutputs(recipe)) {
                if (output.tank().insert(output.variant(), output.amount(), transaction) != output.amount()) return false;
            }
            transaction.commit();
            return true;
        }
    }

    private static ItemStack merge(ItemStack current, ItemStack incoming) {
        if (current.isEmpty()) return incoming.copy();
        ItemStack merged = current.copy();
        merged.grow(incoming.getCount());
        return merged;
    }

    private static void saveFluidTank(ValueOutput output, String key, FabricFluidTank tank) {
        String fluidId = tank.fluid().isBlank()
                ? ""
                : BuiltInRegistries.FLUID.getKey(tank.fluid().getFluid()).toString();
        output.putString(key + "Fluid", fluidId);
        output.putLong(key + "Amount", tank.amount());
    }

    private static void loadFluidTank(ValueInput input, String key, FabricFluidTank tank) {
        String fluidId = input.getStringOr(key + "Fluid", "");
        long amount = Math.max(0L, input.getLongOr(key + "Amount", 0L));
        if (fluidId.isEmpty() || amount <= 0) return;
        net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.parse(fluidId);
        net.minecraft.world.level.material.Fluid fluid = BuiltInRegistries.FLUID.getValue(id);
        if (fluid == null) return;
        FluidVariant variant = FluidVariant.of(fluid);
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = tank.insert(variant, Math.min(amount, tank.capacity()), transaction);
            if (inserted > 0) transaction.commit();
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Input", ItemStack.OPTIONAL_CODEC, inventory.getItem(INPUT_SLOT));
        output.store("Output", ItemStack.OPTIONAL_CODEC, inventory.getItem(OUTPUT_SLOT));
        output.putInt("Progress", progress);
        output.putString("ActiveRecipe", activeRecipe);
        saveFluidTank(output, "RefineryInput", inputFluidTank);
        saveFluidTank(output, "RefineryOutput", outputFluidTank);
        saveFluidTank(output, "RefineryNodeA", moduleTankA);
        saveFluidTank(output, "RefineryNodeB", moduleTankB);
        var cores = output.childrenList("ConnectedCores");
        for (BlockPos corePos : connectedCores) {
            cores.addChild().store("pos", BlockPos.CODEC, corePos.subtract(worldPosition));
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        inventory.setItem(INPUT_SLOT, input.read("Input", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        inventory.setItem(OUTPUT_SLOT, input.read("Output", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        progress = Math.max(0, input.getIntOr("Progress", 0));
        activeRecipe = input.getStringOr("ActiveRecipe", "");
        loadFluidTank(input, "RefineryInput", inputFluidTank);
        loadFluidTank(input, "RefineryOutput", outputFluidTank);
        loadFluidTank(input, "RefineryNodeA", moduleTankA);
        loadFluidTank(input, "RefineryNodeB", moduleTankB);
        connectedCores.clear();
        for (var coreData : input.childrenListOrEmpty("ConnectedCores")) {
            coreData.read("pos", BlockPos.CODEC)
                    .ifPresent(offset -> connectedCores.add(worldPosition.offset(offset)));
        }
    }

    private final class MachineInventory extends SimpleContainer implements WorldlyContainer {
        private MachineInventory() {
            super(2);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot == INPUT_SLOT
                    && getBlockState().getValue(RefineryBlock.ASSEMBLED)
                    && canAddInput(stack);
        }

        private boolean canAddInput(ItemStack incoming) {
            if (incoming.isEmpty()) return false;
            ItemStack current = getItem(INPUT_SLOT);
            return current.isEmpty()
                    || ItemStack.isSameItemSameComponents(current, incoming)
                    && current.getCount() < current.getMaxStackSize();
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
