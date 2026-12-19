package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Fabric registry adapters for the existing Oritech recipe type identifiers.
 *
 * Foundry and Assembler are enabled first. Other upstream recipe types will be
 * added as their machine adapters (including fluid ingredients) are completed.
 */
public final class FabricOritechRecipes {
    private static final Map<String, RecipeType<FabricOritechRecipe>> TYPES = new HashMap<>();
    private static final Map<RecipeType<FabricOritechRecipe>, RecipeSerializer<FabricOritechRecipe>> SERIALIZERS =
            new HashMap<>();

    private FabricOritechRecipes() {}

    public static void register() {
        if (!TYPES.isEmpty()) {
            return;
        }

        registerType("foundry");
        registerType("assembler");
        registerType("pulverizer");
    }

    private static void registerType(String path) {
        Identifier id = OritechFabric.id(path);

        RecipeType<FabricOritechRecipe> type = Registry.register(
                BuiltInRegistries.RECIPE_TYPE,
                id,
                new RecipeType<>() {}
        );

        MapCodec<FabricOritechRecipe> codec = FabricOritechRecipe.codec(type);
        RecipeSerializer<FabricOritechRecipe> serializer = Registry.register(
                BuiltInRegistries.RECIPE_SERIALIZER,
                id,
                new RecipeSerializer<>(
                        codec,
                        ByteBufCodecs.fromCodecWithRegistries(codec.codec())
                )
        );

        TYPES.put(path, type);
        SERIALIZERS.put(type, serializer);

        // Keep machine recipes available to client-side recipe viewers such as EMI.
        RecipeSynchronization.synchronizeRecipeSerializer(serializer);
    }

    public static RecipeType<FabricOritechRecipe> type(String path) {
        return Objects.requireNonNull(TYPES.get(path), "Unregistered Oritech Fabric recipe type: " + path);
    }

    public static RecipeSerializer<FabricOritechRecipe> serializerFor(RecipeType<FabricOritechRecipe> type) {
        return Objects.requireNonNull(SERIALIZERS.get(type), "No Oritech Fabric serializer for recipe type " + type);
    }
}
