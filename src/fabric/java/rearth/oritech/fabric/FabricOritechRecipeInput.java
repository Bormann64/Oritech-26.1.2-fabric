package rearth.oritech.fabric;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

import java.util.List;

/**
 * Immutable snapshot of the item slots supplied to an Oritech machine recipe.
 */
public record FabricOritechRecipeInput(List<ItemStack> itemStacks) implements RecipeInput {
    public FabricOritechRecipeInput {
        itemStacks = List.copyOf(itemStacks);
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < itemStacks.size() ? itemStacks.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public int size() {
        return itemStacks.size();
    }

    @Override
    public boolean isEmpty() {
        return itemStacks.stream().allMatch(ItemStack::isEmpty);
    }
}
