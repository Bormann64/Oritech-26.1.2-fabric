package rearth.oritech.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;

/**
 * Serializable fluid output in the same shape as upstream Oritech:
 * { "amount": 500, "id": "oritech:still_diesel" }.
 */
public record FabricFluidStackTemplate(Identifier id, long amount) {
    public static final Codec<FabricFluidStackTemplate> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.STRING.xmap(Identifier::parse, Identifier::toString)
                            .fieldOf("id").forGetter(FabricFluidStackTemplate::id),
                    Codec.LONG.fieldOf("amount").forGetter(FabricFluidStackTemplate::amount)
            ).apply(instance, FabricFluidStackTemplate::new)
    );

    public FabricFluidStackTemplate {
        if (amount <= 0) {
            throw new IllegalArgumentException("Fluid output amount must be positive");
        }
    }

    public long amountDroplets() {
        return Math.multiplyExact(amount, FabricSizedFluidIngredient.DROPLETS_PER_MILLIBUCKET);
    }

    public FluidVariant create() {
        Fluid fluid = BuiltInRegistries.FLUID.getValue(id);
        if (fluid == null) {
            throw new IllegalStateException("Unknown fluid in Oritech recipe output: " + id);
        }
        return FluidVariant.of(fluid);
    }
}
