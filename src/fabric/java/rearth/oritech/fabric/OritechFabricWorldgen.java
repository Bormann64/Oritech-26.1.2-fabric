package rearth.oritech.fabric;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;

public final class OritechFabricWorldgen {
    private OritechFabricWorldgen() {}

    public static void register() {
        // Register the three upstream custom feature serializers before the
        // datapack loads its configured_feature JSON documents.
        Registry.register(BuiltInRegistries.FEATURE, OritechFabric.id("resource_node"),
                new FabricResourceNodeFeature());
        Registry.register(BuiltInRegistries.FEATURE, OritechFabric.id("oil_spring"),
                new FabricOilSpringFeature());
        Registry.register(BuiltInRegistries.FEATURE, OritechFabric.id("uranium_patch"),
                new FabricUraniumPatchFeature());

        var overworld = BiomeSelectors.foundInOverworld();

        BiomeModifications.addFeature(overworld, GenerationStep.Decoration.UNDERGROUND_ORES,
                ResourceKey.create(Registries.PLACED_FEATURE, OritechFabric.id("ore_nickel")));
        BiomeModifications.addFeature(overworld, GenerationStep.Decoration.UNDERGROUND_ORES,
                ResourceKey.create(Registries.PLACED_FEATURE, OritechFabric.id("ore_platinum")));
        BiomeModifications.addFeature(BiomeSelectors.foundInTheEnd(), GenerationStep.Decoration.UNDERGROUND_ORES,
                ResourceKey.create(Registries.PLACED_FEATURE, OritechFabric.id("ore_platinum_end")));
        BiomeModifications.addFeature(overworld, GenerationStep.Decoration.UNDERGROUND_ORES,
                ResourceKey.create(Registries.PLACED_FEATURE, OritechFabric.id("ore_uranium")));
        BiomeModifications.addFeature(overworld, GenerationStep.Decoration.UNDERGROUND_ORES,
                ResourceKey.create(Registries.PLACED_FEATURE, OritechFabric.id("uranium_patch")));

        BiomeModifications.addFeature(overworld, GenerationStep.Decoration.TOP_LAYER_MODIFICATION,
                ResourceKey.create(Registries.PLACED_FEATURE, OritechFabric.id("resource_node_common")));
        BiomeModifications.addFeature(overworld, GenerationStep.Decoration.TOP_LAYER_MODIFICATION,
                ResourceKey.create(Registries.PLACED_FEATURE, OritechFabric.id("resource_node_rare")));
        BiomeModifications.addFeature(overworld, GenerationStep.Decoration.TOP_LAYER_MODIFICATION,
                ResourceKey.create(Registries.PLACED_FEATURE, OritechFabric.id("resource_node_other")));

        BiomeModifications.addFeature(overworld, GenerationStep.Decoration.LAKES,
                ResourceKey.create(Registries.PLACED_FEATURE, OritechFabric.id("oil_spring")));
        TagKey<Biome> desertPyramidBiomes = TagKey.create(Registries.BIOME,
                Identifier.fromNamespaceAndPath("minecraft", "has_structure/desert_pyramid"));
        BiomeModifications.addFeature(BiomeSelectors.tag(desertPyramidBiomes), GenerationStep.Decoration.LAKES,
                ResourceKey.create(Registries.PLACED_FEATURE, OritechFabric.id("oil_spring_desert")));
    }
}
