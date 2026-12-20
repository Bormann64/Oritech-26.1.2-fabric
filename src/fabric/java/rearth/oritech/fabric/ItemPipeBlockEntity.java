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

import java.util.ArrayDeque;
import java.util.ArrayList;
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
    public static final int MAX_NETWORK_NODES = 512;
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

    private record Endpoint(BlockPos pos, Storage<ItemVariant> storage) {}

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

        boolean transferred = false;
        if (hasBufferedItems) {
            Storage<ItemVariant> ownStorage = ContainerStorage.of(inventory, null);
            for (Endpoint endpoint : findEndpoints(level)) {
                if (endpoint.pos().equals(lastSourcePos)) continue;

                long moved = StorageUtil.move(
                        ownStorage,
                        endpoint.storage(),
                        variant -> true,
                        transferAmount,
                        null);
                if (moved > 0) {
                    if (inventory.getItem(0).isEmpty()) lastSourcePos = null;
                    inventory.setChanged();
                    transferred = true;
                    // Charge only for a successful insertion into the actual network destination.
                    if (boosted) activeBooster.consumeBoost();
                    break;
                }
            }
        } else if (interfaceBlock != null && !findEndpoints(level).isEmpty()) {
            // Do not extract into the local buffer if the network has no output inventory.
            Storage<ItemVariant> bufferStorage = ContainerStorage.of(inventory, null);
            for (Direction side : Direction.values()) {
                if (!interfaceBlock.isSideExtracting(interfaceState, side)) continue;

                BlockPos sourcePos = worldPosition.relative(side);
                if (level.getBlockEntity(sourcePos) instanceof ItemPipeBlockEntity) continue;

                Storage<ItemVariant> source = ItemStorage.SIDED.find(
                        level, sourcePos, side.getOpposite());
                if (source == null) continue;

                long moved;
                if (source instanceof SlottedStorage<?> rawSlottedSource) {
                    @SuppressWarnings("unchecked")
                    SlottedStorage<ItemVariant> slottedSource =
                            (SlottedStorage<ItemVariant>) rawSlottedSource;
                    moved = extractFromSlottedSource(slottedSource, side, bufferStorage, transferAmount);
                } else {
                    // Some Fabric item providers expose only an aggregate Storage.
                    // Keep those inventories functional, but windowing is only possible
                    // when the provider exposes indexed slots.
                    extractionWindowStarts.remove(side);
                    moved = StorageUtil.move(
                            source, bufferStorage, variant -> true, transferAmount, null);
                }

                if (moved > 0) {
                    lastSourcePos = sourcePos.immutable();
                    inventory.setChanged();
                    transferred = true;
                    break;
                }
            }
        }

        transferBackoff.recordAttempt(gameTime, transferPeriod, transferred);
    }

    private long extractFromSlottedSource(
            SlottedStorage<ItemVariant> source,
            Direction sourceSide,
            Storage<ItemVariant> bufferStorage,
            int transferAmount) {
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

        long moved = 0;
        try (Transaction transaction = Transaction.openOuter()) {
            for (int slotIndex = firstSlot;
                 slotIndex < lastSlot && moved < transferAmount;
                 slotIndex++) {
                moved += StorageUtil.move(
                        source.getSlot(slotIndex),
                        bufferStorage,
                        variant -> true,
                        transferAmount - moved,
                        transaction);
            }

            if (moved > 0) {
                transaction.commit();
            }
        }

        // Match the upstream rule: a successful window stays selected; only a
        // completely unsuccessful window advances, wrapping at the end.
        if (moved <= 0 && windowedExtraction) {
            extractionWindowStarts.put(
                    sourceSide, lastSlot >= slotCount ? 0 : lastSlot);
        }

        return moved;
    }

    private List<Endpoint> findEndpoints(ServerLevel level) {
        ArrayList<Endpoint> endpoints = new ArrayList<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();

        queue.add(worldPosition);
        visited.add(worldPosition);

        while (!queue.isEmpty() && visited.size() <= MAX_NETWORK_NODES) {
            BlockPos current = queue.removeFirst();

            for (Direction side : Direction.values()) {
                BlockPos neighborPos = current.relative(side);
                if (!visited.add(neighborPos)) continue;

                if (level.getBlockEntity(neighborPos) instanceof ItemPipeBlockEntity
                        || level.getBlockState(neighborPos).getBlock() instanceof ItemPipeDuctBlock) {
                    queue.addLast(neighborPos);
                    continue;
                }

                Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, neighborPos, side.getOpposite());
                if (storage != null) {
                    BlockState pipeState = level.getBlockState(current);
                    if (pipeState.getBlock() instanceof ItemPipeConnectionBlock interfaceBlock
                            && interfaceBlock.isSideExtracting(pipeState, side)) {
                        continue;
                    }
                    endpoints.add(new Endpoint(neighborPos, storage));
                }
            }
        }

        return endpoints;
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
