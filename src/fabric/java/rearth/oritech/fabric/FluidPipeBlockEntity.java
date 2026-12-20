package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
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
 * Buffered fluid relay for Oritech's fluid-pipe network.
 *
 * A segment pulls from adjacent non-pipe fluid handlers, then pushes the
 * buffered variant to compatible handlers reachable through adjacent pipes.
 * The originating machine is skipped while that batch is in transit so
 * output from one side cannot immediately be returned to its input side.
 */
public final class FluidPipeBlockEntity extends BlockEntity {
    public static final long CAPACITY = 4L * 81_000L;
    public static final long TRANSFER_PER_TICK = 8_100L;
    public static final long BUCKET_DROPLETS = 81_000L;
    // Upstream default: half a bucket per cycle, multiplied by 100 while boosted.
    public static final long UPSTREAM_DEFAULT_TRANSFER_AMOUNT = BUCKET_DROPLETS / 2L;
    public static final long BOOST_TRANSFER_AMOUNT = UPSTREAM_DEFAULT_TRANSFER_AMOUNT * 100L;
    public static final int MAX_NETWORK_NODES = 512;

    private final FabricFluidTank tank = new FabricFluidTank(CAPACITY, this::setChanged);
    private BlockPos lastSourcePos;
    private BlockPos connectedBoosterPos;
    private PipeBoosterBlockEntity cachedBooster;

    private record Endpoint(BlockPos pos, Storage<FluidVariant> storage) {}
    private record EndpointKey(BlockPos pos, Direction face) {}

    public FluidPipeBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.FLUID_PIPE_TYPE, pos, state);
    }

    public FabricFluidTank getFluidStorage() {
        return tank;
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
        PipeBoosterBlockEntity booster = getConnectedBooster(level);
        boolean boosted = booster != null && booster.canUseBoost();
        long transferAmount = boosted ? BOOST_TRANSFER_AMOUNT : TRANSFER_PER_TICK;
        if (!tank.fluid().isBlank() && tank.amount() > 0) {
            for (Endpoint endpoint : findEndpoints(level)) {
                if (endpoint.pos().equals(lastSourcePos)) continue;

                long moved = StorageUtil.move(
                        tank,
                        endpoint.storage(),
                        variant -> true,
                        transferAmount,
                        null
                );
                if (moved > 0) {
                    if (tank.amount() == 0) lastSourcePos = null;
                    setChanged();
                    if (boosted) booster.consumeBoost();
                    return;
                }
            }
            return;
        }

        // Only a dedicated interface can pull from machines, and only through
        // sides explicitly marked EXTRACT. Plain pipe segments remain relay nodes.
        BlockState pipeState = level.getBlockState(worldPosition);
        if (!(pipeState.getBlock() instanceof FluidPipeConnectionBlock interfaceBlock)) return;

        for (Direction side : Direction.values()) {
            if (!interfaceBlock.isSideExtracting(pipeState, side)) continue;

            BlockPos sourcePos = worldPosition.relative(side);
            if (level.getBlockEntity(sourcePos) instanceof FluidPipeBlockEntity) continue;

            Storage<FluidVariant> source = FluidStorage.SIDED.find(
                    level, sourcePos, side.getOpposite());
            if (source == null) continue;

            long sourceTransferAmount = transferAmount;
            if (boosted && level.getBlockState(sourcePos).is(BlockTags.CAULDRONS)) {
                sourceTransferAmount = BUCKET_DROPLETS;
            }
            long moved = StorageUtil.move(
                    source,
                    tank,
                    variant -> true,
                    sourceTransferAmount,
                    null
            );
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
        Set<BlockPos> visitedPipes = new HashSet<>();
        Set<EndpointKey> visitedEndpoints = new HashSet<>();

        queue.add(worldPosition);
        visitedPipes.add(worldPosition);

        while (!queue.isEmpty() && visitedPipes.size() <= MAX_NETWORK_NODES) {
            BlockPos current = queue.removeFirst();

            BlockState currentState = level.getBlockState(current);
            for (Direction side : Direction.values()) {
                BlockPos neighborPos = current.relative(side);
                if (level.getBlockEntity(neighborPos) instanceof FluidPipeBlockEntity) {
                    if (visitedPipes.add(neighborPos)) queue.addLast(neighborPos);
                    continue;
                }

                // An EXTRACT interface is a source-only port. Never route
                // fluid back into a machine side configured to be drained.
                if (currentState.getBlock() instanceof FluidPipeConnectionBlock interfaceBlock
                        && interfaceBlock.isSideExtracting(currentState, side)) continue;

                // A machine can expose different handlers on different faces
                // (for example Refinery input on top and output elsewhere).
                // Track each port separately instead of globally marking the
                // entire block position as visited.
                EndpointKey key = new EndpointKey(neighborPos, side.getOpposite());
                if (!visitedEndpoints.add(key)) continue;

                Storage<FluidVariant> storage = FluidStorage.SIDED.find(
                        level, neighborPos, side.getOpposite());
                if (storage != null) endpoints.add(new Endpoint(neighborPos, storage));
            }
        }

        return endpoints;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        String fluidId = tank.fluid().isBlank()
                ? ""
                : BuiltInRegistries.FLUID.getKey(tank.fluid().getFluid()).toString();
        output.putString("Fluid", fluidId);
        output.putLong("Amount", tank.amount());
        output.putBoolean("HasLastSource", lastSourcePos != null);
        if (lastSourcePos != null) output.putLong("LastSourcePos", lastSourcePos.asLong());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        String fluidId = input.getStringOr("Fluid", "");
        long amount = Math.max(0L, Math.min(CAPACITY, input.getLongOr("Amount", 0L)));
        if (!fluidId.isEmpty() && amount > 0) {
            net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.parse(fluidId);
            net.minecraft.world.level.material.Fluid fluid = BuiltInRegistries.FLUID.getValue(id);
            if (fluid != null) {
                try (Transaction transaction = Transaction.openOuter()) {
                    if (tank.insert(FluidVariant.of(fluid), amount, transaction) == amount) {
                        transaction.commit();
                    }
                }
            }
        }
        lastSourcePos = input.getBooleanOr("HasLastSource", false)
                ? BlockPos.of(input.getLongOr("LastSourcePos", 0L))
                : null;
    }
}
