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

public final class FragmentForgeBlockEntity extends FabricPoweredBlockEntity {
    public static final long CAPACITY = 50_000L;
    public static final long MAX_INSERTION_PER_TICK = 2_048L;
    public static final long ENERGY_PER_TICK = 256L;

    private static final int INPUT_SLOT = 0;
    private static final int FIRST_OUTPUT_SLOT = 1;
    private static final int[] INPUT_SLOTS = {INPUT_SLOT};
    private static final int[] OUTPUT_SLOTS = {1, 2, 3};
    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WORKING_ANIMATION = RawAnimation.begin().thenLoop("working");

    private final MachineInventory inventory = new MachineInventory();
    private int progress;
    private String activeRecipe = "";

    private record Output(String itemId, int count) {}
    private record Recipe(String id, TagKey<Item> inputTag, String exactInput,
                          List<Output> outputs, int duration) {
        boolean matches(ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (inputTag != null) return stack.is(inputTag);
            return stack.getItem() == item(exactInput);
        }
    }

    private static final List<Recipe> RECIPES = List.of(
            recipe("iron_ore", tag("minecraft", "iron_ores"), out("minecraft:raw_iron", 2), out("raw_nickel", 1), 30),
            recipe("copper_ore", tag("minecraft", "copper_ores"), out("minecraft:raw_copper", 2), out("minecraft:raw_gold", 1), 30),
            recipe("gold_ore", tag("minecraft", "gold_ores"), out("minecraft:raw_gold", 2), out("minecraft:raw_copper", 1), 30),
            recipe("nickel_ore", tag("c", "ores/nickel"), out("raw_nickel", 2), out("raw_platinum", 1), 30),
            recipe("platinum_ore", tag("c", "ores/platinum"), out("raw_platinum", 2), out("fluxite", 1), 45),

            recipe("iron_raw", tag("c", "raw_materials/iron"), out("iron_clump", 1), out("small_iron_clump", 3), out("small_nickel_clump", 3), 30),
            recipe("copper_raw", tag("c", "raw_materials/copper"), out("copper_clump", 1), out("small_copper_clump", 3), out("small_gold_clump", 3), 30),
            recipe("gold_raw", tag("c", "raw_materials/gold"), out("gold_clump", 1), out("small_gold_clump", 3), out("small_copper_clump", 3), 30),
            recipe("nickel_raw", tag("c", "raw_materials/nickel"), out("nickel_clump", 1), out("small_nickel_clump", 3), out("small_platinum_clump", 2), 30),
            recipe("platinum_raw", tag("c", "raw_materials/platinum"), out("platinum_clump", 1), out("small_platinum_clump", 3), out("fluxite", 1), 45),

            recipe("coal_ore", tag("minecraft", "coal_ores"), out("minecraft:coal", 3), 30),
            recipe("diamond_ore", tag("minecraft", "diamond_ores"), out("minecraft:diamond", 2), 30),
            recipe("emerald_ore", tag("minecraft", "emerald_ores"), out("minecraft:emerald", 2), 30),
            recipe("lapis_ore", tag("minecraft", "lapis_ores"), out("minecraft:lapis_lazuli", 6), 30),
            recipe("redstone_ore", tag("minecraft", "redstone_ores"), out("minecraft:redstone", 12), 30),
            recipe("quartz_ore", null, "minecraft:nether_quartz_ore", List.of(out("minecraft:quartz", 3)), 30),
            recipe("end_stone", null, "minecraft:end_stone", List.of(out("enderic_compound", 1)), 30),
            recipe("uranium_ore", null, "deepslate_uranium_ore", List.of(out("raw_uranium", 3), out("small_plutonium_dust", 1)), 30),
            recipe("uranite_crystal", null, "uranite_crystal", List.of(out("raw_uranium", 5), out("small_plutonium_dust", 1)), 30)
    );

    public FragmentForgeBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.FRAGMENT_FORGE_TYPE, pos, state, CAPACITY);
    }

    private static Output out(String itemId, int count) {
        return new Output(itemId, count);
    }

    private static Recipe recipe(String id, TagKey<Item> inputTag, Output first, int duration) {
        return new Recipe(id, inputTag, null, List.of(first), duration);
    }

    private static Recipe recipe(String id, TagKey<Item> inputTag, Output first, Output second, int duration) {
        return new Recipe(id, inputTag, null, List.of(first, second), duration);
    }

    private static Recipe recipe(String id, TagKey<Item> inputTag, Output first, Output second,
                                 Output third, int duration) {
        return new Recipe(id, inputTag, null, List.of(first, second, third), duration);
    }

    private static Recipe recipe(String id, TagKey<Item> inputTag, String exactInput,
                                 List<Output> outputs, int duration) {
        return new Recipe(id, inputTag, exactInput, outputs, duration);
    }

    private static TagKey<Item> tag(String namespace, String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(namespace, path));
    }

    private static Item item(String itemId) {
        Identifier identifier = itemId.contains(":")
                ? Identifier.fromNamespaceAndPath(itemId.substring(0, itemId.indexOf(':')),
                        itemId.substring(itemId.indexOf(':') + 1))
                : OritechFabric.id(itemId);
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(identifier);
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
        Recipe recipe = findRecipe();
        return recipe == null ? 30 : recipe.duration();
    }

    public boolean insertInput(ItemStack stack) {
        if (stack.isEmpty() || findRecipe(stack) == null) return false;
        ItemStack current = inventory.getItem(INPUT_SLOT);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, stack)) return false;
        if (current.isEmpty()) inventory.setItem(INPUT_SLOT, stack.copyWithCount(1));
        else if (current.getCount() < current.getMaxStackSize()) {
            current.grow(1);
            inventory.setChanged();
        } else return false;
        stack.shrink(1);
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
        if (recipe == null || storedEnergy < ENERGY_PER_TICK || !canFitOutputs(recipe)) {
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
            ItemStack input = inventory.getItem(INPUT_SLOT);
            input.shrink(1);
            if (input.isEmpty()) inventory.setItem(INPUT_SLOT, ItemStack.EMPTY);

            for (int i = 0; i < recipe.outputs().size(); i++) {
                Output output = recipe.outputs().get(i);
                Item outputItem = item(output.itemId());
                if (outputItem == null || outputItem == net.minecraft.world.item.Items.AIR) continue;
                ItemStack produced = new ItemStack(outputItem, output.count());
                int slot = FIRST_OUTPUT_SLOT + i;
                inventory.setItem(slot, merge(inventory.getItem(slot), produced));
            }

            progress = 0;
            activeRecipe = "";
            setChanged();
        }
    }

    private Recipe findRecipe() {
        return findRecipe(inventory.getItem(INPUT_SLOT));
    }

    private static Recipe findRecipe(ItemStack input) {
        for (Recipe recipe : RECIPES) {
            if (recipe.matches(input)) return recipe;
        }
        return null;
    }

    private boolean canFitOutputs(Recipe recipe) {
        for (int i = 0; i < recipe.outputs().size(); i++) {
            Output output = recipe.outputs().get(i);
            Item item = item(output.itemId());
            if (item == null || item == net.minecraft.world.item.Items.AIR) return false;
            ItemStack current = inventory.getItem(FIRST_OUTPUT_SLOT + i);
            if (!current.isEmpty()
                    && (current.getItem() != item || current.getCount() + output.count() > current.getMaxStackSize())) {
                return false;
            }
        }
        return true;
    }

    private static ItemStack merge(ItemStack current, ItemStack produced) {
        if (current.isEmpty()) return produced.copy();
        ItemStack merged = current.copy();
        merged.grow(produced.getCount());
        return merged;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Input", ItemStack.OPTIONAL_CODEC, inventory.getItem(INPUT_SLOT));
        for (int slot : OUTPUT_SLOTS) output.store("Output" + slot, ItemStack.OPTIONAL_CODEC, inventory.getItem(slot));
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
        private MachineInventory() { super(4); }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot == INPUT_SLOT && findRecipe(stack) != null;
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
            return side == Direction.DOWN && slot >= FIRST_OUTPUT_SLOT && slot <= 3;
        }

        @Override
        public void setChanged() {
            FragmentForgeBlockEntity.this.setChanged();
        }
    }
}
