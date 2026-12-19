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
 * Each segment extracts from adjacent inventories and routes its buffer
 * through the connected pipe graph to the first compatible inventory.
 */
public final class ItemPipeBlockEntity extends BlockEntity {
    public static final int TRANSFER_PER_TICK = 16;
    public static final int MAX_NETWORK_NODES = 512;

    private final SimpleContainer inventory = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            ItemPipeBlockEntity.this.setChanged();
        }
    };
    private BlockPos lastSourcePos;

    private record Endpoint(BlockPos pos, Direction side, Storage<ItemVariant> storage) {}

    public ItemPipeBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.ITEM_PIPE_TYPE, pos, state);
    }

    public SimpleContainer getAutomationInventory() {
        return inventory;
    }

    public void serverTick(ServerLevel level) {
        ItemStackAccess:
        {
            if (!inventory.getItem(0).isEmpty()) {
                for (Endpoint endpoint : findEndpoints(level)) {
                    if (endpoint.pos().equals(lastSourcePos)) continue;
                    long moved = StorageUtil.move(
                            ContainerStorage.of(inventory, null),
                            endpoint.storage(),
                            variant -> true,
                            TRANSFER_PER_TICK,
                            null);
                    if (moved > 0) {
                        if (inventory.getItem(0).isEmpty()) lastSourcePos = null;
                        inventory.setChanged();
                        return;
                    }
                }
                break ItemStackAccess;
            }

            // The buffer is empty: pull from a directly adjacent inventory.
            // Pipe segments themselves are skipped; they have their own buffers.
            for (Direction side : Direction.values()) {
                BlockPos sourcePos = worldPosition.relative(side);
                if (level.getBlockEntity(sourcePos) instanceof ItemPipeBlockEntity) continue;

                Storage<ItemVariant> source = ItemStorage.SIDED.find(level, sourcePos, side.getOpposite());
                if (source == null) continue;

                long moved = StorageUtil.move(
                        source,
                        ContainerStorage.of(inventory, null),
                        variant -> true,
                        TRANSFER_PER_TICK,
                        null);
                if (moved > 0) {
                    lastSourcePos = sourcePos.immutable();
                    inventory.setChanged();
                    return;
                }
            }
        }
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

                if (level.getBlockEntity(neighborPos) instanceof ItemPipeBlockEntity) {
                    queue.addLast(neighborPos);
                    continue;
                }

                Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, neighborPos, side.getOpposite());
                if (storage != null) {
                    endpoints.add(new Endpoint(neighborPos, side.getOpposite(), storage));
                }
            }
        }

        return endpoints;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Contents", net.minecraft.world.item.ItemStack.OPTIONAL_CODEC, inventory.getItem(0));
        output.putBoolean("HasLastSource", lastSourcePos != null);
        if (lastSourcePos != null) output.putLong("LastSourcePos", lastSourcePos.asLong());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        inventory.setItem(0, input.read("Contents", net.minecraft.world.item.ItemStack.OPTIONAL_CODEC)
                .orElse(net.minecraft.world.item.ItemStack.EMPTY));
        lastSourcePos = input.getBooleanOr("HasLastSource", false)
                ? BlockPos.of(input.getLongOr("LastSourcePos", 0L))
                : null;
    }
}
