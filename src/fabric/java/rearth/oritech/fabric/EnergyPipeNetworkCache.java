package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Runtime cache for one connected Energy Pipe component.
 *
 * Each pipe segment in a component shares the same immutable node/endpoint
 * snapshot. Targets are keyed by machine position and input face, preserving
 * distinct sided capabilities on one block. The cache is invalidated by pipe
 * placement/removal and rebuilt lazily on the next transfer.
 */
public final class EnergyPipeNetworkCache {
    public static final int MAX_SEARCH_COUNT = 2_048;

    private static final Map<ServerLevel, LevelCache> LEVEL_CACHES = new WeakHashMap<>();

    private EnergyPipeNetworkCache() {
    }

    public static void invalidate(net.minecraft.world.level.Level level) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        synchronized (LEVEL_CACHES) {
            LevelCache cache = LEVEL_CACHES.computeIfAbsent(serverLevel, ignored -> new LevelCache());
            cache.generation++;
            cache.networksByNode.clear();
        }
    }

    public static NetworkSnapshot getNetworkSnapshot(ServerLevel level, BlockPos start) {
        LevelCache cache;
        synchronized (LEVEL_CACHES) {
            cache = LEVEL_CACHES.computeIfAbsent(level, ignored -> new LevelCache());
        }

        synchronized (cache) {
            NetworkSnapshot existing = cache.networksByNode.get(start);
            if (existing != null) return existing;

            NetworkSnapshot rebuilt = rebuild(level, start, cache.generation);
            cache.buildCount++;
            for (BlockPos node : rebuilt.nodes()) {
                cache.networksByNode.put(node, rebuilt);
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

        if (!(level.getBlockEntity(start) instanceof EnergyPipeBlockEntity)
                || !(level.getBlockState(start).getBlock() instanceof EnergyPipeBlock)) {
            return new NetworkSnapshot(generation, nodes, List.of());
        }

        nodes.add(start.immutable());
        queue.add(start.immutable());

        while (!queue.isEmpty() && nodes.size() <= MAX_SEARCH_COUNT) {
            BlockPos current = queue.removeFirst();
            for (Direction side : Direction.values()) {
                BlockPos neighborPos = current.relative(side);
                BlockEntity neighborEntity = level.getBlockEntity(neighborPos);
                BlockState neighborState = level.getBlockState(neighborPos);

                if (neighborEntity instanceof EnergyPipeBlockEntity
                        && neighborState.getBlock() instanceof EnergyPipeBlock) {
                    if (nodes.size() < MAX_SEARCH_COUNT && nodes.add(neighborPos.immutable())) {
                        queue.addLast(neighborPos.immutable());
                    }
                    continue;
                }

                Direction insertedFrom = side.getOpposite();
                EnergyStorage storage = EnergyStorage.SIDED.find(level, neighborPos, insertedFrom);
                if (storage == null || !storage.supportsInsertion()) continue;

                EndpointKey key = new EndpointKey(neighborPos.immutable(), insertedFrom);
                targets.computeIfAbsent(key, ignored ->
                        new Target(neighborPos, insertedFrom, current,
                                neighborState, neighborEntity, storage));
            }
        }

        return new NetworkSnapshot(generation, nodes, new ArrayList<>(targets.values()));
    }

    private static final class LevelCache {
        private long generation;
        private int buildCount;
        private final Map<BlockPos, NetworkSnapshot> networksByNode = new LinkedHashMap<>();
    }

    private record EndpointKey(BlockPos machinePos, Direction insertedFrom) {
    }

    public static final class Target {
        private final BlockPos machinePos;
        private final Direction insertedFrom;
        private final BlockPos pipePos;
        private BlockState cachedState;
        private BlockEntity cachedBlockEntity;
        private EnergyStorage cachedStorage;

        private Target(BlockPos machinePos, Direction insertedFrom, BlockPos pipePos,
                       BlockState state, BlockEntity blockEntity, EnergyStorage storage) {
            this.machinePos = machinePos.immutable();
            this.insertedFrom = insertedFrom;
            this.pipePos = pipePos.immutable();
            this.cachedState = state;
            this.cachedBlockEntity = blockEntity;
            this.cachedStorage = storage;
        }

        public BlockPos machinePos() {
            return machinePos;
        }

        public Direction insertedFrom() {
            return insertedFrom;
        }

        public BlockPos pipePos() {
            return pipePos;
        }

        /**
         * Re-resolves the sided energy API after a block or BlockEntity replacement.
         */
        public EnergyStorage resolveStorage(ServerLevel level) {
            BlockState currentState = level.getBlockState(machinePos);
            BlockEntity currentEntity = level.getBlockEntity(machinePos);
            if (currentState != cachedState || currentEntity != cachedBlockEntity) {
                cachedState = currentState;
                cachedBlockEntity = currentEntity;
                cachedStorage = EnergyStorage.SIDED.find(level, machinePos, insertedFrom);
            }
            if (currentEntity != null && currentEntity.isRemoved()) return null;
            return cachedStorage != null && cachedStorage.supportsInsertion() ? cachedStorage : null;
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
