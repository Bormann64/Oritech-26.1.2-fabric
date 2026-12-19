package rearth.oritech.fabric;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.GenerationStep;

public final class OritechFabricWorldgen {
    private OritechFabricWorldgen() {}

    public static void register() {
        // Reuse Oritech's original configured/placed feature JSON. The
        // configured features keep the upstream vein sizes, targets and
        // height ranges; Fabric injects them into Overworld ore generation.
        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld(),
                GenerationStep.Decoration.UNDERGROUND_ORES,
                ResourceKey.create(Registries.PLACED_FEATURE, OritechFabric.id("ore_nickel")));

        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld(),
                GenerationStep.Decoration.UNDERGROUND_ORES,
                ResourceKey.create(Registries.PLACED_FEATURE, OritechFabric.id("ore_platinum")));

        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld(),
                GenerationStep.Decoration.UNDERGROUND_ORES,
                ResourceKey.create(Registries.PLACED_FEATURE, OritechFabric.id("ore_uranium")));
    }
}
