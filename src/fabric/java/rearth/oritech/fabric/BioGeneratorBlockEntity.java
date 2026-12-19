package rearth.oritech.fabric;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

public final class BioGeneratorBlockEntity extends FabricMultiblockGeneratorBlockEntity {
    private static final int[] FUEL_SLOT = {0};

    private record Fuel(String id, TagKey<Item> tag, String exactItem, int duration) {
        boolean matches(ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (tag != null) return stack.is(tag);
            return stack.getItem() == item(exactItem);
        }
    }

    private static final List<Fuel> FUELS = List.of(
            new Fuel("bio_fuel", itemTag("c", "fuels/bio"), null, 500),
            new Fuel("bio_block_fuel", itemTag("c", "fuels/block/bio"), null, 5_400),
            new Fuel("packed_wheat", null, "packed_wheat", 4_000),
            new Fuel("raw_biopolymer", null, "raw_biopolymer", 6_000),
            new Fuel("biomatter", itemTag("oritech", "biomatter"), null, 300),
            new Fuel("solid_biofuel", null, "solid_biofuel", 3_200),
            new Fuel("unholy_intelligence", null, "unholy_intelligence", 60_000)
    );

    private final FuelInventory inventory = new FuelInventory();

    public BioGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.BIO_GENERATOR_TYPE, pos, state);
    }

    private static TagKey<Item> itemTag(String namespace, String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(namespace, path));
    }

    private static Item item(String path) {
        Identifier id = path.contains(":")
                ? Identifier.fromNamespaceAndPath(path.substring(0, path.indexOf(':')), path.substring(path.indexOf(':') + 1))
                : OritechFabric.id(path);
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id);
    }

    private static Fuel findFuel(ItemStack stack) {
        for (Fuel fuel : FUELS) if (fuel.matches(stack)) return fuel;
        return null;
    }

    public boolean insertFuel(ItemStack heldStack) {
        if (heldStack.isEmpty() || findFuel(heldStack) == null) return false;
        ItemStack current = inventory.getItem(0);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, heldStack)) return false;
        if (current.isEmpty()) inventory.setItem(0, heldStack.copyWithCount(1));
        else if (current.getCount() < current.getMaxStackSize()) {
            current.grow(1);
            inventory.setChanged();
        } else return false;
        heldStack.shrink(1);
        setChanged();
        return true;
    }

    public SimpleContainer getAutomationInventory() {
        return inventory;
    }

    @Override
    protected int consumeFuel(ServerLevel level) {
        ItemStack stack = inventory.getItem(0);
        Fuel fuel = findFuel(stack);
        if (fuel == null) return 0;
        stack.shrink(1);
        if (stack.isEmpty()) inventory.setItem(0, ItemStack.EMPTY);
        inventory.setChanged();
        return fuel.duration();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Fuel", ItemStack.OPTIONAL_CODEC, inventory.getItem(0));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        inventory.setItem(0, input.read("Fuel", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
    }

    private final class FuelInventory extends SimpleContainer implements WorldlyContainer {
        private FuelInventory() { super(1); }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot == 0 && findFuel(stack) != null;
        }

        @Override
        public int[] getSlotsForFace(Direction side) { return FUEL_SLOT; }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
            return canPlaceItem(slot, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return false;
        }

        @Override
        public void setChanged() {
            BioGeneratorBlockEntity.this.setChanged();
        }
    }
}
