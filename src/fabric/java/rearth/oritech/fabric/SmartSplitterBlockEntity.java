package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

/**
 * Transactional one-slot distributor. Inventory and scheduler fields are
 * snapshotted by a single participant, so rollback cannot leave reservations
 * or cursors out of sync with the stored ItemVariant.
 */
public final class SmartSplitterBlockEntity extends BlockEntity {
    public static final int OVERFLOW_DELAY = 20;
    private static final int TICK_INTERVAL = 5;
    private static final Direction[] OUTPUT_DIRECTIONS = {
            Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST
    };

    private ItemStack stored = ItemStack.EMPTY;
    private final int[] reservations = new int[OUTPUT_DIRECTIONS.length];
    private final long[] lastProgress = new long[OUTPUT_DIRECTIONS.length];
    private final EnumSet<Direction> insertedInputSides = EnumSet.noneOf(Direction.class);
    private final EnumMap<Direction, SideStorage> sidedStorages = new EnumMap<>(Direction.class);
    private final SideStorage unsidedStorage = new SideStorage(null);
    private final SplitterParticipant participant = new SplitterParticipant();

    private SplitMode mode = SplitMode.STRICT;
    private int remainderCursor;
    private int roundRobinCursor;

    public SmartSplitterBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.SMART_SPLITTER_TYPE, pos, state);
        for (Direction direction : Direction.values()) {
            sidedStorages.put(direction, new SideStorage(direction));
        }
    }

    public SingleSlotStorage<ItemVariant> getStorage(@Nullable Direction side) {
        return side == null ? unsidedStorage : sidedStorages.get(side);
    }

    public ItemStack getStoredStack() {
        return stored.copy();
    }

    public void clearStoredStackForDrop() {
        stored = ItemStack.EMPTY;
        Arrays.fill(reservations, 0);
        insertedInputSides.clear();
        setChanged();
    }

    public SplitMode getMode() {
        return mode;
    }

    public int getReservation(Direction direction) {
        return direction.getAxis().isHorizontal() ? reservations[outputIndex(direction)] : 0;
    }

    public long getLastProgress(Direction direction) {
        return direction.getAxis().isHorizontal() ? lastProgress[outputIndex(direction)] : 0;
    }

    public int getRemainderCursor() {
        return remainderCursor;
    }

    public int getRoundRobinCursor() {
        return roundRobinCursor;
    }

    public boolean hasPendingInputSide(Direction direction) {
        return insertedInputSides.contains(direction);
    }

    public SplitMode cycleMode() {
        mode = mode.next();
        if (mode != SplitMode.ROUND_ROBIN) {
            rebalanceStoredItems();
        } else {
            normalizeRoundRobinCursor();
            setChanged();
        }
        return mode;
    }

    public void onOutputConfigurationChanged() {
        if (mode == SplitMode.ROUND_ROBIN) {
            normalizeRoundRobinCursor();
            setChanged();
        } else {
            rebalanceStoredItems();
        }
    }

    public void serverTick(Level level) {
        if (level.isClientSide() || stored.isEmpty() || level.getGameTime() % TICK_INTERVAL != 0) return;
        if (mode == SplitMode.OVERFLOW) redistributeStaleReservations(level.getGameTime());
    }

    private long insert(
            @Nullable Direction side,
            ItemVariant resource,
            long maxAmount,
            TransactionContext transaction) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        if (maxAmount == 0) return 0;
        if (side != null && side.getAxis().isHorizontal()
                && SmartSplitterBlock.isOutput(getBlockState(), side)) {
            return 0;
        }
        if (!stored.isEmpty() && !ItemVariant.of(stored).equals(resource)) return 0;

        int capacity = resource.toStack().getMaxStackSize();
        int current = stored.isEmpty() ? 0 : stored.getCount();
        int accepted = (int) Math.min(maxAmount, Math.max(0, capacity - current));
        if (accepted <= 0) return 0;

        boolean wasEmpty = stored.isEmpty();
        participant.updateSnapshots(transaction);
        if (wasEmpty) {
            stored = resource.toStack(accepted);
        } else {
            stored.grow(accepted);
        }

        if (side != null && side.getAxis().isHorizontal()
                && SmartSplitterBlock.getSideMode(getBlockState(), side) == SmartSplitterBlock.SideMode.CLOSED) {
            insertedInputSides.add(side);
        }

        if (mode == SplitMode.ROUND_ROBIN) {
            if (wasEmpty) normalizeRoundRobinCursor();
        } else {
            addReservations(accepted, activeOutputs(), transaction);
        }
        return accepted;
    }

    private long extract(
            @Nullable Direction side,
            ItemVariant resource,
            long maxAmount,
            TransactionContext transaction) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        configureOutputOnExtractionProbe(side);
        if (maxAmount == 0 || side == null || !side.getAxis().isHorizontal()
                || !isConfiguredOutput(side) || stored.isEmpty()
                || !ItemVariant.of(stored).equals(resource)) {
            return 0;
        }

        int index = outputIndex(side);
        long allowed = maxAmount;
        if (mode == SplitMode.ROUND_ROBIN) {
            if (currentRoundRobinOutput() != side) return 0;
        } else {
            allowed = Math.min(allowed, reservations[index]);
            if (allowed <= 0) return 0;
        }

        int extracted = (int) Math.min(allowed, stored.getCount());
        if (extracted <= 0) return 0;

        participant.updateSnapshots(transaction);
        stored.shrink(extracted);
        if (stored.isEmpty()) stored = ItemStack.EMPTY;
        lastProgress[index] = gameTime();

        if (mode == SplitMode.ROUND_ROBIN) {
            advanceRoundRobin(side);
        } else {
            reservations[index] = Math.max(0, reservations[index] - extracted);
        }
        return extracted;
    }

    private void configureOutputOnExtractionProbe(@Nullable Direction side) {
        if (side == null || !side.getAxis().isHorizontal() || isConfiguredOutput(side)
                || level == null || level.isClientSide() || isRemoved()) return;

        BlockState updated = SmartSplitterBlock.setSideMode(
                getBlockState(), side, SmartSplitterBlock.SideMode.OUTPUT);
        level.setBlock(worldPosition, updated, Block.UPDATE_ALL);
        onOutputConfigurationChanged();
    }

    private void addReservations(int amount, List<Direction> outputs, TransactionContext transaction) {
        if (amount <= 0 || outputs.isEmpty()) return;
        participant.updateSnapshots(transaction);
        distribute(amount, outputs, gameTime());
    }

    private void distribute(int amount, List<Direction> outputs, long now) {
        if (amount <= 0 || outputs.isEmpty()) return;
        int evenShare = amount / outputs.size();
        if (evenShare > 0) {
            for (Direction output : outputs) addReservation(output, evenShare, now);
        }

        int remainder = amount % outputs.size();
        while (remainder > 0) {
            Direction output = nextOutput(outputs, remainderCursor);
            addReservation(output, 1, now);
            remainderCursor = (outputIndex(output) + 1) % OUTPUT_DIRECTIONS.length;
            remainder--;
        }
    }

    private void addReservation(Direction output, int amount, long now) {
        int index = outputIndex(output);
        if (reservations[index] == 0) lastProgress[index] = now;
        reservations[index] += amount;
    }

    private void rebalanceStoredItems() {
        Arrays.fill(reservations, 0);
        if (mode != SplitMode.ROUND_ROBIN) {
            List<Direction> outputs = activeOutputs();
            if (!outputs.isEmpty() && !stored.isEmpty()) {
                distribute(stored.getCount(), outputs, gameTime());
            }
        }
        setChanged();
    }

    private void redistributeStaleReservations(long now) {
        List<Direction> active = activeOutputs();
        if (active.size() < 2) return;

        List<Direction> stale = new ArrayList<>();
        List<Direction> recipients = new ArrayList<>();
        for (Direction output : active) {
            int index = outputIndex(output);
            if (reservations[index] > 0 && now - lastProgress[index] >= OVERFLOW_DELAY) {
                stale.add(output);
            } else {
                recipients.add(output);
            }
        }

        if (stale.isEmpty() || recipients.isEmpty()) return;
        int reclaimed = 0;
        for (Direction output : stale) {
            int index = outputIndex(output);
            reclaimed += reservations[index];
            reservations[index] = 0;
        }
        distribute(reclaimed, recipients, now);
        setChanged();
    }

    private void normalizeRoundRobinCursor() {
        Direction current = currentRoundRobinOutput();
        if (current != null) roundRobinCursor = outputIndex(current);
    }

    private void advanceRoundRobin(Direction completedOutput) {
        List<Direction> outputs = activeOutputs();
        if (outputs.isEmpty()) return;
        roundRobinCursor = outputIndex(nextOutput(outputs, outputIndex(completedOutput) + 1));
    }

    private @Nullable Direction currentRoundRobinOutput() {
        List<Direction> outputs = activeOutputs();
        return outputs.isEmpty() ? null : nextOutput(outputs, roundRobinCursor);
    }

    private static Direction nextOutput(List<Direction> outputs, int start) {
        for (int offset = 0; offset < OUTPUT_DIRECTIONS.length; offset++) {
            Direction candidate = OUTPUT_DIRECTIONS[Math.floorMod(start + offset, OUTPUT_DIRECTIONS.length)];
            if (outputs.contains(candidate)) return candidate;
        }
        throw new IllegalStateException("No splitter output available");
    }

    private List<Direction> activeOutputs() {
        List<Direction> result = new ArrayList<>(OUTPUT_DIRECTIONS.length);
        for (Direction direction : OUTPUT_DIRECTIONS) {
            if (isConfiguredOutput(direction)) result.add(direction);
        }
        return result;
    }

    private boolean isConfiguredOutput(Direction direction) {
        return direction.getAxis().isHorizontal()
                && SmartSplitterBlock.isOutput(getBlockState(), direction);
    }

    private long gameTime() {
        return level == null ? 0 : level.getGameTime();
    }

    private static int outputIndex(Direction direction) {
        return switch (direction) {
            case NORTH -> 0;
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> throw new IllegalArgumentException("Not a horizontal direction: " + direction);
        };
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("inventory", ItemStack.OPTIONAL_CODEC, stored);
        output.putInt("split_mode", mode.ordinal());
        output.putInt("remainder_cursor", remainderCursor);
        output.putInt("round_robin_cursor", roundRobinCursor);
        for (Direction direction : OUTPUT_DIRECTIONS) {
            int index = outputIndex(direction);
            String name = direction.getName();
            output.putInt("reserved_" + name, reservations[index]);
            output.putLong("last_progress_" + name, lastProgress[index]);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        stored = input.read("inventory", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        mode = SplitMode.fromOrdinal(input.getIntOr("split_mode", 0));
        remainderCursor = Math.floorMod(input.getIntOr("remainder_cursor", 0), OUTPUT_DIRECTIONS.length);
        roundRobinCursor = Math.floorMod(input.getIntOr("round_robin_cursor", 0), OUTPUT_DIRECTIONS.length);
        for (Direction direction : OUTPUT_DIRECTIONS) {
            int index = outputIndex(direction);
            String name = direction.getName();
            reservations[index] = Math.max(0, input.getIntOr("reserved_" + name, 0));
            lastProgress[index] = input.getLongOr("last_progress_" + name, 0);
        }
        insertedInputSides.clear();
    }

    private final class SideStorage implements SingleSlotStorage<ItemVariant> {
        private final @Nullable Direction side;

        private SideStorage(@Nullable Direction side) {
            this.side = side;
        }

        @Override
        public ItemVariant getResource() {
            configureOutputOnExtractionProbe(side);
            return stored.isEmpty() ? ItemVariant.blank() : ItemVariant.of(stored);
        }

        @Override
        public long getAmount() {
            return stored.getCount();
        }

        @Override
        public long getCapacity() {
            if (side != null && side.getAxis().isHorizontal() && isConfiguredOutput(side)) return 0;
            return stored.isEmpty() ? 64 : stored.getMaxStackSize();
        }

        @Override
        public boolean isResourceBlank() {
            return stored.isEmpty();
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            return SmartSplitterBlockEntity.this.insert(side, resource, maxAmount, transaction);
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            return SmartSplitterBlockEntity.this.extract(side, resource, maxAmount, transaction);
        }
    }

    private final class SplitterParticipant extends SnapshotParticipant<SplitterSnapshot> {
        @Override
        protected SplitterSnapshot createSnapshot() {
            return new SplitterSnapshot(
                    stored.copy(),
                    reservations.clone(),
                    lastProgress.clone(),
                    insertedInputSides.clone(),
                    mode,
                    remainderCursor,
                    roundRobinCursor);
        }

        @Override
        protected void readSnapshot(SplitterSnapshot snapshot) {
            stored = snapshot.stored().copy();
            System.arraycopy(snapshot.reservations(), 0, reservations, 0, reservations.length);
            System.arraycopy(snapshot.lastProgress(), 0, lastProgress, 0, lastProgress.length);
            insertedInputSides.clear();
            insertedInputSides.addAll(snapshot.insertedInputSides());
            mode = snapshot.mode();
            remainderCursor = snapshot.remainderCursor();
            roundRobinCursor = snapshot.roundRobinCursor();
        }

        @Override
        protected void onFinalCommit() {
            applyCommittedInputSides();
            setChanged();
        }
    }

    private void applyCommittedInputSides() {
        if (!insertedInputSides.isEmpty()) {
            if (level != null && !isRemoved()) {
                BlockState updated = getBlockState();
                for (Direction side : insertedInputSides) {
                    if (SmartSplitterBlock.getSideMode(updated, side) == SmartSplitterBlock.SideMode.CLOSED) {
                        updated = SmartSplitterBlock.setSideMode(updated, side, SmartSplitterBlock.SideMode.INPUT);
                    }
                }
                if (updated != getBlockState()) level.setBlock(worldPosition, updated, Block.UPDATE_ALL);
            }
            insertedInputSides.clear();
        }
    }

    private record SplitterSnapshot(
            ItemStack stored,
            int[] reservations,
            long[] lastProgress,
            EnumSet<Direction> insertedInputSides,
            SplitMode mode,
            int remainderCursor,
            int roundRobinCursor) {
    }

    public enum SplitMode {
        STRICT,
        OVERFLOW,
        ROUND_ROBIN;

        public SplitMode next() {
            return values()[(ordinal() + 1) % values().length];
        }

        private static SplitMode fromOrdinal(int ordinal) {
            return values()[Math.clamp(ordinal, 0, values().length - 1)];
        }

        public String translationKey() {
            return "message.oritech.smart_splitter.mode." + name().toLowerCase(Locale.ROOT);
        }
    }
}
