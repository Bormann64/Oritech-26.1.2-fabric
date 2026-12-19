package rearth.oritech.fabric;

import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;

/** Public constructor bridge for Minecraft's protected LiquidBlock constructor. */
public final class OritechLiquidBlock extends LiquidBlock {
    public OritechLiquidBlock(FlowingFluid fluid, BlockBehaviour.Properties properties) {
        super(fluid, properties);
    }
}
