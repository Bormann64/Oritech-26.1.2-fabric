package rearth.oritech.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

public record FabricUraniumPatchFeatureConfig(int number, Identifier blockId, Identifier crystalId)
        implements FeatureConfiguration {
    public static final Codec<FabricUraniumPatchFeatureConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("number").forGetter(FabricUraniumPatchFeatureConfig::number),
            Identifier.CODEC.fieldOf("blockId").forGetter(FabricUraniumPatchFeatureConfig::blockId),
            Identifier.CODEC.fieldOf("crystalId").forGetter(FabricUraniumPatchFeatureConfig::crystalId)
    ).apply(instance, FabricUraniumPatchFeatureConfig::new));
}
