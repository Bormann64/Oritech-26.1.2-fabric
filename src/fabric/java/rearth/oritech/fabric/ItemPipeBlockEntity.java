package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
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

    private final SimpleContainer inventory = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            ItemPipeBlockEntity.this.setChanged();
        }
    };
    private BlockPos lastSourcePos;
    private final PipeTransferBackoff transferBackoff;

    private record Endpoint(BlockPos pos, Storage<ItemVariant> storage) {}

    public ItemPipeBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.ITEM_PIPE_TYPE, pos, state);
        this.transferBackoff = new PipeTransferBackoff(
                PIPE_IDLE_THRESHOLD_TICKS, PIPE_MAX_IDLE_INTERVAL_TICKS, pos.hashCode());
    }

    public SimpleContainer getAutomationInventory() {
        return inventory;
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

        boolean hasBufferedItems = !inventory.getItem(0).isEmpty();
        if (!hasBufferedItems && !hasExtractSide) return;
        if (!transferBackoff.shouldAttempt(gameTime, TRANSFER_INTERVAL_TICKS)) return;

        boolean transferred = false;
        if (hasBufferedItems) {
            Storage<ItemVariant> ownStorage = ContainerStorage.of(inventory, null);
            for (Endpoint endpoint : findEndpoints(level)) {
                if (endpoint.pos().equals(lastSourcePos)) continue;

                long moved = StorageUtil.move(
                        ownStorage,
                        endpoint.storage(),
                        variant -> true,
                        TRANSFER_AMOUNT,
                        null);
                if (moved > 0) {
                    if (inventory.getItem(0).isEmpty()) lastSourcePos = null;
                    inventory.setChanged();
                    transferred = true;
                    break;
                }
            }
        } else if (interfaceBlock != null && !findEndpoints(level).isEmpty()) {
            // Do not extract into the local buffer if the network has no output inventory.
            for (Direction side : Direction.values()) {
                if (!interfaceBlock.isSideExtracting(interfaceState, side)) continue;

                BlockPos sourcePos = worldPosition.relative(side);
                if (level.getBlockEntity(sourcePos) instanceof ItemPipeBlockEntity) continue;

                Storage<ItemVariant> source = ItemStorage.SIDED.find(
                        level, sourcePos, side.getOpposite());
                if (source == null) continue;

                long moved = StorageUtil.move(
                        source,
                        ContainerStorage.of(inventory, null),
                        variant -> true,
                        TRANSFER_AMOUNT,
                        null);
                if (moved > 0) {
                    lastSourcePos = sourcePos.immutable();
                    inventory.setChanged();
                    transferred = true;
                    break;
                }
            }
        }

        transferBackoff.recordAttempt(gameTime, TRANSFER_INTERVAL_TICKS, transferred);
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
