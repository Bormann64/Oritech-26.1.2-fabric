package rearth.oritech.fabric;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

public final class FragmentForgeBlockEntity extends FabricPoweredBlockEntity implements FabricMachineAddonController {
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
    private static final List<Vec3i> ADDON_POSITIONS = List.of(
            new Vec3i(0, 0, 2),
            new Vec3i(1, 0, 2),
            new Vec3i(2, 0, 0),
            new Vec3i(1, 0, -1),
            new Vec3i(-1, 0, 1)
    );
    private static final List<Vec3i> CORE_POSITIONS = List.of(
            new Vec3i(0, 1, 0), new Vec3i(0, 0, 1), new Vec3i(0, 1, 1),
            new Vec3i(1, 0, 1), new Vec3i(1, 1, 1), new Vec3i(1, 0, 0),
            new Vec3i(1, 1, 0)
    );

    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WORKING_ANIMATION = RawAnimation.begin().thenLoop("working");

    private final MachineInventory inventory = new MachineInventory();
    private final List<BlockPos> connectedCores = new ArrayList<>();
    private final List<BlockPos> connectedYieldAddons = new ArrayList<>();
    private boolean hasByproductAddon;
    private int progress;
    private String activeRecipe = "";

    public FragmentForgeBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.FRAGMENT_FORGE_TYPE, pos, state, CAPACITY);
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

    public boolean placeNextCore(ServerLevel serverLevel, ItemStack heldStack, FabricMachineCoreBlock coreBlock) {
        if (heldStack.isEmpty() || getBlockState().getValue(FragmentForgeBlock.ASSEMBLED)) return false;
        for (BlockPos target : getRequiredCorePositions()) {
            BlockState targetState = serverLevel.getBlockState(target);
            if (!targetState.isAir() && !targetState.canBeReplaced()) continue;
            serverLevel.setBlockAndUpdate(target, coreBlock.defaultBlockState());
            heldStack.shrink(1);
            return true;
        }
        return false;
    }

    /**
     * Returns the seven world positions occupied by this Fragment Forge's machine cores.
     * The same facing transform is used by placeNextCore() and assembleMultiblock().
     */
    public List<BlockPos> getRequiredCorePositions() {
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        return CORE_POSITIONS.stream()
                .map(offset -> worldPosition.offset(rotatePosition(offset, facing)))
                .toList();
    }

    /**
     * Returns the five world-space addon sockets using the controller's current facing.
     */
    public List<BlockPos> getPotentialYieldAddonPositions() {
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        return ADDON_POSITIONS.stream()
                .map(offset -> worldPosition.offset(rotatePosition(offset, facing)))
                .toList();
    }

    public boolean assembleMultiblock(ServerLevel serverLevel) {
        if (getBlockState().getValue(FragmentForgeBlock.ASSEMBLED)) return true;
        List<BlockPos> found = new ArrayList<>(CORE_POSITIONS.size());
        for (BlockPos corePos : getRequiredCorePositions()) {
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
            FabricMachineCoreBlockEntity core = (FabricMachineCoreBlockEntity) serverLevel.getBlockEntity(corePos);
            core.setControllerPos(worldPosition);
            serverLevel.setBlockAndUpdate(corePos,
                    serverLevel.getBlockState(corePos).setValue(FabricMachineCoreBlock.USED, true));
            connectedCores.add(corePos);
        }
        serverLevel.setBlockAndUpdate(worldPosition,
                getBlockState().setValue(FragmentForgeBlock.ASSEMBLED, true));
        refreshYieldAddons(null);
        setChanged();
        return true;
    }

    public boolean hasByproductAddon() {
        return hasByproductAddon;
    }

    @Override
    public boolean supportRecoloring() {
        return true;
    }

    @Override
    public List<BlockPos> getConnectedPaintableAddons() {
        return List.copyOf(connectedYieldAddons);
    }

    /**
     * Returns the world positions of the machine cores linked by the last successful assembly.
     */
    @Override
    public List<BlockPos> getConnectedCorePositions() {
        return List.copyOf(connectedCores);
    }

    /**
     * Rebuild the Fragment Forge's fixed addon links using the same five
     * positions as the original multiblock. The excluded position is used
     * when an attached addon is being removed.
     */
    public void refreshYieldAddons(BlockPos excludedPosition) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        List<BlockPos> found = new ArrayList<>();
        for (BlockPos addonPos : getPotentialYieldAddonPositions()) {
            if (addonPos.equals(excludedPosition)) continue;

            BlockState addonState = serverLevel.getBlockState(addonPos);
            if (!(addonState.getBlock() instanceof FabricMachineYieldAddonBlock)
                    || !(serverLevel.getBlockEntity(addonPos) instanceof FabricMachineYieldAddonBlockEntity addon)) {
                continue;
            }

            if (addonState.getValue(FabricMachineYieldAddonBlock.ADDON_USED)
                    && !addon.getControllerPos().equals(worldPosition)) {
                continue;
            }

            found.add(addonPos);
        }

        for (BlockPos previous : List.copyOf(connectedYieldAddons)) {
            if (found.contains(previous)) continue;
            BlockState previousState = serverLevel.getBlockState(previous);
            if (previousState.getBlock() instanceof FabricMachineYieldAddonBlock
                    && previousState.getValue(FabricMachineYieldAddonBlock.ADDON_USED)) {
                serverLevel.setBlockAndUpdate(previous,
                        previousState.setValue(FabricMachineYieldAddonBlock.ADDON_USED, false));
            }
            if (serverLevel.getBlockEntity(previous) instanceof FabricMachineYieldAddonBlockEntity addon) {
                addon.clearController();
            }
        }

        connectedYieldAddons.clear();
        for (BlockPos addonPos : found) {
            FabricMachineYieldAddonBlockEntity addon =
                    (FabricMachineYieldAddonBlockEntity) serverLevel.getBlockEntity(addonPos);
            addon.setControllerPos(worldPosition);
            BlockState state = serverLevel.getBlockState(addonPos);
            if (!state.getValue(FabricMachineYieldAddonBlock.ADDON_USED)) {
                serverLevel.setBlockAndUpdate(addonPos,
                        state.setValue(FabricMachineYieldAddonBlock.ADDON_USED, true));
            }
            connectedYieldAddons.add(addonPos);
        }

        hasByproductAddon = !connectedYieldAddons.isEmpty();
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void disconnectYieldAddons(ServerLevel serverLevel) {
        for (BlockPos addonPos : List.copyOf(connectedYieldAddons)) {
            BlockState state = serverLevel.getBlockState(addonPos);
            if (state.getBlock() instanceof FabricMachineYieldAddonBlock
                    && state.getValue(FabricMachineYieldAddonBlock.ADDON_USED)) {
                serverLevel.setBlockAndUpdate(addonPos,
                        state.setValue(FabricMachineYieldAddonBlock.ADDON_USED, false));
            }
            if (serverLevel.getBlockEntity(addonPos) instanceof FabricMachineYieldAddonBlockEntity addon) {
                addon.clearController();
            }
        }
        connectedYieldAddons.clear();
        hasByproductAddon = false;
    }

    public void onCoreBroken(BlockPos brokenCore) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        disconnectCores(serverLevel);
        progress = 0;
        activeRecipe = "";
        BlockState state = getBlockState();
        if (state.getValue(FragmentForgeBlock.ASSEMBLED)) {
            serverLevel.setBlockAndUpdate(worldPosition, state.setValue(FragmentForgeBlock.ASSEMBLED, false));
        }
        setChanged();
    }

    public void onControllerBroken() {
        if (!(level instanceof ServerLevel serverLevel)) return;
        disconnectCores(serverLevel);
        disconnectYieldAddons(serverLevel);
        setChanged();
    }

    private void disconnectCores(ServerLevel serverLevel) {
        for (BlockPos corePos : List.copyOf(connectedCores)) {
            if (serverLevel.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity core) {
                BlockState state = serverLevel.getBlockState(corePos);
                if (state.getBlock() instanceof FabricMachineCoreBlock && state.getValue(FabricMachineCoreBlock.USED)) {
                    serverLevel.setBlockAndUpdate(corePos, state.setValue(FabricMachineCoreBlock.USED, false));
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
        if (!getBlockState().getValue(FragmentForgeBlock.ASSEMBLED)) {
            setWorking(false);
            return;
        }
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
        if (outputs == null) {
            setWorking(false);
            return;
        }
        if (hasByproductAddon) {
            for (int index = 1; index < outputs.size(); index++) {
                outputs.get(index).grow(outputs.get(index).getCount());
            }
        }
        if (!canFitOutputs(outputs)) {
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
        output.putBoolean("HasByproductAddon", hasByproductAddon);
        var addonList = output.childrenList("ConnectedYieldAddons");
        for (BlockPos addonPos : connectedYieldAddons) {
            addonList.addChild().store("pos", BlockPos.CODEC, addonPos.subtract(worldPosition));
        }
        var cores = output.childrenList("ConnectedCores");
        for (BlockPos corePos : connectedCores) {
            cores.addChild().store("pos", BlockPos.CODEC, corePos.subtract(worldPosition));
        }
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
        hasByproductAddon = input.getBooleanOr("HasByproductAddon", false);
        connectedYieldAddons.clear();
        for (var addonData : input.childrenListOrEmpty("ConnectedYieldAddons")) {
            addonData.read("pos", BlockPos.CODEC)
                    .ifPresent(offset -> connectedYieldAddons.add(worldPosition.offset(offset)));
        }
        connectedCores.clear();
        for (var coreData : input.childrenListOrEmpty("ConnectedCores")) {
            coreData.read("pos", BlockPos.CODEC)
                    .ifPresent(offset -> connectedCores.add(worldPosition.offset(offset)));
        }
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
            return slot == INPUT_SLOT
                    && getBlockState().getValue(FragmentForgeBlock.ASSEMBLED)
                    && canAddInput(stack);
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
