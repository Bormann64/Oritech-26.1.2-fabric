package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import team.reborn.energy.api.base.SimpleEnergyStorage;

/**
 * Server-side Pipe Booster: discovers an Item Pipe or Fluid Pipe endpoint behind
 * its facing and provides the upstream energy budget and boost-consumption rules.
 */
public final class PipeBoosterBlockEntity extends BlockEntity implements FabricEnergyReceiver {
    public static final long ENERGY_CAPACITY = 50_000L;
    public static final long MAX_ENERGY_RECEIVE_PER_OPERATION = 4_000L;
    public static final long BOOST_ENERGY_COST = 32L;
    public static final int BOOST_TRANSFER_AMOUNT = 64;
    public static final int BOOST_TRANSFER_INTERVAL_TICKS = 1;

    private final SimpleEnergyStorage energyStorage = new SimpleEnergyStorage(
            ENERGY_CAPACITY, MAX_ENERGY_RECEIVE_PER_OPERATION, 0L) {
        @Override
        protected void onFinalCommit() {
            PipeBoosterBlockEntity.this.setChanged();
        }
    };

    private BlockPos connectedPipePos;

    public PipeBoosterBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.PIPE_BOOSTER_TYPE, pos, state);
    }

    public SimpleEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    /**
     * Bridge for Oritech's existing energy-pipe/generator network. The same
     * 4,000-per-operation limit applies as for external Team Reborn providers.
     */
    @Override
    public long receiveEnergy(long maxReceive) {
        if (maxReceive <= 0) return 0L;
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = energyStorage.insert(maxReceive, transaction);
            if (inserted > 0) transaction.commit();
            return inserted;
        }
    }

    public long getStoredEnergy() {
        return energyStorage.amount;
    }

    public boolean canUseBoost() {
        return energyStorage.amount >= BOOST_ENERGY_COST;
    }

    /**
     * Consume exactly one upstream boost charge. Failed transfers must not call this method.
     */
    public boolean consumeBoost() {
        if (!canUseBoost()) return false;
        energyStorage.amount -= BOOST_ENERGY_COST;
        setChanged();
        return true;
    }

    public void serverTick(ServerLevel level) {
        serverTick(level, level.getGameTime());
    }

    /**
     * The original block validates its rear-facing pipe periodically using the
     * same bit-mask cadence. The explicit time overload is deterministic in GameTests.
     */
    public void serverTick(ServerLevel level, long gameTime) {
        if ((gameTime & 25L) != 0L) return;

        BlockState state = level.getBlockState(worldPosition);
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        BlockPos targetPos = PipeBoosterBlock.getTargetPipePos(worldPosition, facing);
        BlockEntity candidate = level.getBlockEntity(targetPos);
        if (candidate instanceof ItemPipeBlockEntity itemPipe
                && level.getBlockState(targetPos).getBlock() instanceof ItemPipeConnectionBlock) {
            if (connectedPipePos != null && !connectedPipePos.equals(targetPos)) disconnectFromPipe(level);
            itemPipe.setConnectedBooster(worldPosition);
            connectedPipePos = targetPos.immutable();
        } else if (candidate instanceof FluidPipeBlockEntity fluidPipe) {
            if (connectedPipePos != null && !connectedPipePos.equals(targetPos)) disconnectFromPipe(level);
            fluidPipe.setConnectedBooster(worldPosition);
            connectedPipePos = targetPos.immutable();
        } else {
            disconnectFromPipe(level);
        }
    }

    private void disconnectFromPipe(ServerLevel level) {
        if (connectedPipePos != null) {
            BlockEntity pipe = level.getBlockEntity(connectedPipePos);
            if (pipe instanceof ItemPipeBlockEntity itemPipe) {
                itemPipe.clearConnectedBooster(worldPosition);
            } else if (pipe instanceof FluidPipeBlockEntity fluidPipe) {
                fluidPipe.clearConnectedBooster(worldPosition);
            }
        }
        connectedPipePos = null;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("energy_stored", energyStorage.amount);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        energyStorage.amount = Math.clamp(input.getLongOr("energy_stored", 0L), 0L, ENERGY_CAPACITY);
    }
}
