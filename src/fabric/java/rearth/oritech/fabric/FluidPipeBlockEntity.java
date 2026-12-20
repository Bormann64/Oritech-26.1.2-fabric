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

import java.util.List;

/**
 * Fluid Pipe segment and transactional network endpoint.
 *
 * New EXTRACT operations route source fluids directly to cached network targets
 * inside one source-side transaction. The internal tank remains for draining
 * fluid already buffered by older saves or earlier Fabric-port implementations.
 */
public final class FluidPipeBlockEntity extends BlockEntity {
    public static final long CAPACITY = 4L * 81_000L;
    public static final long TRANSFER_PER_TICK = 8_100L;
    public static final long BUCKET_DROPLETS = 81_000L;
    // Upstream default: half a bucket per cycle, multiplied by 100 while boosted.
    public static final long UPSTREAM_DEFAULT_TRANSFER_AMOUNT = BUCKET_DROPLETS / 2L;
    public static final long BOOST_TRANSFER_AMOUNT = UPSTREAM_DEFAULT_TRANSFER_AMOUNT * 100L;
    public static final int MAX_NETWORK_NODES = FluidPipeNetworkCache.MAX_SEARCH_COUNT;

    private final FabricFluidTank tank = new FabricFluidTank(CAPACITY, this::setChanged);
    private BlockPos lastSourcePos;
    private Direction lastSourceFace;
    private int nextTargetIndex;
    private long cachedNetworkGeneration = Long.MIN_VALUE;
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

        // Preserve and drain fluid already staged by older saves or other pipe
        // segments before attempting a new source-side transfer.
        if (!tank.fluid().isBlank() && tank.amount() > 0L) {
            FluidPipeNetworkCache.NetworkSnapshot network =
                    FluidPipeNetworkCache.getNetworkSnapshot(level, worldPosition);
            List<FluidPipeNetworkCache.Target> targets = network.targets();
            if (targets.isEmpty()) return;

            if (cachedNetworkGeneration != network.generation()) {
                cachedNetworkGeneration = network.generation();
                nextTargetIndex = Math.floorMod(worldPosition.hashCode(), targets.size());
            }

            int targetCount = targets.size();
            int startTargetIndex = Math.floorMod(nextTargetIndex, targetCount);
            // Advance on every attempt, including blocked attempts, so a full
            // endpoint cannot permanently monopolize the beginning of the list.
            nextTargetIndex = (startTargetIndex + 1) % targetCount;

            long remaining = transferAmount;
            long totalMoved = 0L;
            try (Transaction transaction = Transaction.openOuter()) {
                for (int targetOffset = 0; targetOffset < targetCount && remaining > 0L; targetOffset++) {
                    FluidPipeNetworkCache.Target target =
                            targets.get((startTargetIndex + targetOffset) % targetCount);

                    // Legacy buffered batches still exclude the exact face that
                    // supplied them. Other faces of the same machine remain valid.
                    if (lastSourcePos != null
                            && target.machinePos().equals(lastSourcePos)
                            && (lastSourceFace == null || target.insertedFrom() == lastSourceFace)) {
                        continue;
                    }

                    Storage<FluidVariant> targetStorage = target.resolveStorage(level);
                    if (targetStorage == null) continue;

                    long moved = StorageUtil.move(
                            tank,
                            targetStorage,
                            variant -> true,
                            remaining,
                            transaction
                    );
                    if (moved > 0L) {
                        totalMoved += moved;
                        remaining -= moved;
                    }
                }

                if (totalMoved > 0L) transaction.commit();
            }

            if (totalMoved > 0L) {
                if (tank.amount() == 0L) {
                    lastSourcePos = null;
                    lastSourceFace = null;
                }
                setChanged();
                if (boosted) booster.consumeBoost();
            }
            return;
        }

        // New extraction follows the upstream source-side transaction model:
        // a machine source is only drained after one or more network targets
        // accepted the same fluid inside that source's still-open transaction.
        BlockState pipeState = level.getBlockState(worldPosition);
        if (!(pipeState.getBlock() instanceof FluidPipeConnectionBlock interfaceBlock)) return;

        FluidPipeNetworkCache.NetworkSnapshot network =
                FluidPipeNetworkCache.getNetworkSnapshot(level, worldPosition);
        List<FluidPipeNetworkCache.Target> targets = network.targets();
        if (targets.isEmpty()) return;

        if (cachedNetworkGeneration != network.generation()) {
            cachedNetworkGeneration = network.generation();
            nextTargetIndex = Math.floorMod(worldPosition.hashCode(), targets.size());
        }

        int targetCount = targets.size();
        int startTargetIndex = Math.floorMod(nextTargetIndex, targetCount);
        // Rotate the starting endpoint once per source-transfer attempt.
        nextTargetIndex = (startTargetIndex + 1) % targetCount;

        for (Direction side : Direction.values()) {
            if (!interfaceBlock.isSideExtracting(pipeState, side)) continue;

            BlockPos sourcePos = worldPosition.relative(side);
            if (level.getBlockEntity(sourcePos) instanceof FluidPipeBlockEntity) continue;

            Storage<FluidVariant> source = FluidStorage.SIDED.find(
                    level, sourcePos, side.getOpposite());
            if (source == null) continue;

            long sourceTransferAmount = level.getBlockState(sourcePos).is(BlockTags.CAULDRONS)
                    ? BUCKET_DROPLETS : transferAmount;
            long moved = transferSourceToNetwork(
                    level, sourcePos, source, targets, startTargetIndex, sourceTransferAmount);

            if (moved > 0L) {
                setChanged();
                if (boosted) booster.consumeBoost();
            }
        }
    }

    /**
     * Transfers one source machine's fluids to any available cached network
     * targets in a single root transaction. Simulation is used only to learn
     * how much of each resource the source can extract; target inserts and the
     * matching real source extraction are then staged in the same transaction.
     *
     * If the source cannot provide exactly what the targets accepted, closing
     * the uncommitted root transaction rolls back every target insertion made
     * during this source attempt.
     */
    private long transferSourceToNetwork(
            ServerLevel level,
            BlockPos sourcePos,
            Storage<FluidVariant> source,
            List<FluidPipeNetworkCache.Target> targets,
            int startTargetIndex,
            long transferAmount
    ) {
        long totalMoved = 0L;
        try (Transaction transaction = Transaction.openOuter()) {
            java.util.Set<FluidVariant> visitedResources = new java.util.HashSet<>();

            for (var view : source) {
                FluidVariant resource = view.getResource();
                if (resource.isBlank() || !visitedResources.add(resource)) continue;

                long available;
                try (Transaction simulation = transaction.openNested()) {
                    available = source.extract(resource, transferAmount, simulation);
                }
                if (available <= 0L) continue;

                long remaining = available;
                long insertedTotal = 0L;
                for (int targetOffset = 0; targetOffset < targets.size() && remaining > 0L; targetOffset++) {
                    FluidPipeNetworkCache.Target target =
                            targets.get((startTargetIndex + targetOffset) % targets.size());
                    Storage<FluidVariant> targetStorage = target.resolveStorage(level);
                    if (targetStorage == null) continue;

                    long inserted = targetStorage.insert(resource, remaining, transaction);
                    if (inserted < 0L || inserted > remaining) {
                        OritechFabric.LOGGER.warn(
                                "Fluid Pipe target handler violated insertion bounds at {}: inserted {}, requested {}. Source: {}",
                                target.machinePos(), inserted, remaining, sourcePos);
                        return 0L;
                    }

                    insertedTotal += inserted;
                    remaining -= inserted;
                }

                if (insertedTotal <= 0L) continue;

                long extracted = source.extract(resource, insertedTotal, transaction);
                if (extracted != insertedTotal) {
                    OritechFabric.LOGGER.warn(
                            "Fluid Pipe source handler misbehaved at {}: targets accepted {}, source extracted {}. Pipe: {}",
                            sourcePos, insertedTotal, extracted, worldPosition);
                    return 0L;
                }

                totalMoved += insertedTotal;
            }

            if (totalMoved > 0L) transaction.commit();
        }

        return totalMoved;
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
        if (lastSourcePos != null) {
            output.putLong("LastSourcePos", lastSourcePos.asLong());
            output.putInt("LastSourceFace", lastSourceFace == null ? -1 : lastSourceFace.ordinal());
        }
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
        int lastFace = input.getIntOr("LastSourceFace", -1);
        lastSourceFace = lastFace >= 0 && lastFace < Direction.values().length
                ? Direction.values()[lastFace] : null;
        nextTargetIndex = 0;
        cachedNetworkGeneration = Long.MIN_VALUE;
    }
}
