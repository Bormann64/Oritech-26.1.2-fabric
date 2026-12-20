package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

import java.util.List;

/**
 * Immutable snapshot of the item slots supplied to an Oritech machine recipe.
 */
public record FabricOritechRecipeInput(
        List<ItemStack> itemStacks,
        FluidVariant fluidVariant,
        long fluidAmount
) implements RecipeInput {
    public FabricOritechRecipeInput(List<ItemStack> itemStacks) {
        this(itemStacks, FluidVariant.blank(), 0L);
    }

    public FabricOritechRecipeInput {
        itemStacks = List.copyOf(itemStacks);
        fluidVariant = fluidVariant == null ? FluidVariant.blank() : fluidVariant;
        fluidAmount = Math.max(0L, fluidAmount);
        if (fluidVariant.isBlank()) fluidAmount = 0L;
    }

    public boolean itemsEmpty() {
        return itemStacks.stream().allMatch(ItemStack::isEmpty);
    }

    public boolean fluidEmpty() {
        return fluidVariant.isBlank() || fluidAmount <= 0L;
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
        return itemsEmpty() && fluidEmpty();
    }
}
