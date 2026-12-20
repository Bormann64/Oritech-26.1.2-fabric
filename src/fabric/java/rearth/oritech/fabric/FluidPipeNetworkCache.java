package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Runtime network and target cache for the Fabric Fluid Pipe implementation.
 *
 * A snapshot is shared by every pipe segment in one connected component.
 * It contains distinct machine ports (block position + insertion face), not
 * merely machine positions, so machines exposing multiple fluid handlers keep
 * all of those ports independently addressable.
 *
 * Snapshots are rebuilt after pipe topology, endpoint, or EXTRACT-state changes.
 * They are deliberately runtime-only: after a world reload the first transfer
 * reconstructs the network from loaded block states and Fabric fluid lookups.
 */
public final class FluidPipeNetworkCache {
    public static final int MAX_SEARCH_COUNT = 2_048;

    private static final Map<ServerLevel, LevelCache> LEVEL_CACHES = new WeakHashMap<>();

    private FluidPipeNetworkCache() {
    }

    public static void invalidate(net.minecraft.world.level.Level level) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        synchronized (LEVEL_CACHES) {
            LevelCache cache = LEVEL_CACHES.computeIfAbsent(serverLevel, ignored -> new LevelCache());
            cache.generation++;
            cache.networksByPipe.clear();
        }
    }

    public static NetworkSnapshot getNetworkSnapshot(ServerLevel level, BlockPos start) {
        LevelCache cache;
        synchronized (LEVEL_CACHES) {
            cache = LEVEL_CACHES.computeIfAbsent(level, ignored -> new LevelCache());
        }
        synchronized (cache) {
            NetworkSnapshot existing = cache.networksByPipe.get(start);
            if (existing != null) return existing;

            NetworkSnapshot rebuilt = rebuild(level, start, cache.generation);
            cache.buildCount++;
            for (BlockPos node : rebuilt.nodes()) {
                cache.networksByPipe.put(node, rebuilt);
            }
            return rebuilt;
        }
    }

    public static int getBuildCount(ServerLevel level) {
        synchronized (LEVEL_CACHES) {
            LevelCache cache = LEVEL_CACHES.get(level);
            if (cache == null) return 0;
            synchronized (cache) {
                return cache.buildCount;
            }
        }
    }

    private static NetworkSnapshot rebuild(ServerLevel level, BlockPos start, long generation) {
        LinkedHashSet<BlockPos> nodes = new LinkedHashSet<>();
        LinkedHashMap<EndpointKey, Target> targets = new LinkedHashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();

        if (!(level.getBlockEntity(start) instanceof FluidPipeBlockEntity)
                || !(level.getBlockState(start).getBlock() instanceof FluidPipeBlock)) {
            return new NetworkSnapshot(generation, nodes, List.of());
        }

        nodes.add(start.immutable());
        queue.add(start.immutable());

        while (!queue.isEmpty() && nodes.size() <= MAX_SEARCH_COUNT) {
            BlockPos current = queue.removeFirst();
            BlockState currentState = level.getBlockState(current);
            boolean currentIsDuct = currentState.getBlock() instanceof FluidPipeDuctBlock;
            if (!currentIsDuct && !(currentState.getBlock() instanceof FluidPipeBlock)) continue;

            for (Direction side : Direction.values()) {
                BlockPos neighborPos = current.relative(side);
                BlockState neighborState = level.getBlockState(neighborPos);
                BlockEntity neighborEntity = level.getBlockEntity(neighborPos);

                // Ordinary fluid-pipe segments and full-block ducts are graph
                // nodes, not storage endpoints. A duct has no BlockEntity and
                // bridges only compatible fluid-pipe segments.
                if (neighborState.getBlock() instanceof FluidPipeBlock) {
                    boolean ownFaceConnected = currentIsDuct
                            || currentState.getValue(FluidPipeBlock.property(side)) != FluidPipeBlock.NO_CONNECTION;
                    boolean neighborFaceConnected =
                            neighborState.getValue(FluidPipeBlock.property(side.getOpposite()))
                                    != FluidPipeBlock.NO_CONNECTION;
                    if (ownFaceConnected && neighborFaceConnected
                            && nodes.add(neighborPos.immutable())) {
                        queue.addLast(neighborPos.immutable());
                    }
                    continue;
                }
                if (neighborState.getBlock() instanceof FluidPipeDuctBlock) {
                    boolean ownFaceConnected = currentIsDuct
                            || currentState.getValue(FluidPipeBlock.property(side)) != FluidPipeBlock.NO_CONNECTION;
                    if (ownFaceConnected && nodes.add(neighborPos.immutable())) {
                        queue.addLast(neighborPos.immutable());
                    }
                    continue;
                }

                // A duct never exposes fluid storage itself. Only normal and
                // interface segments can collect machine-facing endpoints.
                if (currentIsDuct
                        || currentState.getValue(FluidPipeBlock.property(side)) == FluidPipeBlock.NO_CONNECTION) {
                    continue;
                }

                // An EXTRACT side is a source-only port and must never be
                // added to the list of destinations for this network.
                if (currentState.getBlock() instanceof FluidPipeConnectionBlock interfaceBlock
                        && interfaceBlock.isSideExtracting(currentState, side)) {
                    continue;
                }

                Direction insertedFrom = side.getOpposite();
                Storage<FluidVariant> storage = FluidStorage.SIDED.find(level, neighborPos, insertedFrom);
                if (storage == null) continue;

                EndpointKey key = new EndpointKey(neighborPos.immutable(), insertedFrom);
                targets.computeIfAbsent(key,
                        ignored -> new Target(neighborPos, insertedFrom, neighborState, neighborEntity, storage));
            }
        }

        return new NetworkSnapshot(generation, nodes, new ArrayList<>(targets.values()));
    }

    private static final class LevelCache {
        private long generation;
        private int buildCount;
        private final Map<BlockPos, NetworkSnapshot> networksByPipe = new LinkedHashMap<>();
    }

    private record EndpointKey(BlockPos pos, Direction insertedFrom) {
    }

    public static final class Target {
        private final BlockPos machinePos;
        private final Direction insertedFrom;
        private BlockState cachedState;
        private BlockEntity cachedBlockEntity;
        private Storage<FluidVariant> cachedStorage;

        private Target(BlockPos machinePos, Direction insertedFrom, BlockState state,
                       BlockEntity blockEntity, Storage<FluidVariant> storage) {
            this.machinePos = machinePos.immutable();
            this.insertedFrom = insertedFrom;
            this.cachedState = state;
            this.cachedBlockEntity = blockEntity;
            this.cachedStorage = storage;
        }

        public BlockPos machinePos() {
            return machinePos;
        }

        /** Direction on the machine from which this pipe inserts fluid. */
        public Direction insertedFrom() {
            return insertedFrom;
        }

        /**
         * Refreshes the cached Fabric storage wrapper if the target block or
         * BlockEntity has changed since the network snapshot was built.
         */
        public Storage<FluidVariant> resolveStorage(ServerLevel level) {
            BlockState currentState = level.getBlockState(machinePos);
            BlockEntity currentBlockEntity = level.getBlockEntity(machinePos);
            if (currentState != cachedState || currentBlockEntity != cachedBlockEntity) {
                cachedState = currentState;
                cachedBlockEntity = currentBlockEntity;
                cachedStorage = FluidStorage.SIDED.find(level, machinePos, insertedFrom);
            }
            if (currentBlockEntity != null && currentBlockEntity.isRemoved()) return null;
            return cachedStorage;
        }
    }

    public static final class NetworkSnapshot {
        private final long generation;
        private final Set<BlockPos> nodes;
        private final List<Target> targets;

        private NetworkSnapshot(long generation, Set<BlockPos> nodes, List<Target> targets) {
            this.generation = generation;
            this.nodes = Set.copyOf(nodes);
            this.targets = List.copyOf(targets);
        }

        public long generation() {
            return generation;
        }

        public Set<BlockPos> nodes() {
            return nodes;
        }

        public List<Target> targets() {
            return targets;
        }
    }
}
