package rearth.oritech.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

import java.util.List;

public record FabricWeightedBlock(Identifier block, int weight, boolean required, List<Identifier> requiresAny) {
    public static final Codec<FabricWeightedBlock> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("block").forGetter(FabricWeightedBlock::block),
            Codec.intRange(1, 1000).optionalFieldOf("weight", 1).forGetter(FabricWeightedBlock::weight),
            Codec.BOOL.optionalFieldOf("required", true).forGetter(FabricWeightedBlock::required),
            Identifier.CODEC.listOf().optionalFieldOf("requiresAny", List.of()).forGetter(FabricWeightedBlock::requiresAny)
    ).apply(instance, FabricWeightedBlock::new));
}
