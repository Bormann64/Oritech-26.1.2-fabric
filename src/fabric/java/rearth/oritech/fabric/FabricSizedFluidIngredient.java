package rearth.oritech.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;

/**
 * Oritech's sized fluid ingredient, compatible with the original JSON format:
 * { "amount": 1000, "ingredient": "#c:oil" } or a direct fluid identifier.
 */
public record FabricSizedFluidIngredient(String ingredient, long amount) {
    /** Fabric Transfer uses 81,000 droplets per 1,000 mB bucket. */
    public static final long DROPLETS_PER_MILLIBUCKET = 81L;
    public static final Codec<FabricSizedFluidIngredient> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.STRING.fieldOf("ingredient").forGetter(FabricSizedFluidIngredient::ingredient),
                    Codec.LONG.fieldOf("amount").forGetter(FabricSizedFluidIngredient::amount)
            ).apply(instance, FabricSizedFluidIngredient::new)
    );

    public FabricSizedFluidIngredient {
        if (ingredient == null || ingredient.isBlank()) {
            throw new IllegalArgumentException("Fluid ingredient id or tag must not be blank");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Fluid ingredient amount must be positive");
        }
        String id = ingredient.startsWith("#") ? ingredient.substring(1) : ingredient;
        Identifier.parse(id);
    }

    public long requiredDroplets() {
        return Math.multiplyExact(amount, DROPLETS_PER_MILLIBUCKET);
    }

    public boolean test(FluidVariant variant) {
        if (variant == null || variant.isBlank()) return false;

        if (ingredient.startsWith("#")) {
            TagKey<Fluid> tag = TagKey.create(
                    Registries.FLUID,
                    Identifier.parse(ingredient.substring(1))
            );
            return variant.getFluid().builtInRegistryHolder().is(tag);
        }

        Identifier expected = Identifier.parse(ingredient);
        return expected.equals(BuiltInRegistries.FLUID.getKey(variant.getFluid()));
    }
}
