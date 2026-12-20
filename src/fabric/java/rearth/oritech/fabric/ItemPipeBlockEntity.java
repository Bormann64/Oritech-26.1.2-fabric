package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Buffered item relay for the first Fabric Oritech pipe tier.
 * Interface segments pull only from explicitly selected EXTRACT sides; buffered
 * items travel through the connected pipe graph to compatible non-extracting
 * inventory interfaces.
 */
public final class ItemPipeBlockEntity extends BlockEntity {
    // Upstream defaults from OritechConfig; Fabric config integration is still pending.
    public static final int TRANSFER_AMOUNT = 8;
    public static final int TRANSFER_INTERVAL_TICKS = 5;
    public static final int PIPE_IDLE_THRESHOLD_TICKS = 100;
    public static final int PIPE_MAX_IDLE_INTERVAL_TICKS = 40;
    public static final int MAX_NETWORK_NODES = ItemPipeNetworkCache.MAX_SEARCH_COUNT;
    private static final int EXTRACTION_WINDOW_THRESHOLD = 16;
    private static final int EXTRACTION_WINDOW_SIZE = 8;

    private final SimpleContainer inventory = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            ItemPipeBlockEntity.this.setChanged();
        }
    };
    private BlockPos lastSourcePos;
    private final PipeTransferBackoff transferBackoff;
    private BlockPos connectedBoosterPos;
    private PipeBoosterBlockEntity cachedBooster;
    private final java.util.EnumMap<Direction, Integer> extractionWindowStarts =
            new java.util.EnumMap<>(Direction.class);
    private long cachedNetworkGeneration = Long.MIN_VALUE;
    private List<ItemPipeNetworkCache.Target> cachedOrderedTargets = List.of();

    private record SourceTransferResult(long moved, boolean handlerMisbehaved) {}

    public ItemPipeBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.ITEM_PIPE_TYPE, pos, state);
        this.transferBackoff = new PipeTransferBackoff(
                PIPE_IDLE_THRESHOLD_TICKS, PIPE_MAX_IDLE_INTERVAL_TICKS, pos.hashCode());
    }

    public SimpleContainer getAutomationInventory() {
        return inventory;
    }

    void setConnectedBooster(BlockPos boosterPos) {
        connectedBoosterPos = boosterPos.immutable();
        cachedBooster = null;
    }

    void clearConnectedBooster(BlockPos boosterPos) {
        if (boosterPos.equals(connectedBoosterPos)) {
            connectedBoosterPos = null;
            cachedBooster = null;
        }
    }

    public boolean isBoostAvailable(ServerLevel level) {
        PipeBoosterBlockEntity booster = getConnectedBooster(level);
        return booster != null && booster.canUseBoost();
    }

    private PipeBoosterBlockEntity getConnectedBooster(ServerLevel level) {
        if (cachedBooster != null && cachedBooster.isRemoved()) {
            cachedBooster = null;
            connectedBoosterPos = null;
        }
        if (connectedBoosterPos == null) return null;
        if (cachedBooster == null) {
            if (level.getBlockEntity(connectedBoosterPos) instanceof PipeBoosterBlockEntity booster) {
                cachedBooster = booster;
            } else {
                connectedBoosterPos = null;
            }
        }
        return cachedBooster;
    }

    public void serverTick(ServerLevel level) {
        serverTick(level, level.getGameTime());
    }

    /**
     * Runs one logical pipe cycle at the supplied game time. The explicit-time
     * overload keeps interval/backoff behavior deterministic in GameTests.
     */
    public void serverTick(ServerLevel level, long gameTime) {
        BlockState interfaceState = level.getBlockState(worldPosition);
        ItemPipeConnectionBlock interfaceBlock =
                interfaceState.getBlock() instanceof ItemPipeConnectionBlock block ? block : null;
        boolean hasExtractSide = false;
        if (interfaceBlock != null) {
            for (Direction side : Direction.values()) {
                if (interfaceBlock.isSideExtracting(interfaceState, side)) {
                    hasExtractSide = true;
                    break;
                }
            }
        }

        PipeBoosterBlockEntity activeBooster = getConnectedBooster(level);
        boolean boosted = activeBooster != null && activeBooster.canUseBoost();
        int transferPeriod = boosted ? PipeBoosterBlockEntity.BOOST_TRANSFER_INTERVAL_TICKS
                : TRANSFER_INTERVAL_TICKS;
        int transferAmount = boosted ? PipeBoosterBlockEntity.BOOST_TRANSFER_AMOUNT : TRANSFER_AMOUNT;

        boolean hasBufferedItems = !inventory.getItem(0).isEmpty();
        if (!hasBufferedItems && !hasExtractSide) return;
        if (!transferBackoff.shouldAttempt(gameTime, transferPeriod)) return;

        List<ItemPipeNetworkCache.Target> targets = getOrderedTargets(level);
        boolean transferred = false;

        // Keep support for items already staged in old saves or legacy buffers,
        // but let one transfer budget flow across every available endpoint.
        if (hasBufferedItems) {
            if (!targets.isEmpty()) {
                Storage<ItemVariant> ownStorage = ContainerStorage.of(inventory, null);
                int remaining = transferAmount;
                long totalMoved = 0L;

                try (Transaction transaction = Transaction.openOuter()) {
                    for (ItemPipeNetworkCache.Target target : targets) {
                        if (remaining <= 0) break;
                        if (target.machinePos().equals(lastSourcePos)) continue;

                        Storage<ItemVariant> targetStorage = target.resolveStorage(level);
                        if (targetStorage == null) continue;

                        long moved = StorageUtil.move(
                                ownStorage,
                                targetStorage,
                                variant -> true,
                                remaining,
                                transaction);
                        if (moved > 0L) {
                            totalMoved += moved;
                            remaining -= (int) moved;
                        }
                    }

                    if (totalMoved > 0L) transaction.commit();
                }

                if (totalMoved > 0L) {
                    if (inventory.getItem(0).isEmpty()) lastSourcePos = null;
                    inventory.setChanged();
                    transferred = true;
                    if (boosted) activeBooster.consumeBoost();
                }
            }
        } else if (interfaceBlock != null) {
            // The upstream pipe processes each selected machine source in its
            // own root transaction. One source cannot consume another source's
            // transfer budget, and every slot/resource from that source is
            // distributed before the transaction is committed.
            for (Direction side : Direction.values()) {
                if (!interfaceBlock.isSideExtracting(interfaceState, side)) continue;
                if (targets.isEmpty()) break;

                BlockPos sourcePos = worldPosition.relative(side);
                if (level.getBlockEntity(sourcePos) instanceof ItemPipeBlockEntity) continue;

                Storage<ItemVariant> source = ItemStorage.SIDED.find(
                        level, sourcePos, side.getOpposite());
                if (source == null) continue;

                SourceTransferResult result = transferSourceToNetwork(
                        level, sourcePos, source, side, targets, transferAmount);
                if (result.handlerMisbehaved()) {
                    OritechFabric.LOGGER.warn(
                            "Item Pipe source transaction was rolled back after a handler mismatch. Source: {}, pipe: {}",
                            sourcePos, worldPosition);
                    transferBackoff.recordAttempt(gameTime, transferPeriod, transferred);
                    return;
                }

                if (result.moved() > 0L) {
                    transferred = true;
                    setChanged();
                    if (boosted) activeBooster.consumeBoost();
                }
            }
        }

        transferBackoff.recordAttempt(gameTime, transferPeriod, transferred);
    }

    /**
     * Gets the network's shared target snapshot and orders endpoints by distance
     * from this interface, matching the upstream ItemPipeInterfaceEntity policy.
     */
    private List<ItemPipeNetworkCache.Target> getOrderedTargets(ServerLevel level) {
        ItemPipeNetworkCache.NetworkSnapshot network =
                ItemPipeNetworkCache.getNetworkSnapshot(level, worldPosition);
        if (cachedNetworkGeneration != network.generation()) {
            cachedNetworkGeneration = network.generation();
            cachedOrderedTargets = network.targets().stream()
                    .sorted(Comparator.comparingInt(
                            target -> target.machinePos().distManhattan(worldPosition)))
                    .toList();
        }
        return cachedOrderedTargets;
    }

    private SourceTransferResult transferSourceToNetwork(
            ServerLevel level,
            BlockPos sourcePos,
            Storage<ItemVariant> source,
            Direction sourceSide,
            List<ItemPipeNetworkCache.Target> targets,
            int transferAmount
    ) {
        // Item Filter is an insertion gate in front of an existing inventory.
        // When a pipe extracts through it, unwrap the backend so SlottedStorage
        // windows and the upstream source-side extraction behavior are preserved.
        if (source instanceof ItemFilterStorage filterStorage) {
            source = filterStorage.getBackingStorage();
            if (source == null) return new SourceTransferResult(0L, false);
        }

        if (source instanceof SlottedStorage<?> rawSlottedSource) {
            @SuppressWarnings("unchecked")
            SlottedStorage<ItemVariant> slottedSource =
                    (SlottedStorage<ItemVariant>) rawSlottedSource;
            return transferSlottedSource(
                    level, sourcePos, slottedSource, sourceSide, targets, transferAmount);
        }

        // Aggregate Storage implementations do not expose slot indices, so
        // they retain full inventory coverage but cannot use the eight-slot scan.
        extractionWindowStarts.remove(sourceSide);
        return transferAggregateSource(level, sourcePos, source, targets, transferAmount);
    }

    private SourceTransferResult transferSlottedSource(
            ServerLevel level,
            BlockPos sourcePos,
            SlottedStorage<ItemVariant> source,
            Direction sourceSide,
            List<ItemPipeNetworkCache.Target> targets,
            int transferAmount
    ) {
        int slotCount = source.getSlotCount();
        boolean windowedExtraction = slotCount > EXTRACTION_WINDOW_THRESHOLD;
        int firstSlot = 0;
        int lastSlot = slotCount;

        if (windowedExtraction) {
            firstSlot = extractionWindowStarts.getOrDefault(sourceSide, 0);
            if (firstSlot >= slotCount) firstSlot = 0;
            lastSlot = Math.min(firstSlot + EXTRACTION_WINDOW_SIZE, slotCount);
        } else {
            extractionWindowStarts.remove(sourceSide);
        }

        long totalMoved = 0L;
        try (Transaction transaction = Transaction.openOuter()) {
            int machineMoveCapacity = transferAmount;

            for (int slotIndex = firstSlot;
                 slotIndex < lastSlot && machineMoveCapacity > 0;
                 slotIndex++) {
                var sourceSlot = source.getSlot(slotIndex);
                ItemVariant resource = sourceSlot.getResource();
                if (resource.isBlank()) continue;

                long available;
                try (Transaction simulation = transaction.openNested()) {
                    available = sourceSlot.extract(resource, machineMoveCapacity, simulation);
                }
                if (available < 0L || available > machineMoveCapacity) {
                    OritechFabric.LOGGER.warn(
                            "Item Pipe source simulation violated extraction bounds at {}: available {}, requested {}. Pipe: {}",
                            sourcePos, available, machineMoveCapacity, worldPosition);
                    return new SourceTransferResult(0L, true);
                }
                if (available == 0L) continue;

                long remaining = available;
                for (ItemPipeNetworkCache.Target target : targets) {
                    if (remaining <= 0L || machineMoveCapacity <= 0) break;

                    Storage<ItemVariant> targetStorage = target.resolveStorage(level);
                    if (targetStorage == null) continue;

                    long inserted = targetStorage.insert(resource, remaining, transaction);
                    if (inserted < 0L || inserted > remaining) {
                        OritechFabric.LOGGER.warn(
                                "Item Pipe target handler violated insertion bounds at {}: inserted {}, requested {}. Source: {}",
                                target.machinePos(), inserted, remaining, sourcePos);
                        return new SourceTransferResult(0L, true);
                    }
                    if (inserted <= 0L) continue;

                    long extracted = sourceSlot.extract(resource, inserted, transaction);
                    if (extracted != inserted) {
                        OritechFabric.LOGGER.warn(
                                "Item Pipe source handler misbehaved at {}: targets accepted {}, source extracted {}. Pipe: {}",
                                sourcePos, inserted, extracted, worldPosition);
                        return new SourceTransferResult(0L, true);
                    }

                    remaining -= inserted;
                    machineMoveCapacity -= (int) inserted;
                    totalMoved += inserted;
                }
            }

            if (totalMoved > 0L) transaction.commit();
        }

        // A successful window stays selected. Only an entirely unsuccessful
        // pass advances to the next eight slots, wrapping at the end.
        if (totalMoved <= 0L && windowedExtraction) {
            extractionWindowStarts.put(
                    sourceSide, lastSlot >= slotCount ? 0 : lastSlot);
        }

        return new SourceTransferResult(totalMoved, false);
    }

    private SourceTransferResult transferAggregateSource(
            ServerLevel level,
            BlockPos sourcePos,
            Storage<ItemVariant> source,
            List<ItemPipeNetworkCache.Target> targets,
            int transferAmount
    ) {
        long totalMoved = 0L;
        try (Transaction transaction = Transaction.openOuter()) {
            int machineMoveCapacity = transferAmount;
            Set<ItemVariant> visitedResources = new HashSet<>();

            for (var view : source) {
                if (machineMoveCapacity <= 0) break;
                ItemVariant resource = view.getResource();
                if (resource.isBlank() || !visitedResources.add(resource)) continue;

                long available;
                try (Transaction simulation = transaction.openNested()) {
                    available = source.extract(resource, machineMoveCapacity, simulation);
                }
                if (available < 0L || available > machineMoveCapacity) {
                    OritechFabric.LOGGER.warn(
                            "Item Pipe aggregate source simulation violated extraction bounds at {}: available {}, requested {}. Pipe: {}",
                            sourcePos, available, machineMoveCapacity, worldPosition);
                    return new SourceTransferResult(0L, true);
                }
                if (available == 0L) continue;

                long remaining = available;
                for (ItemPipeNetworkCache.Target target : targets) {
                    if (remaining <= 0L || machineMoveCapacity <= 0) break;

                    Storage<ItemVariant> targetStorage = target.resolveStorage(level);
                    if (targetStorage == null) continue;

                    long inserted = targetStorage.insert(resource, remaining, transaction);
                    if (inserted < 0L || inserted > remaining) {
                        OritechFabric.LOGGER.warn(
                                "Item Pipe target handler violated insertion bounds at {}: inserted {}, requested {}. Source: {}",
                                target.machinePos(), inserted, remaining, sourcePos);
                        return new SourceTransferResult(0L, true);
                    }
                    if (inserted <= 0L) continue;

                    long extracted = source.extract(resource, inserted, transaction);
                    if (extracted != inserted) {
                        OritechFabric.LOGGER.warn(
                                "Item Pipe source handler misbehaved at {}: targets accepted {}, source extracted {}. Pipe: {}",
                                sourcePos, inserted, extracted, worldPosition);
                        return new SourceTransferResult(0L, true);
                    }

                    remaining -= inserted;
                    machineMoveCapacity -= (int) inserted;
                    totalMoved += inserted;
                }
            }

            if (totalMoved > 0L) transaction.commit();
        }

        return new SourceTransferResult(totalMoved, false);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Contents", ItemStack.OPTIONAL_CODEC, inventory.getItem(0));
        output.putBoolean("HasLastSource", lastSourcePos != null);
        if (lastSourcePos != null) output.putLong("LastSourcePos", lastSourcePos.asLong());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        inventory.setItem(0, input.read("Contents", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        lastSourcePos = input.getBooleanOr("HasLastSource", false)
                ? BlockPos.of(input.getLongOr("LastSourcePos", 0L))
                : null;
    }
}
