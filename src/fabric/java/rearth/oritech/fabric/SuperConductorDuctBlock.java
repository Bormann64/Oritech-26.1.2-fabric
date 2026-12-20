package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;

public final class SuperConductorDuctBlock extends EnergyPipeDuctBlock {
    public static final MapCodec<SuperConductorDuctBlock> CODEC = simpleCodec(SuperConductorDuctBlock::new);

    public SuperConductorDuctBlock(Properties properties) {
        super(properties, true);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }
}
