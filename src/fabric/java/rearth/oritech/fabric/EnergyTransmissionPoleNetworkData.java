package rearth.oritech.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Persistent shared energy buffers and pole topology, matching the original per-dimension network model. */
public final class EnergyTransmissionPoleNetworkData extends SavedData {
    private static final Codec<Set<BlockPos>> POSITION_SET_CODEC =
            BlockPos.CODEC.listOf().xmap(HashSet::new, List::copyOf);
    private static final Codec<EnergyTransmissionPoleNetworkData> CODEC =
            PoleNetwork.CODEC.listOf().xmap(
                    EnergyTransmissionPoleNetworkData::fromNetworks,
                    EnergyTransmissionPoleNetworkData::getUniqueNetworks);

    public static final SavedDataType<EnergyTransmissionPoleNetworkData> TYPE =
            new SavedDataType<>(OritechFabric.id("pole_data"),
                    EnergyTransmissionPoleNetworkData::new, CODEC, null);

    private final Map<BlockPos, PoleNetwork> activeNetworks = new HashMap<>();
    private transient ServerLevel serverLevel;

    public EnergyTransmissionPoleNetworkData() {
    }

    public static EnergyTransmissionPoleNetworkData get(ServerLevel level) {
        EnergyTransmissionPoleNetworkData data = level.getDataStorage().computeIfAbsent(TYPE);
        data.bind(level);
        return data;
    }

    private void bind(ServerLevel level) {
        serverLevel = level;
        for (PoleNetwork network : new HashSet<>(activeNetworks.values())) network.owner = this;
    }

    public PoleNetwork getNetwork(BlockPos polePos) {
        PoleNetwork network = activeNetworks.get(polePos);
        if (network == null) {
            Map<BlockPos, Set<BlockPos>> singleton = new HashMap<>();
            singleton.put(polePos, new HashSet<>());
            network = new PoleNetwork(this, singleton, 0L);
            activeNetworks.put(polePos, network);
            setDirty();
        }
        network.owner = this;
        return network;
    }

    public void ensurePole(BlockPos polePos) {
        getNetwork(polePos);
    }

    public boolean isConnected(BlockPos first, BlockPos second) {
        PoleNetwork network = activeNetworks.get(first);
        return network != null && network == activeNetworks.get(second)
                && network.poles.getOrDefault(first, Set.of()).contains(second);
    }

    public void connect(BlockPos first, BlockPos second) {
        if (first.equals(second)) return;
        PoleNetwork firstNetwork = getNetwork(first);
        PoleNetwork secondNetwork = getNetwork(second);
        if (firstNetwork != secondNetwork) mergeNetworks(firstNetwork, secondNetwork);

        boolean changed = firstNetwork.poles.computeIfAbsent(first, ignored -> new HashSet<>()).add(second);
        changed |= firstNetwork.poles.computeIfAbsent(second, ignored -> new HashSet<>()).add(first);
        if (changed) {
            setDirty();
            syncNetwork(firstNetwork);
        }
    }

    public void disconnect(BlockPos first, BlockPos second) {
        PoleNetwork network = activeNetworks.get(first);
        if (network == null || network != activeNetworks.get(second)) return;
        Set<BlockPos> firstLinks = network.poles.get(first);
        Set<BlockPos> secondLinks = network.poles.get(second);
        boolean changed = firstLinks != null && firstLinks.remove(second);
        changed |= secondLinks != null && secondLinks.remove(first);
        if (!changed) return;
        splitIfNeeded(network);
        setDirty();
    }

    public void removePole(BlockPos polePos) {
        PoleNetwork network = activeNetworks.remove(polePos);
        if (network == null) return;
        network.poles.remove(polePos);
        for (Set<BlockPos> neighbors : network.poles.values()) neighbors.remove(polePos);
        splitIfNeeded(network);
        setDirty();
    }

    private void mergeNetworks(PoleNetwork target, PoleNetwork source) {
        if (target == source) return;
        long combined = target.storedEnergy > Long.MAX_VALUE - source.storedEnergy
                ? Long.MAX_VALUE : target.storedEnergy + source.storedEnergy;
        target.storedEnergy = Math.min(OritechFabricConfig.energyTransmissionPoleCapacity(), combined);
        for (Map.Entry<BlockPos, Set<BlockPos>> entry : source.poles.entrySet()) {
            target.poles.put(entry.getKey(), new HashSet<>(entry.getValue()));
            activeNetworks.put(entry.getKey(), target);
        }
        source.poles.clear();
        source.owner = null;
        target.owner = this;
        target.notifyMembers();
        setDirty();
    }

    private void splitIfNeeded(PoleNetwork previous) {
        List<Map<BlockPos, Set<BlockPos>>> components = findComponents(previous.poles);
        if (components.size() <= 1) {
            if (components.isEmpty()) {
                previous.poles.clear();
                previous.owner = null;
            } else {
                previous.poles.clear();
                previous.poles.putAll(components.getFirst());
                for (BlockPos pos : previous.poles.keySet()) activeNetworks.put(pos, previous);
                previous.owner = this;
                previous.notifyMembers();
            }
            return;
        }

        for (BlockPos pos : previous.poles.keySet()) activeNetworks.remove(pos);
        long energyPerNetwork = previous.storedEnergy / components.size();
        previous.poles.clear();
        previous.owner = null;
        for (Map<BlockPos, Set<BlockPos>> component : components) {
            PoleNetwork network = new PoleNetwork(this, component, energyPerNetwork);
            for (BlockPos pos : component.keySet()) activeNetworks.put(pos, network);
            network.notifyMembers();
        }
    }

    private static List<Map<BlockPos, Set<BlockPos>>> findComponents(Map<BlockPos, Set<BlockPos>> graph) {
        List<Map<BlockPos, Set<BlockPos>>> components = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        for (BlockPos start : graph.keySet()) {
            if (!visited.add(start)) continue;
            Set<BlockPos> component = new LinkedHashSet<>();
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            queue.add(start);
            while (!queue.isEmpty()) {
                BlockPos current = queue.removeFirst();
                component.add(current);
                for (BlockPos next : graph.getOrDefault(current, Set.of())) {
                    if (graph.containsKey(next) && visited.add(next)) queue.addLast(next);
                }
            }
            Map<BlockPos, Set<BlockPos>> componentGraph = new LinkedHashMap<>();
            for (BlockPos pos : component) {
                Set<BlockPos> connected = new HashSet<>();
                for (BlockPos target : graph.getOrDefault(pos, Set.of())) {
                    if (component.contains(target)) connected.add(target);
                }
                componentGraph.put(pos, connected);
            }
            components.add(componentGraph);
        }
        return components;
    }

    private List<PoleNetwork> getUniqueNetworks() {
        return new ArrayList<>(new HashSet<>(activeNetworks.values()));
    }

    private static EnergyTransmissionPoleNetworkData fromNetworks(List<PoleNetwork> networks) {
        EnergyTransmissionPoleNetworkData data = new EnergyTransmissionPoleNetworkData();
        for (PoleNetwork network : networks) {
            network.owner = data;
            for (BlockPos polePos : network.poles.keySet()) data.activeNetworks.put(polePos, network);
        }
        return data;
    }

    private void networkEnergyCommitted(PoleNetwork network) {
        setDirty();
        syncNetwork(network);
    }

    private void syncNetwork(PoleNetwork network) {
        if (serverLevel == null) return;
        for (BlockPos polePos : network.poles.keySet()) {
            if (serverLevel.getBlockEntity(polePos) instanceof EnergyTransmissionPoleBlockEntity pole) {
                pole.updateClientEnergy(network.storedEnergy);
            }
        }
    }

    private record PoleEntry(BlockPos pos, Set<BlockPos> connections) {
        private static final Codec<PoleEntry> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        BlockPos.CODEC.fieldOf("pos").forGetter(PoleEntry::pos),
                        POSITION_SET_CODEC.fieldOf("cons").forGetter(PoleEntry::connections)
                ).apply(instance, PoleEntry::new));
    }

    /** One persistent energy buffer shared by every pole in a connected component. */
    public static final class PoleNetwork extends SnapshotParticipant<Long> implements EnergyStorage {
        private static final Codec<PoleNetwork> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        Codec.LONG.fieldOf("energy").forGetter(network -> network.storedEnergy),
                        PoleEntry.CODEC.listOf().fieldOf("poles").forGetter(PoleNetwork::entries)
                ).apply(instance, PoleNetwork::fromEntries));

        private final Map<BlockPos, Set<BlockPos>> poles;
        private long storedEnergy;
        private transient EnergyTransmissionPoleNetworkData owner;

        private PoleNetwork(EnergyTransmissionPoleNetworkData owner,
                            Map<BlockPos, Set<BlockPos>> poles, long storedEnergy) {
            this.owner = owner;
            this.poles = new LinkedHashMap<>();
            poles.forEach((pos, neighbors) -> this.poles.put(pos, new HashSet<>(neighbors)));
            this.storedEnergy = Math.min(OritechFabricConfig.energyTransmissionPoleCapacity(),
                    Math.max(0L, storedEnergy));
        }

        private List<PoleEntry> entries() {
            return poles.entrySet().stream()
                    .map(entry -> new PoleEntry(entry.getKey(), Set.copyOf(entry.getValue())))
                    .toList();
        }

        private static PoleNetwork fromEntries(long energy, List<PoleEntry> entries) {
            Map<BlockPos, Set<BlockPos>> graph = new LinkedHashMap<>();
            for (PoleEntry entry : entries) graph.put(entry.pos(), new HashSet<>(entry.connections()));
            return new PoleNetwork(null, graph, energy);
        }

        @Override protected Long createSnapshot() { return storedEnergy; }
        @Override protected void readSnapshot(Long snapshot) { storedEnergy = snapshot; }
        @Override protected void onFinalCommit() {
            if (owner != null) owner.networkEnergyCommitted(this);
        }

        @Override public boolean supportsInsertion() { return storedEnergy < getCapacity(); }

        @Override
        public long insert(long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notNegative(maxAmount);
            long inserted = Math.min(maxAmount, Math.max(0L, getCapacity() - storedEnergy));
            if (inserted <= 0L) return 0L;
            updateSnapshots(transaction);
            storedEnergy += inserted;
            return inserted;
        }

        @Override public boolean supportsExtraction() { return storedEnergy > 0L; }

        @Override
        public long extract(long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notNegative(maxAmount);
            long extracted = Math.min(maxAmount, storedEnergy);
            if (extracted <= 0L) return 0L;
            updateSnapshots(transaction);
            storedEnergy -= extracted;
            return extracted;
        }

        @Override public long getAmount() { return storedEnergy; }
        @Override public long getCapacity() { return OritechFabricConfig.energyTransmissionPoleCapacity(); }
        public Set<BlockPos> getPoles() { return Set.copyOf(poles.keySet()); }
        public Set<BlockPos> getConnections(BlockPos polePos) {
            return Set.copyOf(poles.getOrDefault(polePos, Set.of()));
        }

        private void notifyMembers() {
            if (owner != null) owner.syncNetwork(this);
        }
    }
}
