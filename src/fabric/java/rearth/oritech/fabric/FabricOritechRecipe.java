package rearth.oritech.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Fabric-native representation of Oritech's original item recipe JSON format.
 *
 * The JSON keys intentionally match Oritech's upstream data:
 * itemInputs, itemResults and time.
 */
public record FabricOritechRecipe(
        List<Ingredient> itemInputs,
        List<ItemStackTemplate> itemResults,
        int time,
        RecipeType<FabricOritechRecipe> recipeType
) implements Recipe<FabricOritechRecipeInput> {

    public FabricOritechRecipe {
        itemInputs = List.copyOf(itemInputs);
        itemResults = List.copyOf(itemResults);
        if (time < 1) {
            throw new IllegalArgumentException("Oritech recipe time must be at least one tick");
        }
    }

    public static MapCodec<FabricOritechRecipe> codec(RecipeType<FabricOritechRecipe> type) {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.CODEC.listOf().fieldOf("itemInputs").forGetter(FabricOritechRecipe::itemInputs),
                ItemStackTemplate.CODEC.listOf().fieldOf("itemResults").forGetter(FabricOritechRecipe::itemResults),
                Codec.INT.optionalFieldOf("time", 60).forGetter(FabricOritechRecipe::time)
        ).apply(instance, (inputs, results, time) -> new FabricOritechRecipe(inputs, results, time, type)));
    }

    @Override
    public boolean matches(FabricOritechRecipeInput input, Level level) {
        if (itemInputs.isEmpty()) {
            return input.isEmpty();
        }
        return findMatchingInputSlots(itemInputs, input.itemStacks()) != null;
    }

    @Override
    public ItemStack assemble(FabricOritechRecipeInput input) {
        return itemResults.isEmpty() ? ItemStack.EMPTY : itemResults.getFirst().create();
    }

    @Override
    public RecipeSerializer<? extends Recipe<FabricOritechRecipeInput>> getSerializer() {
        return FabricOritechRecipes.serializerFor(recipeType);
    }

    @Override
    public RecipeType<? extends Recipe<FabricOritechRecipeInput>> getType() {
        return recipeType;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public @Nullable RecipeBookCategory recipeBookCategory() {
        return null;
    }

    /**
     * Assign one item from an input slot to each ingredient.
     *
     * Backtracking is important: ingredient tags may overlap, and a broad tag
     * must not consume the only stack that can satisfy a later specific input.
     * Extra unrelated items in other slots are permitted, matching upstream
     * Oritech's recipe semantics.
     *
     * @return one source slot per ingredient, or null if the recipe does not fit
     */
    @Nullable
    public static int[] findMatchingInputSlots(List<Ingredient> ingredients, List<ItemStack> inputStacks) {
        int[] matchedSlots = new int[ingredients.size()];
        int[] remaining = inputStacks.stream().mapToInt(ItemStack::getCount).toArray();
        return assignIngredients(ingredients, inputStacks, remaining, matchedSlots, 0)
                ? matchedSlots
                : null;
    }

    private static boolean assignIngredients(
            List<Ingredient> ingredients,
            List<ItemStack> inputStacks,
            int[] remaining,
            int[] matchedSlots,
            int ingredientIndex
    ) {
        if (ingredientIndex >= ingredients.size()) {
            return true;
        }

        Ingredient ingredient = ingredients.get(ingredientIndex);
        for (int offset = 0; offset < inputStacks.size(); offset++) {
            int slot = (offset + ingredientIndex) % inputStacks.size();
            ItemStack stack = inputStacks.get(slot);
            if (remaining[slot] <= 0 || stack.isEmpty() || !ingredient.test(stack)) {
                continue;
            }

            remaining[slot]--;
            matchedSlots[ingredientIndex] = slot;
            if (assignIngredients(ingredients, inputStacks, remaining, matchedSlots, ingredientIndex + 1)) {
                return true;
            }
            remaining[slot]++;
        }

        return false;
    }
}
