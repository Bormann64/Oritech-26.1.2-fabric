package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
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

/** Runtime topology cache for one energy tier; endpoints retain their input face. */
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
            for (BlockPos node : rebuilt.nodes()) cache.networksByNode.put(node, rebuilt);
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
        BlockState startState = level.getBlockState(start);
        BlockEntity startEntity = level.getBlockEntity(start);
        if (!(startState.getBlock() instanceof EnergyPipeBlock startPipe)
                || !startPipe.isInterfaceVariant()
                || !(startEntity instanceof EnergyPipeBlockEntity)) {
            return new NetworkSnapshot(generation, false, Set.of(), List.of());
        }

        boolean superConductor = startPipe.isSuperConductor();
        LinkedHashSet<BlockPos> nodes = new LinkedHashSet<>();
        LinkedHashMap<EndpointKey, Target> targets = new LinkedHashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();

        nodes.add(start.immutable());
        queue.add(start.immutable());

        while (!queue.isEmpty() && nodes.size() <= MAX_SEARCH_COUNT) {
            BlockPos current = queue.removeFirst();
            BlockState currentState = level.getBlockState(current);
            Block currentBlock = currentState.getBlock();
            if (!EnergyPipeBlock.isSameTierNode(currentBlock, superConductor)) continue;

            for (Direction side : Direction.values()) {
                BlockPos neighborPos = current.relative(side);
                BlockState neighborState = level.getBlockState(neighborPos);
                Block neighborBlock = neighborState.getBlock();

                if (EnergyPipeBlock.isSameTierNode(neighborBlock, superConductor)) {
                    if (isSideConnected(currentBlock, currentState, side)
                            && isSideConnected(neighborBlock, neighborState, side.getOpposite())
                            && nodes.size() < MAX_SEARCH_COUNT
                            && nodes.add(neighborPos.immutable())) {
                        queue.addLast(neighborPos.immutable());
                    }
                    continue;
                }

                if (EnergyPipeBlock.isNetworkBlock(neighborBlock)
                        || !(currentBlock instanceof EnergyPipeBlock pipe)
                        || !pipe.isConnected(currentState, side)) {
                    continue;
                }

                Direction insertedFrom = side.getOpposite();
                EnergyStorage storage = EnergyStorage.SIDED.find(level, neighborPos, insertedFrom);
                if (storage == null || !storage.supportsInsertion()) continue;
                EndpointKey key = new EndpointKey(neighborPos.immutable(), insertedFrom);
                targets.computeIfAbsent(key, ignored ->
                        new Target(neighborPos, insertedFrom, current,
                                neighborState, level.getBlockEntity(neighborPos), storage));
            }
        }

        return new NetworkSnapshot(generation, superConductor, nodes, new ArrayList<>(targets.values()));
    }

    private static boolean isSideConnected(Block block, BlockState state, Direction side) {
        if (block instanceof EnergyPipeDuctBlock) return true;
        return block instanceof EnergyPipeBlock pipe && pipe.isConnected(state, side);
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
        private final boolean superConductor;
        private final Set<BlockPos> nodes;
        private final List<Target> targets;

        private NetworkSnapshot(long generation, boolean superConductor,
                                Set<BlockPos> nodes, List<Target> targets) {
            this.generation = generation;
            this.superConductor = superConductor;
            this.nodes = Set.copyOf(nodes);
            this.targets = List.copyOf(targets);
        }

        public long generation() {
            return generation;
        }

        public boolean superConductor() {
            return superConductor;
        }

        public Set<BlockPos> nodes() {
            return nodes;
        }

        public List<Target> targets() {
            return targets;
        }
    }
}
