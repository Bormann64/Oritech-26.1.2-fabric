package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Energy pole controller, reciprocal pole links, and its two-core multiblock. */
public final class EnergyTransmissionPoleBlockEntity extends net.minecraft.world.level.block.entity.BlockEntity {
    private static final List<Vec3i> CORE_POSITIONS = List.of(
            new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0));

    private final ArrayList<BlockPos> connectedCores = new ArrayList<>();
    private final Set<ConnectionTarget> connections = new HashSet<>();
    private long clientNetworkEnergy;

    // Resolve the network at each operation so cached handlers survive merge/split changes.
    private final EnergyStorage networkAdapter = new EnergyStorage() {
        private EnergyTransmissionPoleNetworkData.PoleNetwork network() { return getNetworkStorage(); }
        @Override public boolean supportsInsertion() { return network() != null && network().supportsInsertion(); }
        @Override public long insert(long amount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext tx) {
            return network() == null ? 0L : network().insert(amount, tx);
        }
        @Override public boolean supportsExtraction() { return network() != null && network().supportsExtraction(); }
        @Override public long extract(long amount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext tx) {
            return network() == null ? 0L : network().extract(amount, tx);
        }
        @Override public long getAmount() { return network() == null ? 0L : network().getAmount(); }
        @Override public long getCapacity() {
            return network() == null ? OritechFabricConfig.energyTransmissionPoleCapacity() : network().getCapacity();
        }
    };

    private final EnergyStorage outputAdapter = new EnergyStorage() {
        @Override public boolean supportsInsertion() { return false; }
        @Override public long insert(long amount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext tx) { return 0L; }
        @Override public boolean supportsExtraction() { return networkAdapter.supportsExtraction(); }
        @Override public long extract(long amount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext tx) {
            return networkAdapter.extract(amount, tx);
        }
        @Override public long getAmount() { return networkAdapter.getAmount(); }
        @Override public long getCapacity() { return networkAdapter.getCapacity(); }
    };

    public EnergyTransmissionPoleBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.ENERGY_TRANSMISSION_POLE_TYPE, pos, state);
    }

    public Direction getFacingForMultiblock() {
        return getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite();
    }

    public List<Vec3i> getCorePositions() { return CORE_POSITIONS; }
    public ArrayList<BlockPos> getConnectedCores() { return connectedCores; }
    public Set<ConnectionTarget> getConnections() { return Set.copyOf(connections); }

    public ConnectionTarget getConnectionData() {
        return new ConnectionTarget(worldPosition, getFacingForMultiblock());
    }

    public EnergyStorage getEnergyStorage(Direction side) {
        if (level == null || level.isClientSide()) return null;
        Direction outputFace = getFacingForMultiblock().getCounterClockWise();
        return side != null && side == outputFace ? outputAdapter : networkAdapter;
    }

    public EnergyTransmissionPoleNetworkData.PoleNetwork getNetworkStorage() {
        return level instanceof ServerLevel serverLevel
                ? EnergyTransmissionPoleNetworkData.get(serverLevel).getNetwork(worldPosition)
                : null;
    }

    public long getDisplayedEnergy() {
        if (level != null && level.isClientSide()) return clientNetworkEnergy;
        EnergyTransmissionPoleNetworkData.PoleNetwork network = getNetworkStorage();
        return network == null ? clientNetworkEnergy : network.getAmount();
    }

    void updateClientEnergy(long amount) {
        clientNetworkEnergy = amount;
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void syncBlockEntity() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public void serverTick(ServerLevel serverLevel) {
        EnergyTransmissionPoleNetworkData data = EnergyTransmissionPoleNetworkData.get(serverLevel);
        data.ensurePole(worldPosition);
        boolean stale = connections.removeIf(connection -> !data.isConnected(worldPosition, connection.pos()));
        if (stale) syncBlockEntity();

        Direction outputDirection = getFacingForMultiblock().getCounterClockWise();
        BlockPos outputPos = worldPosition.relative(outputDirection);
        EnergyStorage target = EnergyStorage.SIDED.find(serverLevel, outputPos, outputDirection.getOpposite());
        EnergyStorage source = data.getNetwork(worldPosition);
        if (target == null || target == source) return;

        long available = Math.min(Integer.MAX_VALUE, source.getAmount());
        if (available <= 0L) return;
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = target.insert(available, transaction);
            if (inserted <= 0L || inserted > available) return;
            long extracted = source.extract(inserted, transaction);
            if (extracted == inserted) transaction.commit();
        }
    }

    public boolean assignNewTarget(BlockPos requestedTarget, Player player) {
        if (!(level instanceof ServerLevel serverLevel)) return false;
        BlockPos targetPos = requestedTarget;
        BlockState requestedState = serverLevel.getBlockState(targetPos);
        if (requestedState.getBlock() instanceof FabricMachineCoreBlock
                && requestedState.getValue(FabricMachineCoreBlock.USED)
                && serverLevel.getBlockEntity(targetPos) instanceof FabricMachineCoreBlockEntity core) {
            targetPos = core.getControllerPos();
        }
        final BlockPos resolvedTarget = targetPos;

        int distance = resolvedTarget.distManhattan(worldPosition);
        int minRange = OritechFabricConfig.energyTransmissionPoleMinRange();
        int maxRange = OritechFabricConfig.energyTransmissionPoleMaxRange();
        if (distance < minRange || distance > maxRange) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                    "message.oritech.target_designator.pole_dist_invalid", minRange, maxRange, distance));
            return false;
        }
        if (resolvedTarget.equals(worldPosition)
                || !(serverLevel.getBlockEntity(resolvedTarget) instanceof EnergyTransmissionPoleBlockEntity targetPole)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                    "message.oritech.target_designator.pole_position_invalid"));
            return false;
        }

        EnergyTransmissionPoleNetworkData data = EnergyTransmissionPoleNetworkData.get(serverLevel);
        boolean alreadyConnected = connections.stream().anyMatch(connection ->
                connection.pos().equals(resolvedTarget));
        if (alreadyConnected) {
            connections.removeIf(connection -> connection.pos().equals(resolvedTarget));
            targetPole.removeIncomingConnection(worldPosition);
            data.disconnect(worldPosition, resolvedTarget);
            syncBlockEntity();
            targetPole.syncBlockEntity();
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                    "message.oritech.target_designator.removing_pole_connection"));
            return true;
        }

        connections.add(targetPole.getConnectionData());
        targetPole.connections.add(getConnectionData());
        data.connect(worldPosition, resolvedTarget);
        syncBlockEntity();
        targetPole.syncBlockEntity();
        player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                "message.oritech.target_designator.connected_poles"));
        return true;
    }

    private void removeIncomingConnection(BlockPos source) {
        if (connections.removeIf(connection -> connection.pos().equals(source))) syncBlockEntity();
    }

    public void onRemoved() {
        if (!(level instanceof ServerLevel serverLevel)) return;
        for (ConnectionTarget target : List.copyOf(connections)) {
            if (serverLevel.getBlockEntity(target.pos()) instanceof EnergyTransmissionPoleBlockEntity other) {
                other.removeIncomingConnection(worldPosition);
            }
        }
        connections.clear();
        EnergyTransmissionPoleNetworkData.get(serverLevel).removePole(worldPosition);
    }

    public boolean placeNextCore(ServerLevel serverLevel, Player player, ItemStack heldStack) {
        if (heldStack.isEmpty() || !(heldStack.getItem() instanceof net.minecraft.world.item.BlockItem blockItem)
                || !(blockItem.getBlock() instanceof FabricMachineCoreBlock)
                || getBlockState().getValue(EnergyTransmissionPoleBlock.ASSEMBLED)) return false;

        Direction facing = getFacingForMultiblock();
        for (Vec3i offset : CORE_POSITIONS) {
            BlockPos target = worldPosition.offset(rotatePosition(offset, facing));
            BlockState targetState = serverLevel.getBlockState(target);
            if (!targetState.isAir() && !targetState.canBeReplaced()) continue;
            serverLevel.setBlockAndUpdate(target, OritechFabricContent.MACHINE_CORE_BLOCK.defaultBlockState());
            if (!player.isCreative()) heldStack.shrink(1);
            return true;
        }
        return false;
    }

    public boolean assembleMultiblock(ServerLevel serverLevel) {
        if (getBlockState().getValue(EnergyTransmissionPoleBlock.ASSEMBLED)) return true;
        Direction facing = getFacingForMultiblock();
        List<BlockPos> found = new ArrayList<>(CORE_POSITIONS.size());
        for (Vec3i offset : CORE_POSITIONS) {
            BlockPos corePos = worldPosition.offset(rotatePosition(offset, facing));
            BlockState state = serverLevel.getBlockState(corePos);
            if (!(state.getBlock() instanceof FabricMachineCoreBlock)
                    || state.getValue(FabricMachineCoreBlock.USED)
                    || !(serverLevel.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity)) return false;
            found.add(corePos);
        }

        connectedCores.clear();
        for (BlockPos corePos : found) {
            serverLevel.setBlockAndUpdate(corePos,
                    serverLevel.getBlockState(corePos).setValue(FabricMachineCoreBlock.USED, true));
            if (!(serverLevel.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity core)) {
                disconnectCores(serverLevel);
                return false;
            }
            core.setControllerPos(worldPosition);
            connectedCores.add(corePos);
        }
        serverLevel.setBlockAndUpdate(worldPosition,
                getBlockState().setValue(EnergyTransmissionPoleBlock.ASSEMBLED, true));
        setChanged();
        return true;
    }

    public void onCoreBroken(BlockPos brokenCore) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        disconnectCores(serverLevel);
        BlockState state = getBlockState();
        if (state.getValue(EnergyTransmissionPoleBlock.ASSEMBLED)) {
            serverLevel.setBlockAndUpdate(worldPosition,
                    state.setValue(EnergyTransmissionPoleBlock.ASSEMBLED, false));
        }
        setChanged();
    }

    public void onControllerBroken() {
        if (!(level instanceof ServerLevel serverLevel)) return;
        disconnectCores(serverLevel);
        setChanged();
    }

    private void disconnectCores(ServerLevel serverLevel) {
        for (BlockPos corePos : List.copyOf(connectedCores)) {
            if (serverLevel.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity core) {
                BlockState state = serverLevel.getBlockState(corePos);
                if (state.getBlock() instanceof FabricMachineCoreBlock
                        && state.getValue(FabricMachineCoreBlock.USED)) {
                    serverLevel.setBlockAndUpdate(corePos,
                            state.setValue(FabricMachineCoreBlock.USED, false));
                }
                core.clearController();
            }
        }
        connectedCores.clear();
    }

    private static Vec3i rotatePosition(Vec3i relative, Direction facing) {
        return switch (facing) {
            case NORTH -> new BlockPos(relative.getZ(), relative.getY(), relative.getX());
            case WEST -> new BlockPos(relative.getX(), relative.getY(), -relative.getZ());
            case SOUTH -> new BlockPos(-relative.getZ(), relative.getY(), -relative.getX());
            case EAST -> new BlockPos(-relative.getX(), relative.getY(), relative.getZ());
            default -> relative;
        };
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        var cores = output.childrenList("ConnectedCores");
        for (BlockPos corePos : connectedCores) {
            cores.addChild().store("pos", BlockPos.CODEC, corePos.subtract(worldPosition));
        }
        var connectionList = output.childrenList("ConnectionData");
        for (ConnectionTarget connection : connections) {
            var child = connectionList.addChild();
            child.store("pos", BlockPos.CODEC, connection.pos());
            child.putInt("direction", connection.facing().ordinal());
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        connectedCores.clear();
        for (var coreData : input.childrenListOrEmpty("ConnectedCores")) {
            coreData.read("pos", BlockPos.CODEC)
                    .ifPresent(offset -> connectedCores.add(worldPosition.offset(offset)));
        }
        connections.clear();
        for (var connectionData : input.childrenListOrEmpty("ConnectionData")) {
            var pos = connectionData.read("pos", BlockPos.CODEC);
            int direction = connectionData.getIntOr("direction", -1);
            if (pos.isPresent() && direction >= 0 && direction < Direction.values().length) {
                connections.add(new ConnectionTarget(pos.get(), Direction.values()[direction]));
            }
        }
        clientNetworkEnergy = Math.max(0L, input.getLongOr("NetworkEnergy", 0L));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        if (level instanceof ServerLevel serverLevel) {
            tag.putLong("NetworkEnergy",
                    EnergyTransmissionPoleNetworkData.get(serverLevel).getNetwork(worldPosition).getAmount());
        } else {
            tag.putLong("NetworkEnergy", clientNetworkEnergy);
        }
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public record ConnectionTarget(BlockPos pos, Direction facing) {
    }
}
