package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class PulverizerBlockEntity extends FabricPoweredBlockEntity {
    public static final long CAPACITY = 25_000L;
    public static final long ENERGY_PER_TICK = 32L;
    public static final int RECIPE_TIME = 50;

    private ItemStack input = ItemStack.EMPTY;
    private ItemStack primaryOutput = ItemStack.EMPTY;
    private ItemStack secondaryOutput = ItemStack.EMPTY;
    private int progress;

    private record Recipe(Item primary, int primaryCount, Item secondary, int secondaryCount) {}

    public PulverizerBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.PULVERIZER_TYPE, pos, state, CAPACITY);
    }

    public boolean insertInput(ItemStack heldStack) {
        if (heldStack.isEmpty() || recipeFor(heldStack.getItem()) == null) return false;
        if (!input.isEmpty() && input.getItem() != heldStack.getItem()) return false;
        if (input.isEmpty()) input = heldStack.copyWithCount(1);
        else if (input.getCount() < input.getMaxStackSize()) input.grow(1);
        else return false;
        heldStack.shrink(1);
        setChanged();
        return true;
    }

    public boolean extractOutputs(Player player) {
        boolean extracted = false;
        if (!primaryOutput.isEmpty()) {
            ItemStack stack = primaryOutput.copy();
            if (!player.getInventory().add(stack)) player.drop(stack, false);
            primaryOutput = ItemStack.EMPTY;
            extracted = true;
        }
        if (!secondaryOutput.isEmpty()) {
            ItemStack stack = secondaryOutput.copy();
            if (!player.getInventory().add(stack)) player.drop(stack, false);
            secondaryOutput = ItemStack.EMPTY;
            extracted = true;
        }
        if (extracted) setChanged();
        return extracted;
    }

    public void serverTick(ServerLevel level) {
        Recipe recipe = input.isEmpty() ? null : recipeFor(input.getItem());
        if (recipe == null || storedEnergy < ENERGY_PER_TICK || !canInsert(primaryOutput, recipe.primary(), recipe.primaryCount())
                || (recipe.secondary() != null && !canInsert(secondaryOutput, recipe.secondary(), recipe.secondaryCount()))) {
            setWorking(false);
            if (progress != 0 && recipe == null) {
                progress = 0;
                setChanged();
            }
            return;
        }

        storedEnergy -= ENERGY_PER_TICK;
        progress++;
        setWorking(true);
        setChanged();

        if (progress >= RECIPE_TIME) {
            input.shrink(1);
            if (input.isEmpty()) input = ItemStack.EMPTY;
            primaryOutput = merge(primaryOutput, recipe.primary(), recipe.primaryCount());
            if (recipe.secondary() != null)
                secondaryOutput = merge(secondaryOutput, recipe.secondary(), recipe.secondaryCount());
            progress = 0;
            setChanged();
        }
    }

    private static boolean canInsert(ItemStack current, Item item, int amount) {
        if (item == null || amount <= 0) return true;
        return current.isEmpty() || (current.getItem() == item && current.getCount() + amount <= current.getMaxStackSize());
    }

    private static ItemStack merge(ItemStack current, Item item, int amount) {
        if (item == null || amount <= 0) return current;
        if (current.isEmpty()) return new ItemStack(item, amount);
        current.grow(amount);
        return current;
    }

    private static Recipe recipeFor(Item item) {
        // Primary ore recipes match Oritech 2.x: one ore block -> two raw materials.
        if (item == Items.IRON_ORE || item == Items.DEEPSLATE_IRON_ORE) return new Recipe(Items.RAW_IRON, 2, null, 0);
        if (item == Items.COPPER_ORE || item == Items.DEEPSLATE_COPPER_ORE) return new Recipe(Items.RAW_COPPER, 2, null, 0);
        if (item == Items.GOLD_ORE || item == Items.DEEPSLATE_GOLD_ORE || item == Items.NETHER_GOLD_ORE) return new Recipe(Items.RAW_GOLD, 2, null, 0);

        // Raw-material recipes preserve Oritech's dust + small-dust output split.
        if (item == Items.RAW_IRON) return new Recipe(item("iron_dust"), 1, item("small_iron_dust"), 3);
        if (item == Items.RAW_COPPER) return new Recipe(item("copper_dust"), 1, item("small_copper_dust"), 3);
        if (item == Items.RAW_GOLD) return new Recipe(item("gold_dust"), 1, item("small_gold_dust"), 3);
        if (item == item("raw_nickel")) return new Recipe(item("nickel_dust"), 1, item("small_nickel_dust"), 3);
        if (item == item("raw_platinum")) return new Recipe(item("platinum_dust"), 1, item("small_platinum_dust"), 3);
        return null;
    }

    private static Item item(String path) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(OritechFabric.id(path));
    }

    public int getProgress() {
        return progress;
    }

    public ItemStack getInput() {
        return input;
    }

    public ItemStack getPrimaryOutput() {
        return primaryOutput;
    }

    public ItemStack getSecondaryOutput() {
        return secondaryOutput;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Input", ItemStack.OPTIONAL_CODEC, input);
        output.store("PrimaryOutput", ItemStack.OPTIONAL_CODEC, primaryOutput);
        output.store("SecondaryOutput", ItemStack.OPTIONAL_CODEC, secondaryOutput);
        output.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(ValueInput inputData) {
        super.loadAdditional(inputData);
        input = inputData.read("Input", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        primaryOutput = inputData.read("PrimaryOutput", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        secondaryOutput = inputData.read("SecondaryOutput", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        progress = Math.max(0, Math.min(RECIPE_TIME - 1, inputData.getIntOr("Progress", 0)));
    }
}
