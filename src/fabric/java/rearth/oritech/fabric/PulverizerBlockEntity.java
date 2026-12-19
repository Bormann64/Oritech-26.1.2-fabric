package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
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

    private static final int INPUT_SLOT = 0;
    private static final int PRIMARY_OUTPUT_SLOT = 1;
    private static final int SECONDARY_OUTPUT_SLOT = 2;
    private static final int[] INPUT_SLOTS = {INPUT_SLOT};
    private static final int[] OUTPUT_SLOTS = {PRIMARY_OUTPUT_SLOT, SECONDARY_OUTPUT_SLOT};

    private final MachineInventory inventory = new MachineInventory();
    private int progress;

    private record Recipe(Item primary, int primaryCount, Item secondary, int secondaryCount) {}

    public PulverizerBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.PULVERIZER_TYPE, pos, state, CAPACITY);
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        // Original Oritech pulverizer configuration: maximum insertion 32 * 8 RF/t.
        return super.receiveEnergy(Math.min(maxReceive, 256L));
    }

    public boolean insertInput(ItemStack heldStack) {
        if (heldStack.isEmpty() || recipeFor(heldStack.getItem()) == null) return false;
        ItemStack current = inventory.getItem(INPUT_SLOT);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, heldStack)) return false;
        if (current.isEmpty()) inventory.setItem(INPUT_SLOT, heldStack.copyWithCount(1));
        else if (current.getCount() < current.getMaxStackSize()) {
            current.grow(1);
            inventory.setChanged();
        } else {
            return false;
        }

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
        ItemStack input = inventory.getItem(INPUT_SLOT);
        Recipe recipe = input.isEmpty() ? null : recipeFor(input.getItem());
        if (recipe == null || storedEnergy < ENERGY_PER_TICK
                || !canInsert(inventory.getItem(PRIMARY_OUTPUT_SLOT), recipe.primary(), recipe.primaryCount())
                || (recipe.secondary() != null
                    && !canInsert(inventory.getItem(SECONDARY_OUTPUT_SLOT), recipe.secondary(), recipe.secondaryCount()))) {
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
            inventory.setItem(PRIMARY_OUTPUT_SLOT,
                    merge(inventory.getItem(PRIMARY_OUTPUT_SLOT), recipe.primary(), recipe.primaryCount()));
            if (recipe.secondary() != null) {
                inventory.setItem(SECONDARY_OUTPUT_SLOT,
                        merge(inventory.getItem(SECONDARY_OUTPUT_SLOT), recipe.secondary(), recipe.secondaryCount()));
            }
            progress = 0;
            setChanged();
        }
    }

    private static boolean canInsert(ItemStack current, Item item, int amount) {
        if (item == null || amount <= 0) return true;
        return current.isEmpty()
                || (ItemStack.isSameItemSameComponents(current, new ItemStack(item))
                    && current.getCount() + amount <= current.getMaxStackSize());
    }

    private static ItemStack merge(ItemStack current, Item item, int amount) {
        if (item == null || amount <= 0) return current;
        if (current.isEmpty()) return new ItemStack(item, amount);
        ItemStack result = current.copy();
        result.grow(amount);
        return result;
    }

    private static Recipe recipeFor(Item item) {
        // Ore recipes: one ore block -> two raw materials.
        if (item == Items.IRON_ORE || item == Items.DEEPSLATE_IRON_ORE)
            return new Recipe(Items.RAW_IRON, 2, null, 0);
        if (item == Items.COPPER_ORE || item == Items.DEEPSLATE_COPPER_ORE)
            return new Recipe(Items.RAW_COPPER, 2, null, 0);
        if (item == Items.GOLD_ORE || item == Items.DEEPSLATE_GOLD_ORE || item == Items.NETHER_GOLD_ORE)
            return new Recipe(Items.RAW_GOLD, 2, null, 0);

        // Raw-material recipes: one dust plus three small dust.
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
        return inventory.getItem(INPUT_SLOT);
    }

    public ItemStack getPrimaryOutput() {
        return inventory.getItem(PRIMARY_OUTPUT_SLOT);
    }

    public ItemStack getSecondaryOutput() {
        return inventory.getItem(SECONDARY_OUTPUT_SLOT);
    }

    public SimpleContainer getAutomationInventory() {
        return inventory;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Input", ItemStack.OPTIONAL_CODEC, inventory.getItem(INPUT_SLOT));
        output.store("PrimaryOutput", ItemStack.OPTIONAL_CODEC, inventory.getItem(PRIMARY_OUTPUT_SLOT));
        output.store("SecondaryOutput", ItemStack.OPTIONAL_CODEC, inventory.getItem(SECONDARY_OUTPUT_SLOT));
        output.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(ValueInput inputData) {
        super.loadAdditional(inputData);
        inventory.setItem(INPUT_SLOT, inputData.read("Input", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        inventory.setItem(PRIMARY_OUTPUT_SLOT, inputData.read("PrimaryOutput", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        inventory.setItem(SECONDARY_OUTPUT_SLOT, inputData.read("SecondaryOutput", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        progress = Math.max(0, Math.min(RECIPE_TIME - 1, inputData.getIntOr("Progress", 0)));
    }

    private final class MachineInventory extends SimpleContainer implements WorldlyContainer {
        private MachineInventory() {
            super(3);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot == INPUT_SLOT && recipeFor(stack.getItem()) != null;
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return side == Direction.DOWN ? OUTPUT_SLOTS : INPUT_SLOTS;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
            return side != Direction.DOWN && slot == INPUT_SLOT && canPlaceItem(slot, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return side == Direction.DOWN
                    && (slot == PRIMARY_OUTPUT_SLOT || slot == SECONDARY_OUTPUT_SLOT);
        }

        @Override
        public void setChanged() {
            PulverizerBlockEntity.this.setChanged();
        }
    }
}
