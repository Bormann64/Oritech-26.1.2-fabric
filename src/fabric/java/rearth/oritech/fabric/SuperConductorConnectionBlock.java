package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseEntityBlock;

public final class SuperConductorConnectionBlock extends SuperConductorBlock {
    public static final MapCodec<SuperConductorConnectionBlock> CODEC = simpleCodec(SuperConductorConnectionBlock::new);

    public SuperConductorConnectionBlock(Properties properties) {
        super(properties, true);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
