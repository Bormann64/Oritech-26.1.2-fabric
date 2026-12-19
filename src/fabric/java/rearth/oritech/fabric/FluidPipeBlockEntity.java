package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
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
 * Fluid pipe relay. It traverses connected Oritech Fabric fluid pipes and
 * transfers actual FluidVariant storage to/from any neighbouring Fabric
 * Transfer API fluid endpoint, using StorageUtil's rollback-safe transactions.
 */
public final class FluidPipeBlockEntity extends BlockEntity {
    public static final long CAPACITY = 4L * 81_000L;
    public static final long TRANSFER_PER_TICK = 81_000L;
    public static final int MAX_NETWORK_NODES = 512;

    private final FabricFluidTank tank = new FabricFluidTank(CAPACITY, this::setChanged);
    private BlockPos lastSourcePos;

    private record Endpoint(BlockPos pos, Storage<FluidVariant> storage) {}

    public FluidPipeBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.FLUID_PIPE_TYPE, pos, state);
    }

    public Storage<FluidVariant> getFluidStorage() {
        return tank;
    }

    public long getStoredAmount() {
        return tank.amount;
    }

    public void serverTick(ServerLevel level) {
        if (!tank.isResourceBlank()) {
            for (Endpoint endpoint : findEndpoints(level)) {
                if (endpoint.pos().equals(lastSourcePos) || !endpoint.storage().supportsInsertion()) continue;
                long moved = StorageUtil.move(tank, endpoint.storage(), variant -> true, TRANSFER_PER_TICK, null);
                if (moved > 0) {
                    if (tank.isResourceBlank()) lastSourcePos = null;
                    setChanged();
                    return;
                }
            }
            return;
        }

        // Empty segments pull from adjacent inventories exposed through
        // Fabric's sided fluid lookup. Other Oritech pipe segments are relays,
        // not endpoints.
        for (Direction side : Direction.values()) {
            BlockPos sourcePos = worldPosition.relative(side);
            if (level.getBlockEntity(sourcePos) instanceof FluidPipeBlockEntity) continue;

            Storage<FluidVariant> source = FluidStorage.SIDED.find(level, sourcePos, side.getOpposite());
            if (source == null || !source.supportsExtraction()) continue;

            long moved = StorageUtil.move(source, tank, variant -> true, TRANSFER_PER_TICK, null);
            if (moved > 0) {
                lastSourcePos = sourcePos.immutable();
                setChanged();
                return;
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
                BlockPos neighbourPos = current.relative(side);
                if (!visited.add(neighbourPos)) continue;

                if (level.getBlockEntity(neighbourPos) instanceof FluidPipeBlockEntity) {
                    queue.addLast(neighbourPos);
                    continue;
                }

                Storage<FluidVariant> storage = FluidStorage.SIDED.find(level, neighbourPos, side.getOpposite());
                if (storage != null && storage.supportsInsertion()) {
                    endpoints.add(new Endpoint(neighbourPos, storage));
                }
            }
        }

        return endpoints;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        tank.write(output, "Fluid");
        output.putBoolean("HasLastSource", lastSourcePos != null);
        if (lastSourcePos != null) output.putLong("LastSourcePos", lastSourcePos.asLong());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        tank.read(input, "Fluid");
        lastSourcePos = input.getBooleanOr("HasLastSource", false)
                ? BlockPos.of(input.getLongOr("LastSourcePos", 0L))
                : null;
    }
}
