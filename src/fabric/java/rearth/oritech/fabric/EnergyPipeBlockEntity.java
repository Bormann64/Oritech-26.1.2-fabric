package rearth.oritech.fabric;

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
import java.util.Set;

public final class EnergyPipeBlockEntity extends BlockEntity implements FabricEnergyReceiver {
    public static final long CAPACITY = 25_000L;
    public static final long TRANSFER_PER_TICK = 25_000L;
    private static final int MAX_NETWORK_NODES_PER_TICK = 512;

    private long storedEnergy;

    public EnergyPipeBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.ENERGY_PIPE_TYPE, pos, state);
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        if (maxReceive <= 0) return 0;
        long accepted = Math.min(maxReceive, CAPACITY - storedEnergy);
        if (accepted <= 0) return 0;
        storedEnergy += accepted;
        setChanged();
        return accepted;
    }

    public long getStoredEnergy() {
        return storedEnergy;
    }

    public void serverTick(ServerLevel level) {
        if (storedEnergy <= 0) return;

        // Walk the connected cable network and deliver only to machine endpoints.
        // Pipe nodes are traversal points, not sinks, so energy cannot bounce
        // back and forth between adjacent cable buffers.
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        ArrayList<FabricEnergyReceiver> endpoints = new ArrayList<>();
        queue.add(worldPosition);
        visited.add(worldPosition);

        while (!queue.isEmpty() && visited.size() <= MAX_NETWORK_NODES_PER_TICK) {
            BlockPos current = queue.removeFirst();
            for (Direction direction : Direction.values()) {
                BlockPos neighborPos = current.relative(direction);
                if (!visited.add(neighborPos)) continue;
                BlockEntity neighbor = level.getBlockEntity(neighborPos);

                if (neighbor instanceof EnergyPipeBlockEntity) {
                    queue.addLast(neighborPos);
                } else if (neighbor instanceof FabricEnergyReceiver receiver) {
                    endpoints.add(receiver);
                }
            }
        }

        long remaining = Math.min(storedEnergy, TRANSFER_PER_TICK);
        long sent = 0;
        for (FabricEnergyReceiver endpoint : endpoints) {
            if (remaining <= 0) break;
            long moved = Math.max(0, Math.min(remaining, endpoint.receiveEnergy(remaining)));
            remaining -= moved;
            sent += moved;
        }

        if (sent > 0) {
            storedEnergy -= sent;
            setChanged();
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("OritechEnergy", storedEnergy);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        storedEnergy = Math.max(0, Math.min(CAPACITY, input.getLongOr("OritechEnergy", 0L)));
    }
}
