package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

import java.util.Collections;
import java.util.Iterator;

/**
 * Fabric Transfer API proxy around the inventory selected by an Item Filter.
 * Filtering is deliberately applied to insertion only; extraction is passed
 * through unchanged, matching the original Item Filter capability contract.
 */
public final class ItemFilterStorage implements Storage<ItemVariant> {
    private final ItemFilterBlockEntity owner;

    ItemFilterStorage(ItemFilterBlockEntity owner) {
        this.owner = owner;
    }

    public Storage<ItemVariant> getBackingStorage() {
        return owner.getBackingStorage();
    }

    @Override
    public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
        if (maxAmount <= 0 || !owner.allowsInsertion(resource)) return 0L;
        Storage<ItemVariant> backing = getBackingStorage();
        return backing == null ? 0L : backing.insert(resource, maxAmount, transaction);
    }

    @Override
    public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
        if (maxAmount <= 0) return 0L;
        Storage<ItemVariant> backing = getBackingStorage();
        return backing == null ? 0L : backing.extract(resource, maxAmount, transaction);
    }

    @Override
    public boolean supportsInsertion() {
        Storage<ItemVariant> backing = getBackingStorage();
        return backing != null && backing.supportsInsertion();
    }

    @Override
    public boolean supportsExtraction() {
        Storage<ItemVariant> backing = getBackingStorage();
        return backing != null && backing.supportsExtraction();
    }

    @Override
    public Iterator<StorageView<ItemVariant>> iterator() {
        Storage<ItemVariant> backing = getBackingStorage();
        return backing == null ? Collections.emptyIterator() : backing.iterator();
    }
}
