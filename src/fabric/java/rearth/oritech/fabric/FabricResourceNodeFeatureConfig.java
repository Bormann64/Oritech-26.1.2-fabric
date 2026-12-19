package rearth.oritech.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

import java.util.List;

public record FabricResourceNodeFeatureConfig(
        int nodeSize,
        int boulderRadius,
        List<FabricWeightedBlock> nodeOres,
        float nodeOreChance,
        List<FabricWeightedBlock> boulderOres,
        Identifier overlayBlock,
        int overlayHeight
) implements FeatureConfiguration {
    public static final Codec<FabricResourceNodeFeatureConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("nodeSize").forGetter(FabricResourceNodeFeatureConfig::nodeSize),
            Codec.INT.fieldOf("boulderRadius").forGetter(FabricResourceNodeFeatureConfig::boulderRadius),
            FabricWeightedBlock.CODEC.listOf().fieldOf("nodeOres").forGetter(FabricResourceNodeFeatureConfig::nodeOres),
            Codec.FLOAT.fieldOf("nodeOreChance").forGetter(FabricResourceNodeFeatureConfig::nodeOreChance),
            FabricWeightedBlock.CODEC.listOf().fieldOf("boulderOres").forGetter(FabricResourceNodeFeatureConfig::boulderOres),
            Identifier.CODEC.fieldOf("overlayBlock").forGetter(FabricResourceNodeFeatureConfig::overlayBlock),
            Codec.INT.fieldOf("overlayHeight").forGetter(FabricResourceNodeFeatureConfig::overlayHeight)
    ).apply(instance, FabricResourceNodeFeatureConfig::new));
}
