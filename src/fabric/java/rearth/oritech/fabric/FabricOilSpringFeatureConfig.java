package rearth.oritech.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

public record FabricOilSpringFeatureConfig(int number, Identifier blockId) implements FeatureConfiguration {
    public static final Codec<FabricOilSpringFeatureConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("number").forGetter(FabricOilSpringFeatureConfig::number),
            Identifier.CODEC.fieldOf("blockId").forGetter(FabricOilSpringFeatureConfig::blockId)
    ).apply(instance, FabricOilSpringFeatureConfig::new));
}
