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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

public final class CentrifugeBlockEntity extends FabricPoweredBlockEntity {
    public static final long CAPACITY = 10_000L;
    public static final long MAX_INSERTION_PER_TICK = 512L;
    public static final long ENERGY_PER_TICK = 64L;

    private static final int INPUT_SLOT = 0;
    private static final int PRIMARY_OUTPUT_SLOT = 1;
    private static final int SECONDARY_OUTPUT_SLOT = 2;
    private static final int[] INPUT_SLOTS = {INPUT_SLOT};
    private static final int[] OUTPUT_SLOTS = {PRIMARY_OUTPUT_SLOT, SECONDARY_OUTPUT_SLOT};

    private static final RawAnimation CENTRIFUGE_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation CENTRIFUGE_WORKING = RawAnimation.begin().thenLoop("working");

    private final MachineInventory inventory = new MachineInventory();
    private int progress;
    private String activeRecipe = "";

    private record Recipe(String id, TagKey<Item> inputTag, String exactInput,
                          String primaryOutput, int primaryCount,
                          String secondaryOutput, int secondaryCount, int duration) {
        boolean matches(ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (inputTag != null) return stack.is(inputTag);
            return stack.getItem() == item(exactInput);
        }
    }

    private static final List<Recipe> RECIPES = List.of(
            recipe("iron_clump", tag("clumps/iron"), "iron_gem", 1, "small_nickel_dust", 3, 50),
            recipe("copper_clump", tag("clumps/copper"), "copper_gem", 1, "small_gold_dust", 3, 50),
            recipe("gold_clump", tag("clumps/gold"), "gold_gem", 1, "small_copper_dust", 3, 50),
            recipe("nickel_clump", tag("clumps/nickel"), "nickel_gem", 1, "small_platinum_dust", 2, 50),
            recipe("platinum_clump", tag("clumps/platinum"), "platinum_gem", 1, "fluxite", 1, 75),
            recipe("carbon_fibre", tag("dusts/coal"), "carbon_fibre_strands", 1, null, 0, 25),
            recipe("enderic_compound", null, "minecraft:sculk", "enderic_compound", 1, null, 0, 200),
            recipe("uranium_from_redstone", tag("dusts/redstone"), "small_uranium_dust", 1, null, 0, 50)
    );

    public CentrifugeBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.CENTRIFUGE_TYPE, pos, state, CAPACITY);
    }

    private static Recipe recipe(String id, TagKey<Item> tag, String primary, int primaryCount,
                                  String secondary, int secondaryCount, int duration) {
        return new Recipe(id, tag, null, primary, primaryCount, secondary, secondaryCount, duration);
    }

    private static Recipe recipe(String id, TagKey<Item> tag, String exactInput,
                                  String primary, int primaryCount, String secondary,
                                  int secondaryCount, int duration) {
        return new Recipe(id, tag, exactInput, primary, primaryCount, secondary, secondaryCount, duration);
    }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
    }

    private static Item item(String path) {
        Identifier id = path.contains(":")
                ? Identifier.fromNamespaceAndPath(path.substring(0, path.indexOf(':')), path.substring(path.indexOf(':') + 1))
                : OritechFabric.id(path);
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id);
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
        Recipe current = findRecipe();
        return current == null ? 50 : current.duration();
    }

    public boolean insertInput(ItemStack heldStack) {
        if (heldStack.isEmpty() || !isValidInput(heldStack)) return false;

        ItemStack current = inventory.getItem(INPUT_SLOT);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, heldStack)) return false;
        if (current.isEmpty()) inventory.setItem(INPUT_SLOT, heldStack.copyWithCount(1));
        else if (current.getCount() < current.getMaxStackSize()) {
            current.grow(1);
            inventory.setChanged();
        } else return false;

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
        Recipe recipe = findRecipe();
        if (recipe == null || storedEnergy < ENERGY_PER_TICK) {
            setWorking(false);
            if (recipe == null && progress != 0) {
                progress = 0;
                activeRecipe = "";
                setChanged();
            }
            return;
        }

        ItemStack primary = result(recipe.primaryOutput(), recipe.primaryCount());
        ItemStack secondary = result(recipe.secondaryOutput(), recipe.secondaryCount());
        if (primary.isEmpty() || !canAccept(PRIMARY_OUTPUT_SLOT, primary)
                || !secondary.isEmpty() && !canAccept(SECONDARY_OUTPUT_SLOT, secondary)) {
            setWorking(false);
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
            ItemStack input = inventory.getItem(INPUT_SLOT);
            input.shrink(1);
            if (input.isEmpty()) inventory.setItem(INPUT_SLOT, ItemStack.EMPTY);
            inventory.setItem(PRIMARY_OUTPUT_SLOT, merge(inventory.getItem(PRIMARY_OUTPUT_SLOT), primary));
            if (!secondary.isEmpty()) {
                inventory.setItem(SECONDARY_OUTPUT_SLOT, merge(inventory.getItem(SECONDARY_OUTPUT_SLOT), secondary));
            }
            progress = 0;
            activeRecipe = "";
            setChanged();
        }
    }

    private Recipe findRecipe() {
        ItemStack input = inventory.getItem(INPUT_SLOT);
        if (input.isEmpty()) return null;
        for (Recipe recipe : RECIPES) {
            if (recipe.matches(input)) return recipe;
        }
        return null;
    }

    private static boolean isValidInput(ItemStack stack) {
        for (Recipe recipe : RECIPES) {
            if (recipe.matches(stack)) return true;
        }
        return false;
    }

    private static ItemStack result(String path, int count) {
        if (path == null || count <= 0) return ItemStack.EMPTY;
        Item output = item(path);
        if (output == null || output == net.minecraft.world.item.Items.AIR) return ItemStack.EMPTY;
        return new ItemStack(output, count);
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
        output.store("PrimaryOutput", ItemStack.OPTIONAL_CODEC, inventory.getItem(PRIMARY_OUTPUT_SLOT));
        output.store("SecondaryOutput", ItemStack.OPTIONAL_CODEC, inventory.getItem(SECONDARY_OUTPUT_SLOT));
        output.putInt("Progress", progress);
        output.putString("ActiveRecipe", activeRecipe);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        inventory.setItem(INPUT_SLOT, input.read("Input", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        inventory.setItem(PRIMARY_OUTPUT_SLOT, input.read("PrimaryOutput", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        inventory.setItem(SECONDARY_OUTPUT_SLOT, input.read("SecondaryOutput", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        progress = Math.max(0, input.getIntOr("Progress", 0));
        activeRecipe = input.getStringOr("ActiveRecipe", "");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<CentrifugeBlockEntity>(
                "machine", 0,
                state -> state.setAndContinue(isWorking() ? CENTRIFUGE_WORKING : CENTRIFUGE_IDLE)));
    }

    private final class MachineInventory extends SimpleContainer implements WorldlyContainer {
        private MachineInventory() {
            super(3);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot == INPUT_SLOT && isValidInput(stack);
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
            return side == Direction.DOWN && (slot == PRIMARY_OUTPUT_SLOT || slot == SECONDARY_OUTPUT_SLOT);
        }

        @Override
        public void setChanged() {
            CentrifugeBlockEntity.this.setChanged();
        }
    }
}
