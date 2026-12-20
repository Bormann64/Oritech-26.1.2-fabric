package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseEntityBlock;

public final class EnergyPipeConnectionBlock extends EnergyPipeBlock {
    public static final MapCodec<EnergyPipeConnectionBlock> CODEC = simpleCodec(EnergyPipeConnectionBlock::new);

    public EnergyPipeConnectionBlock(Properties properties) {
        super(properties, false, true);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
