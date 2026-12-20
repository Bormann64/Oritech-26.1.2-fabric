package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.SimpleEnergyStorage;

import java.util.List;

public final class EnergyPipeBlockEntity extends BlockEntity implements FabricEnergyReceiver {
    public static final long CAPACITY = 25_000L;
    public static final long TRANSFER_PER_TICK = 25_000L;

    private static final Logger LOGGER = LoggerFactory.getLogger("Oritech/EnergyPipe");

    private final SimpleEnergyStorage energyStorage = new SimpleEnergyStorage(
            CAPACITY, TRANSFER_PER_TICK, TRANSFER_PER_TICK) {
        @Override
        protected void onFinalCommit() {
            EnergyPipeBlockEntity.this.setChanged();
        }
    };
    private final PipeTransferBackoff transferBackoff;
    private long cachedNetworkGeneration = Long.MIN_VALUE;
    private List<EnergyPipeNetworkCache.Target> cachedTargets = List.of();
    private int nextTargetIndex;

    private record TransferResult(long moved, boolean handlerMisbehaved, int nextTargetIndex) {}

    public EnergyPipeBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.ENERGY_PIPE_TYPE, pos, state);
        transferBackoff = new PipeTransferBackoff(100, 40, pos.hashCode());
    }

    public SimpleEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        if (maxReceive <= 0L) return 0L;
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = energyStorage.insert(maxReceive, transaction);
            if (inserted > 0L) transaction.commit();
            return inserted;
        }
    }

    public long getStoredEnergy() {
        return energyStorage.amount;
    }

    public void serverTick(ServerLevel level) {
        serverTick(level, level.getGameTime());
    }

    /**
     * Explicit time keeps the upstream 1-tick pipe cadence deterministic in GameTests.
     */
    public void serverTick(ServerLevel level, long gameTime) {
        if (energyStorage.amount <= 0L) {
            transferBackoff.reset();
            return;
        }
        if (!transferBackoff.shouldAttempt(gameTime, 1)) return;

        List<EnergyPipeNetworkCache.Target> targets = getCachedTargets(level);
        if (targets.isEmpty()) {
            transferBackoff.recordAttempt(gameTime, 1, false);
            return;
        }

        TransferResult result = transferSourceToNetwork(level, energyStorage, targets, nextTargetIndex);
        nextTargetIndex = result.nextTargetIndex();
        if (result.handlerMisbehaved()) {
            LOGGER.warn("Energy Pipe transaction rolled back after an energy handler mismatch at {}",
                    worldPosition);
            transferBackoff.recordAttempt(gameTime, 1, false);
            return;
        }

        transferBackoff.recordAttempt(gameTime, 1, result.moved() > 0L);
    }

    private List<EnergyPipeNetworkCache.Target> getCachedTargets(ServerLevel level) {
        EnergyPipeNetworkCache.NetworkSnapshot network =
                EnergyPipeNetworkCache.getNetworkSnapshot(level, worldPosition);
        if (cachedNetworkGeneration != network.generation()) {
            cachedNetworkGeneration = network.generation();
            cachedTargets = network.targets();
            nextTargetIndex = cachedTargets.isEmpty()
                    ? 0
                    : Math.floorMod(worldPosition.hashCode(), cachedTargets.size());
        }
        return cachedTargets;
    }

    /**
     * Transfers energy to every cached endpoint in one root transaction, rotating
     * the starting endpoint on each attempt. A target/source mismatch aborts all
     * prior inserts and extracts from this transfer cycle.
     */
    private TransferResult transferSourceToNetwork(
            ServerLevel level,
            EnergyStorage source,
            List<EnergyPipeNetworkCache.Target> targets,
            int startTargetIndex
    ) {
        int targetCount = targets.size();
        if (targetCount == 0) return new TransferResult(0L, false, 0);

        int nextStart = Math.floorMod(startTargetIndex + 1, targetCount);
        int lastSuccessfulTargetIndex = -1;
        long totalMoved = 0L;

        try (Transaction transaction = Transaction.openOuter()) {
            for (int i = 0; i < targetCount; i++) {
                long available = source.getAmount();
                if (available <= 0L) break;

                int targetIndex = (startTargetIndex + i) % targetCount;
                EnergyStorage target = targets.get(targetIndex).resolveStorage(level);
                if (target == null) continue;

                long inserted = target.insert(available, transaction);
                if (inserted < 0L || inserted > available) {
                    LOGGER.warn("Energy Pipe target handler violated insertion bounds at {}: inserted {}, available {}",
                            targets.get(targetIndex).machinePos(), inserted, available);
                    return new TransferResult(0L, true, nextStart);
                }
                if (inserted == 0L) continue;

                long extracted = source.extract(inserted, transaction);
                if (extracted != inserted) {
                    LOGGER.warn("Energy Pipe source handler mismatch at {}: target accepted {}, source extracted {}",
                            worldPosition, inserted, extracted);
                    return new TransferResult(0L, true, nextStart);
                }

                totalMoved += extracted;
                lastSuccessfulTargetIndex = targetIndex;
            }

            if (totalMoved > 0L) {
                transaction.commit();
                // Rejected targets do not receive an extra turn after a successful endpoint.
                nextStart = (lastSuccessfulTargetIndex + 1) % targetCount;
            }
        }

        return new TransferResult(totalMoved, false, nextStart);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("OritechEnergy", energyStorage.amount);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        energyStorage.amount = Math.max(0L, Math.min(CAPACITY, input.getLongOr("OritechEnergy", 0L)));
    }
}
