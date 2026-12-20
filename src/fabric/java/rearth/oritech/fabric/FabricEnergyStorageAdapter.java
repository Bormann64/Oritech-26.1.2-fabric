package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import team.reborn.energy.api.EnergyStorage;

import java.util.function.LongConsumer;
import java.util.function.LongSupplier;

/**
 * Transactional Team Reborn Energy view over an existing Oritech long-based
 * energy buffer. Limits are read dynamically so machine-specific rates remain
 * the source of truth instead of being duplicated in a second energy store.
 */
public final class FabricEnergyStorageAdapter extends SnapshotParticipant<Long> implements EnergyStorage {
    private final LongSupplier amount;
    private final LongConsumer setAmount;
    private final LongSupplier capacity;
    private final LongSupplier maxInsert;
    private final LongSupplier maxExtract;
    private final Runnable onCommit;

    public FabricEnergyStorageAdapter(
            LongSupplier amount,
            LongConsumer setAmount,
            LongSupplier capacity,
            LongSupplier maxInsert,
            LongSupplier maxExtract,
            Runnable onCommit
    ) {
        this.amount = amount;
        this.setAmount = setAmount;
        this.capacity = capacity;
        this.maxInsert = maxInsert;
        this.maxExtract = maxExtract;
        this.onCommit = onCommit;
    }

    @Override
    protected Long createSnapshot() {
        return amount.getAsLong();
    }

    @Override
    protected void readSnapshot(Long snapshot) {
        setAmount.accept(snapshot);
    }

    @Override
    protected void onFinalCommit() {
        onCommit.run();
    }

    @Override
    public boolean supportsInsertion() {
        return maxInsert.getAsLong() > 0L;
    }

    @Override
    public long insert(long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notNegative(maxAmount);
        long current = amount.getAsLong();
        long inserted = Math.min(maxAmount,
                Math.min(maxInsert.getAsLong(), Math.max(0L, capacity.getAsLong() - current)));
        if (inserted <= 0L) return 0L;

        updateSnapshots(transaction);
        setAmount.accept(current + inserted);
        return inserted;
    }

    @Override
    public boolean supportsExtraction() {
        return maxExtract.getAsLong() > 0L;
    }

    @Override
    public long extract(long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notNegative(maxAmount);
        long current = amount.getAsLong();
        long extracted = Math.min(maxAmount, Math.min(maxExtract.getAsLong(), current));
        if (extracted <= 0L) return 0L;

        updateSnapshots(transaction);
        setAmount.accept(current - extracted);
        return extracted;
    }

    @Override
    public long getAmount() {
        return amount.getAsLong();
    }

    @Override
    public long getCapacity() {
        return capacity.getAsLong();
    }
}
