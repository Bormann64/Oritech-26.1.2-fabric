package rearth.oritech.fabric;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

public final class AtomicForgeBlockEntity extends FabricPoweredBlockEntity {
    public static final long ENERGY_PER_TICK = 1_024L;
    public static final long MAX_INSERTION_PER_TICK = 4_096L;
    public static final int MAX_RECIPE_TIME = 240;
    public static final long CAPACITY = ENERGY_PER_TICK * MAX_RECIPE_TIME;

    private static final int OUTPUT_SLOT = 3;
    private static final int[] INPUT_SLOTS = {0, 1, 2};
    private static final int[] OUTPUT_SLOTS = {OUTPUT_SLOT};
    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WORKING_ANIMATION = RawAnimation.begin().thenLoop("working");

    // Original Atomic Forge core positions: an eight-core ring around the controller.
    private static final List<BlockPos> CORE_POSITIONS = List.of(
            new BlockPos(1, 0, 1), new BlockPos(1, 0, 0), new BlockPos(1, 0, -1),
            new BlockPos(0, 0, 1), new BlockPos(0, 0, -1),
            new BlockPos(-1, 0, 1), new BlockPos(-1, 0, 0), new BlockPos(-1, 0, -1));

    private final ForgeInventory inventory = new ForgeInventory();
    private int progress;
    private String activeRecipe = "";
    private float coreQuality = 1.0f;

    private record Ingredient(String exactItem, TagKey<Item> tag) {
        boolean matches(ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (tag != null) return stack.is(tag);
            return stack.getItem() == item(exactItem);
        }
    }

    private record Output(String itemId, int count) {}
    private record Recipe(String id, List<Ingredient> ingredients, Output output, int duration) {}
    private record RecipeMatch(Recipe recipe, int[] consumedBySlot) {}

    private static Ingredient exact(String itemId) {
        return new Ingredient(itemId, null);
    }

    private static Ingredient tag(String path) {
        return new Ingredient(null, TagKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath("c", path)));
    }

    private static Output output(String itemId) {
        return new Output(itemId, 1);
    }

    private static Output output(String itemId, int count) {
        return new Output(itemId, count);
    }

    private static Recipe recipe(String id, int duration, Output output, Ingredient... ingredients) {
        return new Recipe(id, List.of(ingredients), output, duration);
    }

    private static final List<Recipe> RECIPES = List.of(
            recipe("advanced_computing_engine", 5, output("advanced_computing_engine"),
                    exact("processing_unit"), exact("silicon_wafer"), exact("silicon_wafer")),
            recipe("super_ai_chip", 50, output("super_ai_chip"),
                    exact("duratium_ingot"), exact("advanced_computing_engine"), exact("advanced_computing_engine")),
            recipe("heisenberg_compensator", 60, output("heisenberg_compensator"),
                    exact("super_ai_chip"), exact("adamant_ingot"), exact("adamant_ingot")),
            recipe("heisenberg_compensator_alt", 60, output("heisenberg_compensator"),
                    exact("unholy_intelligence"), exact("adamant_ingot"), exact("adamant_ingot")),
            recipe("duratium_ingot", 200, output("duratium_ingot"),
                    tag("ingots/platinum"), exact("reinforced_carbon_sheet"), exact("reinforced_carbon_sheet")),
            recipe("prometheum_ingot", 240, output("prometheum_ingot"),
                    exact("heisenberg_compensator"), exact("overcharged_crystal"), exact("overcharged_crystal")),
            recipe("reinforced_deepslate", 100, output("minecraft:reinforced_deepslate"),
                    exact("minecraft:deepslate"), exact("duratium_ingot"), exact("duratium_ingot")),
            recipe("uranium_gem_from_raw", 5, output("uranium_gem"),
                    tag("dusts/copper"), tag("raw_materials/uranium"), tag("raw_materials/uranium")),
            recipe("uranium_gem_from_dust", 5, output("uranium_gem"),
                    tag("dusts/copper"), tag("dusts/uranium"), tag("dusts/uranium")),
            recipe("silicon_wafer", 5, output("silicon_wafer"),
                    tag("carbon_fibre"), tag("silicon"), tag("silicon")),
            recipe("iron_dust", 20, output("iron_dust", 2),
                    exact("iron_gem"), exact("fluxite"), exact("fluxite")),
            recipe("copper_dust", 20, output("copper_dust", 2),
                    exact("copper_gem"), exact("fluxite"), exact("fluxite")),
            recipe("gold_dust", 20, output("gold_dust", 2),
                    exact("gold_gem"), exact("fluxite"), exact("fluxite")),
            recipe("nickel_dust", 20, output("nickel_dust", 2),
                    exact("nickel_gem"), exact("fluxite"), exact("fluxite")),
            recipe("platinum_dust", 20, output("platinum_dust", 2),
                    exact("platinum_gem"), exact("fluxite"), exact("fluxite"))
    );

    public AtomicForgeBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.ATOMIC_FORGE_TYPE, pos, state, CAPACITY);
    }

    private static Item item(String itemId) {
        Identifier id = itemId.contains(":")
                ? Identifier.fromNamespaceAndPath(itemId.substring(0, itemId.indexOf(':')),
                        itemId.substring(itemId.indexOf(':') + 1))
                : OritechFabric.id(itemId);
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id);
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
        RecipeMatch match = findRecipe();
        return match == null ? 60 : match.recipe().duration();
    }

    public float getCoreQuality() {
        return coreQuality;
    }

    public boolean isAssembled() {
        return getBlockState().hasProperty(AtomicForgeBlock.ASSEMBLED)
                && getBlockState().getValue(AtomicForgeBlock.ASSEMBLED);
    }

    public boolean placeNextCore(ServerLevel level, Player player, ItemStack heldStack) {
        if (isAssembled() || !(heldStack.getItem() instanceof BlockItem blockItem)
                || !(blockItem.getBlock() instanceof FabricMachineCoreBlock)) return false;

        for (BlockPos offset : CORE_POSITIONS) {
            BlockPos target = worldPosition.offset(offset);
            BlockState targetState = level.getBlockState(target);
            if (!targetState.isAir() && !targetState.canBeReplaced()) continue;

            if (level.setBlockAndUpdate(target, blockItem.getBlock().defaultBlockState())) {
                if (!player.isCreative()) heldStack.shrink(1);
                return true;
            }
        }
        return false;
    }

    public boolean assemble(ServerLevel level) {
        if (isAssembled()) return true;
        List<FabricMachineCoreBlockEntity> cores = new ArrayList<>(CORE_POSITIONS.size());
        int totalQuality = 0;

        for (BlockPos offset : CORE_POSITIONS) {
            BlockPos target = worldPosition.offset(offset);
            BlockState state = level.getBlockState(target);
            if (!(state.getBlock() instanceof FabricMachineCoreBlock)
                    || state.getValue(FabricMachineCoreBlock.USED)
                    || !(level.getBlockEntity(target) instanceof FabricMachineCoreBlockEntity core)) {
                return false;
            }
            cores.add(core);
            totalQuality += ((FabricMachineCoreBlock) state.getBlock()).getTier();
        }

        for (int i = 0; i < CORE_POSITIONS.size(); i++) {
            BlockPos target = worldPosition.offset(CORE_POSITIONS.get(i));
            BlockState coreState = level.getBlockState(target).setValue(FabricMachineCoreBlock.USED, true);
            level.setBlockAndUpdate(target, coreState);
            cores.get(i).setControllerPos(worldPosition);
        }

        coreQuality = (float) totalQuality / CORE_POSITIONS.size();
        level.setBlockAndUpdate(worldPosition,
                getBlockState().setValue(AtomicForgeBlock.ASSEMBLED, true));
        setChanged();
        return true;
    }

    public void onCoreBroken(net.minecraft.world.level.LevelAccessor level) {
        releaseCores(level);
    }

    public void releaseCores(net.minecraft.world.level.LevelAccessor level) {
        for (BlockPos offset : CORE_POSITIONS) {
            BlockPos target = worldPosition.offset(offset);
            BlockState state = level.getBlockState(target);
            if (!(state.getBlock() instanceof FabricMachineCoreBlock)
                    || !(level.getBlockEntity(target) instanceof FabricMachineCoreBlockEntity core)) continue;
            if (core.hasController() && core.getControllerPos().equals(worldPosition)) {
                if (state.getValue(FabricMachineCoreBlock.USED)) {
                    level.setBlock(target, state.setValue(FabricMachineCoreBlock.USED, false), Block.UPDATE_ALL);
                }
                core.clearController();
            }
        }
        BlockState controllerState = level.getBlockState(worldPosition);
        if (controllerState.hasProperty(AtomicForgeBlock.ASSEMBLED)
                && controllerState.getValue(AtomicForgeBlock.ASSEMBLED)) {
            level.setBlock(worldPosition, controllerState.setValue(AtomicForgeBlock.ASSEMBLED, false), Block.UPDATE_ALL);
        }
        coreQuality = 1.0f;
        setChanged();
    }

    public boolean insertInput(ItemStack heldStack) {
        if (!isAssembled() || heldStack.isEmpty() || !isValidIngredient(heldStack)) return false;

        for (int slot : INPUT_SLOTS) {
            ItemStack current = inventory.getItem(slot);
            if (current.isEmpty()) {
                inventory.setItem(slot, heldStack.copyWithCount(1));
                heldStack.shrink(1);
                setChanged();
                return true;
            }
            if (ItemStack.isSameItemSameComponents(current, heldStack)
                    && current.getCount() < current.getMaxStackSize()) {
                current.grow(1);
                heldStack.shrink(1);
                inventory.setChanged();
                return true;
            }
        }
        return false;
    }

    public boolean extractOutput(Player player) {
        ItemStack stack = inventory.removeItemNoUpdate(OUTPUT_SLOT);
        if (stack.isEmpty()) return false;
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        inventory.setChanged();
        return true;
    }

    public void serverTick(ServerLevel level) {
        if (!isAssembled()) {
            setWorking(false);
            return;
        }

        RecipeMatch match = findRecipe();
        if (match == null || storedEnergy < ENERGY_PER_TICK || !canAcceptOutput(match.recipe().output())) {
            setWorking(false);
            if (match == null && progress != 0) {
                progress = 0;
                activeRecipe = "";
                setChanged();
            }
            return;
        }

        if (!activeRecipe.equals(match.recipe().id())) {
            activeRecipe = match.recipe().id();
            progress = 0;
        }

        storedEnergy -= ENERGY_PER_TICK;
        progress++;
        setWorking(true);
        setChanged();

        if (progress >= match.recipe().duration()) {
            for (int slot = 0; slot < INPUT_SLOTS.length; slot++) {
                int consumed = match.consumedBySlot()[slot];
                if (consumed <= 0) continue;
                ItemStack input = inventory.getItem(INPUT_SLOTS[slot]);
                input.shrink(consumed);
                if (input.isEmpty()) inventory.setItem(INPUT_SLOTS[slot], ItemStack.EMPTY);
            }

            Output output = match.recipe().output();
            ItemStack produced = new ItemStack(item(output.itemId()), output.count());
            inventory.setItem(OUTPUT_SLOT, merge(inventory.getItem(OUTPUT_SLOT), produced));
            progress = 0;
            activeRecipe = "";
            setChanged();
        }
    }

    private RecipeMatch findRecipe() {
        for (Recipe recipe : RECIPES) {
            int[] consumed = new int[INPUT_SLOTS.length];
            boolean matched = true;

            for (Ingredient ingredient : recipe.ingredients()) {
                int selected = -1;
                for (int slot = 0; slot < INPUT_SLOTS.length; slot++) {
                    ItemStack stack = inventory.getItem(INPUT_SLOTS[slot]);
                    if (!stack.isEmpty() && consumed[slot] < stack.getCount() && ingredient.matches(stack)) {
                        selected = slot;
                        break;
                    }
                }
                if (selected < 0) {
                    matched = false;
                    break;
                }
                consumed[selected]++;
            }
            if (matched) return new RecipeMatch(recipe, consumed);
        }
        return null;
    }

    private boolean isValidIngredient(ItemStack stack) {
        return RECIPES.stream().flatMap(recipe -> recipe.ingredients().stream()).anyMatch(ingredient -> ingredient.matches(stack));
    }

    private boolean canAcceptOutput(Output output) {
        Item outputItem = item(output.itemId());
        if (outputItem == null || outputItem == net.minecraft.world.item.Items.AIR) return false;
        ItemStack current = inventory.getItem(OUTPUT_SLOT);
        return current.isEmpty()
                || ItemStack.isSameItemSameComponents(current, new ItemStack(outputItem))
                && current.getCount() + output.count() <= current.getMaxStackSize();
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
        for (int slot : INPUT_SLOTS) output.store("Input" + slot, ItemStack.OPTIONAL_CODEC, inventory.getItem(slot));
        output.store("Output", ItemStack.OPTIONAL_CODEC, inventory.getItem(OUTPUT_SLOT));
        output.putInt("Progress", progress);
        output.putString("ActiveRecipe", activeRecipe);
        output.putFloat("CoreQuality", coreQuality);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (int slot : INPUT_SLOTS) {
            inventory.setItem(slot, input.read("Input" + slot, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
        inventory.setItem(OUTPUT_SLOT, input.read("Output", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        progress = Math.max(0, input.getIntOr("Progress", 0));
        activeRecipe = input.getStringOr("ActiveRecipe", "");
        coreQuality = Math.max(1.0f, input.getFloatOr("CoreQuality", 1.0f));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<AtomicForgeBlockEntity>(
                "machine", 0,
                state -> state.setAndContinue(isWorking() ? WORKING_ANIMATION : IDLE_ANIMATION)));
    }

    private final class ForgeInventory extends SimpleContainer implements WorldlyContainer {
        private ForgeInventory() { super(4); }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot >= 0 && slot < OUTPUT_SLOT && isValidIngredient(stack);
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
            AtomicForgeBlockEntity.this.setChanged();
        }
    }
}
