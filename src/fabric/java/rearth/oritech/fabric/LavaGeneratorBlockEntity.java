package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class LavaGeneratorBlockEntity extends FabricMultiblockGeneratorBlockEntity {
    public static final long FLUID_CAPACITY = 4L * FluidConstants.BUCKET;
    private static final long FLUID_PER_RECIPE = 100L * FluidConstants.BUCKET / 1000L;

    private final FabricFluidTank fluidTank = new FabricFluidTank(FLUID_CAPACITY, this::setChanged);
    private final FluidVariant lava = FluidVariant.of(Fluids.LAVA);
    private final FluidVariant sheolFire = FluidVariant.of(OritechFabricFluids.get("still_sheol_fire"));

    private final Storage<FluidVariant> inputStorage = new InsertionOnlyStorage<>() {
        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (!resource.equals(lava) && !resource.equals(sheolFire)) return 0;
            return fluidTank.insert(resource, maxAmount, transaction);
        }
    };

    public LavaGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.LAVA_GENERATOR_TYPE, pos, state);
    }

    public Storage<FluidVariant> getFluidStorage() {
        return inputStorage;
    }

    public long getStoredFluidAmount() {
        return fluidTank.amount;
    }

    public String getStoredFluidName() {
        return fluidTank.variant.isBlank() ? "empty" : fluidTank.variant.toString();
    }

    public long insertBucketFluid(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        return inputStorage.insert(resource, maxAmount, transaction);
    }

    @Override
    protected int consumeFuel(ServerLevel level) {
        FluidVariant input = fluidTank.variant;
        int duration;
        if (input.equals(lava)) duration = 120;
        else if (input.equals(sheolFire)) duration = 800;
        else return 0;

        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            long extracted = fluidTank.extract(input, FLUID_PER_RECIPE, transaction);
            if (extracted != FLUID_PER_RECIPE) return 0;
            transaction.commit();
        }
        return duration;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        fluidTank.write(output, "GeneratorFluid");
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        fluidTank.read(input, "GeneratorFluid");
    }
}
