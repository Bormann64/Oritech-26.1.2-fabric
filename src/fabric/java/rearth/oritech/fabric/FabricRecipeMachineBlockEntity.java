package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.tags.TagKey;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public abstract class FabricRecipeMachineBlockEntity extends FabricPoweredBlockEntity {
    public static final long CAPACITY = 50_000L;
    public static final long MAX_INSERTION_PER_TICK = 1_024L;
    public static final int ENERGY_PER_TICK = 128;

    protected record IngredientSpec(String exactId, TagKey<Item> tag) {
        boolean matches(ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (tag != null) return stack.is(tag);
            return stack.getItem() == resolveItem(exactId);
        }
    }

    protected record RecipeSpec(String id, List<IngredientSpec> ingredients, String outputId,
                                int outputCount, int duration) {}

    private record RecipeMatch(RecipeSpec recipe, int[] consumedBySlot) {}

    public enum MachineKind {
        FOUNDRY(2, List.of(
                recipe("steel", tags("c:ingots/iron", "c:dusts/coal"), "oritech:steel_ingot", 1, 16),
                recipe("electrum", tags("c:ingots/gold", "c:dusts/redstone"), "oritech:electrum_ingot", 1, 50),
                recipe("energite", exact("c:ingots/nickel", "oritech:fluxite"), "oritech:energite_ingot", 1, 50),
                recipe("adamant", tags("c:gems/diamond", "c:ingots/nickel"), "oritech:adamant_ingot", 1, 50),
                recipe("biosteel", exact("oritech:raw_biopolymer", "c:ingots/iron"), "oritech:biosteel_ingot", 1, 50),
                recipe("duratium", tags("c:ingots/platinum", "c:ingots/netherite"), "oritech:duratium_ingot", 1, 50),
                recipe("netherite", exact("minecraft:netherite_scrap", "c:ingots/gold"), "minecraft:netherite_ingot", 1, 50),
                recipe("iron_gem", exact("oritech:iron_gem", "oritech:iron_gem"), "minecraft:iron_ingot", 3, 50),
                recipe("copper_gem", exact("oritech:copper_gem", "oritech:copper_gem"), "minecraft:copper_ingot", 3, 50),
                recipe("gold_gem", exact("oritech:gold_gem", "oritech:gold_gem"), "minecraft:gold_ingot", 3, 50),
                recipe("nickel_gem", exact("oritech:nickel_gem", "oritech:nickel_gem"), "oritech:nickel_ingot", 3, 50),
                recipe("platinum_gem", exact("oritech:platinum_gem", "oritech:platinum_gem"), "oritech:platinum_ingot", 3, 50)
        )),
        ASSEMBLER(4, List.of(
                recipe("motor", tags("c:ingots/nickel", "c:ingots/steel", "oritech:magnetic_coil", "oritech:magnetic_coil"), "oritech:motor", 2, 24),
                recipe("magnetic_coil", tags("c:ingots/steel", "c:ingots/nickel", "c:ingots/nickel", "c:ingots/copper"), "oritech:magnetic_coil", 6, 24),
                recipe("clay_catalyst_beads", tags("minecraft:clay_ball", "minecraft:clay_ball", "minecraft:sand", "minecraft:redstone"), "oritech:clay_catalyst_beads", 32, 48),
                recipe("battery", tags("c:plates/plastic", "c:ingots/electrum", "c:ingots/electrum", "c:ingots/steel"), "oritech:basic_battery", 1, 24),
                recipe("processing_unit", tags("c:plates/plastic", "c:carbon_fibre", "c:ingots/electrum", "c:dusts/redstone"), "oritech:processing_unit", 1, 48),
                recipe("flux_gate", tags("oritech:processing_unit", "oritech:fluxite", "oritech:fluxite", "c:ingots/platinum"), "oritech:flux_gate", 1, 72),
                recipe("enderic_lens", tags("c:ingots/adamant", "c:carbon_fibre", "oritech:enderic_compound", "oritech:enderic_compound"), "oritech:enderic_lens", 1, 72),
                recipe("solid_biofuel", tags("c:fuels/bio", "c:fuels/bio", "c:fuels/bio", "minecraft:planks"), "oritech:solid_biofuel", 1, 48),
                recipe("ion_thruster", tags("oritech:reinforced_carbon_sheet", "oritech:reinforced_carbon_sheet", "oritech:advanced_battery", "oritech:flux_gate"), "oritech:ion_thruster", 2, 120)
        ));

        private final int inputSlots;
        private final List<RecipeSpec> recipes;

        MachineKind(int inputSlots, List<RecipeSpec> recipes) {
            this.inputSlots = inputSlots;
            this.recipes = recipes;
        }
    }

    private final MachineKind machineKind;
    private final int outputSlot;
    private final MachineInventory inventory;
    private int progress;
    private String activeRecipeId = "";

    protected FabricRecipeMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, MachineKind kind) {
        super(type, pos, state, CAPACITY);
        this.machineKind = kind;
        this.outputSlot = kind.inputSlots;
        this.inventory = new MachineInventory(kind.inputSlots + 1);
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        return super.receiveEnergy(Math.min(maxReceive, MAX_INSERTION_PER_TICK));
    }

    public int getProgress() {
        return progress;
    }

    public SimpleContainer getAutomationInventory() {
        return inventory;
    }

    public boolean insertInput(ServerLevel level, ItemStack heldStack) {
        if (heldStack.isEmpty() || !isValidIngredient(heldStack)) return false;

        for (int slot = 0; slot < machineKind.inputSlots; slot++) {
            ItemStack existing = inventory.getItem(slot);
            if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, heldStack)
                    && existing.getCount() < existing.getMaxStackSize()) {
                existing.grow(1);
                heldStack.shrink(1);
                inventory.setChanged();
                return true;
            }
        }

        for (int slot = 0; slot < machineKind.inputSlots; slot++) {
            if (inventory.getItem(slot).isEmpty()) {
                inventory.setItem(slot, heldStack.copyWithCount(1));
                heldStack.shrink(1);
                inventory.setChanged();
                return true;
            }
        }
        return false;
    }

    public boolean extractOutput(Player player) {
        ItemStack output = inventory.removeItemNoUpdate(outputSlot);
        if (output.isEmpty()) return false;
        if (!player.getInventory().add(output)) player.drop(output, false);
        inventory.setChanged();
        return true;
    }

    public boolean extractInputs(Player player) {
        boolean moved = false;
        for (int slot = 0; slot < machineKind.inputSlots; slot++) {
            ItemStack input = inventory.removeItemNoUpdate(slot);
            if (input.isEmpty()) continue;
            if (!player.getInventory().add(input)) player.drop(input, false);
            moved = true;
        }
        if (moved) {
            progress = 0;
            activeRecipeId = "";
            inventory.setChanged();
        }
        return moved;
    }

    public void serverTick(ServerLevel level) {
        RecipeMatch match = findRecipe();
        if (match == null || storedEnergy < ENERGY_PER_TICK) {
            setWorking(false);
            if (match == null && progress != 0) {
                progress = 0;
                activeRecipeId = "";
                setChanged();
            }
            return;
        }

        Item outputItem = resolveItem(match.recipe().outputId());
        if (outputItem == null || outputItem == net.minecraft.world.item.Items.AIR) {
            setWorking(false);
            return;
        }

        ItemStack result = new ItemStack(outputItem, match.recipe().outputCount());
        if (!canAcceptOutput(result)) {
            setWorking(false);
            return;
        }

        if (!activeRecipeId.equals(match.recipe().id())) {
            activeRecipeId = match.recipe().id();
            progress = 0;
        }

        storedEnergy -= ENERGY_PER_TICK;
        progress++;
        setWorking(true);
        setChanged();

        if (progress >= match.recipe().duration()) {
            for (int slot = 0; slot < machineKind.inputSlots; slot++) {
                int amount = match.consumedBySlot()[slot];
                if (amount <= 0) continue;
                ItemStack stack = inventory.getItem(slot);
                stack.shrink(amount);
                if (stack.isEmpty()) inventory.setItem(slot, ItemStack.EMPTY);
            }
            inventory.setItem(outputSlot, merge(inventory.getItem(outputSlot), result));
            progress = 0;
            activeRecipeId = "";
            setChanged();
        }
    }

    private RecipeMatch findRecipe() {
        for (RecipeSpec recipe : machineKind.recipes) {
            if (recipe.ingredients().size() != machineKind.inputSlots) continue;
            int[] consumed = new int[machineKind.inputSlots];
            boolean matched = true;

            for (IngredientSpec ingredient : recipe.ingredients()) {
                int selectedSlot = -1;
                for (int slot = 0; slot < machineKind.inputSlots; slot++) {
                    ItemStack stack = inventory.getItem(slot);
                    if (!stack.isEmpty() && consumed[slot] < stack.getCount()
                            && ingredient.matches(stack)) {
                        selectedSlot = slot;
                        break;
                    }
                }

                if (selectedSlot < 0) {
                    matched = false;
                    break;
                }
                consumed[selectedSlot]++;
            }

            if (matched) return new RecipeMatch(recipe, consumed);
        }
        return null;
    }

    private boolean isValidIngredient(ItemStack stack) {
        for (RecipeSpec recipe : machineKind.recipes) {
            for (IngredientSpec ingredient : recipe.ingredients()) {
                if (ingredient.matches(stack)) return true;
            }
        }
        return false;
    }

    private boolean canAcceptOutput(ItemStack result) {
        ItemStack current = inventory.getItem(outputSlot);
        return current.isEmpty()
                || (ItemStack.isSameItemSameComponents(current, result)
                    && current.getCount() + result.getCount() <= current.getMaxStackSize());
    }

    private static ItemStack merge(ItemStack current, ItemStack result) {
        if (current.isEmpty()) return result.copy();
        ItemStack merged = current.copy();
        merged.grow(result.getCount());
        return merged;
    }

    private static RecipeSpec recipe(String id, List<IngredientSpec> ingredients, String output,
                                     int outputCount, int duration) {
        return new RecipeSpec(id, ingredients, output, outputCount, duration);
    }

    private static List<IngredientSpec> tags(String... ids) {
        return Arrays.stream(ids).map(FabricRecipeMachineBlockEntity::ingredient).toList();
    }

    private static List<IngredientSpec> exact(String id, String second) {
        return List.of(ingredient(id), ingredient(second));
    }

    private static IngredientSpec ingredient(String id) {
        int separator = id.indexOf(':');
        String namespace = separator < 0 ? "minecraft" : id.substring(0, separator);
        String path = separator < 0 ? id : id.substring(separator + 1);
        if (namespace.equals("minecraft") || namespace.equals("c") || namespace.equals("oritech")) {
            if (namespace.equals("c") || namespace.equals("minecraft")
                    && (path.contains("/") || path.equals("planks"))) {
                return new IngredientSpec(null, TagKey.create(Registries.ITEM,
                        Identifier.fromNamespaceAndPath(namespace, path)));
            }
        }
        return new IngredientSpec(id, null);
    }

    private static Item resolveItem(String itemId) {
        if (itemId == null) return net.minecraft.world.item.Items.AIR;
        int separator = itemId.indexOf(':');
        String namespace = separator < 0 ? "minecraft" : itemId.substring(0, separator);
        String path = separator < 0 ? itemId : itemId.substring(separator + 1);
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(namespace, path));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (int slot = 0; slot < machineKind.inputSlots; slot++) {
            output.store("Input" + slot, ItemStack.OPTIONAL_CODEC, inventory.getItem(slot));
        }
        output.store("Output", ItemStack.OPTIONAL_CODEC, inventory.getItem(outputSlot));
        output.putInt("Progress", progress);
        output.putString("ActiveRecipe", activeRecipeId);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (int slot = 0; slot < machineKind.inputSlots; slot++) {
            inventory.setItem(slot, input.read("Input" + slot, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
        inventory.setItem(outputSlot, input.read("Output", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        progress = Math.max(0, input.getIntOr("Progress", 0));
        activeRecipeId = input.getStringOr("ActiveRecipe", "");
    }

    private final class MachineInventory extends SimpleContainer implements WorldlyContainer {
        private final int[] inputSlots;
        private MachineInventory(int size) {
            super(size);
            this.inputSlots = new int[machineKind.inputSlots];
            for (int i = 0; i < inputSlots.length; i++) inputSlots[i] = i;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot >= 0 && slot < machineKind.inputSlots && isValidIngredient(stack);
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return side == Direction.DOWN ? new int[]{outputSlot} : inputSlots;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
            return side != Direction.DOWN && canPlaceItem(slot, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return side == Direction.DOWN && slot == outputSlot;
        }

        @Override
        public void setChanged() {
            FabricRecipeMachineBlockEntity.this.setChanged();
        }
    }
}
