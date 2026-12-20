package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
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
 * Runtime network and endpoint cache for the Fabric Item Pipe implementation.
 *
 * Each connected pipe/duct component shares one immutable snapshot. Endpoints
 * are keyed by machine position and insertion face, preserving multiple ports
 * on one machine. Item handlers are re-resolved when their block state or
 * BlockEntity identity changes.
 */
public final class ItemPipeNetworkCache {
    public static final int MAX_SEARCH_COUNT = 2_048;

    private static final Map<ServerLevel, LevelCache> LEVEL_CACHES = new WeakHashMap<>();

    private ItemPipeNetworkCache() {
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

        if (!(level.getBlockEntity(start) instanceof ItemPipeBlockEntity)
                || !(level.getBlockState(start).getBlock() instanceof ItemPipeBlock)) {
            return new NetworkSnapshot(generation, nodes, List.of());
        }

        nodes.add(start.immutable());
        queue.add(start.immutable());

        while (!queue.isEmpty() && nodes.size() <= MAX_SEARCH_COUNT) {
            BlockPos current = queue.removeFirst();
            BlockState currentState = level.getBlockState(current);
            boolean currentIsDuct = currentState.getBlock() instanceof ItemPipeDuctBlock;
            if (!currentIsDuct && !(currentState.getBlock() instanceof ItemPipeBlock)) continue;

            for (Direction side : Direction.values()) {
                BlockPos neighborPos = current.relative(side);
                BlockState neighborState = level.getBlockState(neighborPos);
                BlockEntity neighborEntity = level.getBlockEntity(neighborPos);

                // Ordinary pipe segments and full-block ducts are graph nodes,
                // not storage endpoints. Physical adjacency matches the existing
                // Fabric routing semantics and avoids depending on transient
                // reciprocal connection-state update order.
                if (neighborState.getBlock() instanceof ItemPipeBlock) {
                    boolean ownFaceConnected = currentIsDuct
                            || currentState.getValue(ItemPipeBlock.property(side)) != 0;
                    boolean neighborFaceConnected =
                            neighborState.getValue(ItemPipeBlock.property(side.getOpposite())) != 0;
                    if (ownFaceConnected && neighborFaceConnected
                            && nodes.add(neighborPos.immutable())) {
                        queue.addLast(neighborPos.immutable());
                    }
                    continue;
                }
                if (neighborState.getBlock() instanceof ItemPipeDuctBlock) {
                    boolean ownFaceConnected = currentIsDuct
                            || currentState.getValue(ItemPipeBlock.property(side)) != 0;
                    if (ownFaceConnected && nodes.add(neighborPos.immutable())) {
                        queue.addLast(neighborPos.immutable());
                    }
                    continue;
                }

                // Ducts only bridge pipe segments; unlike interface segments,
                // they never expose a machine-facing inventory endpoint.
                if (currentIsDuct) continue;

                if (currentState.getValue(ItemPipeBlock.property(side)) == 0) continue;

                // EXTRACT interfaces are source-only and must not be included
                // among the destinations of any pipe network.
                if (currentState.getBlock() instanceof ItemPipeConnectionBlock interfaceBlock
                        && interfaceBlock.isSideExtracting(currentState, side)) {
                    continue;
                }

                Direction insertedFrom = side.getOpposite();
                Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, neighborPos, insertedFrom);
                if (storage == null) continue;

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
        private final Direction pipeFacing;
        private BlockState cachedState;
        private BlockEntity cachedBlockEntity;
        private Storage<ItemVariant> cachedStorage;

        private Target(BlockPos machinePos, Direction insertedFrom, BlockPos pipePos,
                       BlockState machineState, BlockEntity blockEntity,
                       Storage<ItemVariant> storage) {
            this.machinePos = machinePos.immutable();
            this.insertedFrom = insertedFrom;
            this.pipePos = pipePos.immutable();
            this.pipeFacing = insertedFrom.getOpposite();
            this.cachedState = machineState;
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

        public Direction pipeFacing() {
            return pipeFacing;
        }

        /**
         * Resolves the cached Fabric storage wrapper again after a target block
         * or BlockEntity has been replaced.
         */
        public Storage<ItemVariant> resolveStorage(ServerLevel level) {
            BlockState currentState = level.getBlockState(machinePos);
            BlockEntity currentBlockEntity = level.getBlockEntity(machinePos);
            if (currentState != cachedState || currentBlockEntity != cachedBlockEntity) {
                cachedState = currentState;
                cachedBlockEntity = currentBlockEntity;
                cachedStorage = ItemStorage.SIDED.find(level, machinePos, insertedFrom);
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
            this.nodes = java.util.Set.copyOf(nodes);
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
