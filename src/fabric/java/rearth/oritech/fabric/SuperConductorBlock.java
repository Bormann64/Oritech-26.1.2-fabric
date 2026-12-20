package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;

public class SuperConductorBlock extends EnergyPipeBlock {
    public static final MapCodec<SuperConductorBlock> CODEC = simpleCodec(SuperConductorBlock::new);

    public SuperConductorBlock(Properties properties) {
        this(properties, false);
    }

    protected SuperConductorBlock(Properties properties, boolean interfaceVariant) {
        super(properties, true, interfaceVariant);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }
}
