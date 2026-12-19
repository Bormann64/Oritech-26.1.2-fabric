package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

/**
 * Native Minecraft flowing-fluid implementation used by the Fabric port.
 * Each Oritech fluid has a source and flowing variant, a LiquidBlock and a
 * regular bucket item, so vanilla buckets and Fabric Transfer API see it as
 * a real registered fluid rather than a fake item-only resource.
 */
abstract class OritechFabricFlowingFluid extends FlowingFluid {
    private final Identifier sourceId;
    private final Identifier flowingId;
    private final Identifier blockId;
    private final Identifier bucketId;
    private final int tickDelay;
    private final int slopeDistance;
    private final int dropOff;
    private final float resistance;

    OritechFabricFlowingFluid(Identifier sourceId, Identifier flowingId, Identifier blockId,
                             Identifier bucketId, int tickDelay, int slopeDistance,
                             int dropOff, float resistance) {
        this.sourceId = sourceId;
        this.flowingId = flowingId;
        this.blockId = blockId;
        this.bucketId = bucketId;
        this.tickDelay = tickDelay;
        this.slopeDistance = slopeDistance;
        this.dropOff = dropOff;
        this.resistance = resistance;
    }

    static final class Source extends OritechFabricFlowingFluid {
        Source(Identifier sourceId, Identifier flowingId, Identifier blockId, Identifier bucketId,
               int tickDelay, int slopeDistance, int dropOff, float resistance) {
            super(sourceId, flowingId, blockId, bucketId, tickDelay, slopeDistance, dropOff, resistance);
            registerDefaultState(defaultFluidState().setValue(FALLING, false));
        }

        @Override
        public FluidState getFlowing(int amount, boolean falling) {
            return super.getFlowing(amount, falling);
        }

        @Override
        public boolean isSource(FluidState state) {
            return true;
        }

        @Override
        public int getAmount(FluidState state) {
            return 8;
        }
    }

    static final class Flowing extends OritechFabricFlowingFluid {
        Flowing(Identifier sourceId, Identifier flowingId, Identifier blockId, Identifier bucketId,
                int tickDelay, int slopeDistance, int dropOff, float resistance) {
            super(sourceId, flowingId, blockId, bucketId, tickDelay, slopeDistance, dropOff, resistance);
            registerDefaultState(defaultFluidState().setValue(LEVEL, 7).setValue(FALLING, false));
        }

        @Override
        protected void createFluidStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.material.Fluid, net.minecraft.world.level.material.FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public boolean isSource(FluidState state) {
            return false;
        }

        @Override
        public int getAmount(FluidState state) {
            return state.getValue(LEVEL);
        }
    }

    @Override
    public Item getBucket() {
        return BuiltInRegistries.ITEM.getValue(bucketId);
    }

    @Override
    public Fluid getFlowing() {
        return BuiltInRegistries.FLUID.getValue(flowingId);
    }

    @Override
    public Fluid getSource() {
        return BuiltInRegistries.FLUID.getValue(sourceId);
    }

    @Override
    protected boolean canConvertToSource(ServerLevel level) {
        return false;
    }

    @Override
    protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        // Oritech's industrial fluids do not destroy ordinary blocks on flow.
    }

    @Override
    protected int getSlopeFindDistance(LevelReader level) {
        return slopeDistance;
    }

    @Override
    protected int getDropOff(LevelReader level) {
        return dropOff;
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return tickDelay;
    }

    @Override
    protected float getExplosionResistance() {
        return resistance;
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos,
                                        Fluid other, Direction direction) {
        return direction == Direction.DOWN && !other.isSame(this);
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
        Block block = BuiltInRegistries.BLOCK.getValue(blockId);
        return block.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }
}
