package rearth.oritech.fabric;

import com.geckolib.animatable.manager.AnimatableManager;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ExtractionOnlyStorage;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PumpBlockEntity extends FabricPoweredBlockEntity {
    public static final long CAPACITY = 20_000L;
    public static final long MAX_INSERTION_PER_TICK = 1_000L;
    public static final long ENERGY_PER_BLOCK = 512L;
    public static final long FLUID_CAPACITY = 16L * FluidConstants.BUCKET;
    public static final long FLUID_PER_SOURCE = FluidConstants.BUCKET;

    private static final int PUMP_RATE_TICKS = 5;
    private static final int SEARCH_RETRY_TICKS = 62;
    private static final int SEARCH_BATCH_PER_TICK = 256;
    private static final int MAX_SEARCH_POSITIONS = 100_000;
    private static final int MAX_VERTICAL_SCAN = 384;

    private static final TagKey<Fluid> INFINITE_FLUIDS = TagKey.create(
            Registries.FLUID, Identifier.fromNamespaceAndPath("oritech", "pump/infinite"));

    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WORKING_ANIMATION = RawAnimation.begin().thenLoop("working");

    private final FabricFluidTank fluidTank = new FabricFluidTank(FLUID_CAPACITY, this::setChanged);
    private final Storage<FluidVariant> outputPort = new ExtractionOnlyStorage<>() {
        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            return fluidTank.extract(resource, maxAmount, transaction);
        }

        @Override
        public java.util.Iterator<net.fabricmc.fabric.api.transfer.v1.storage.StorageView<FluidVariant>> iterator() {
            return fluidTank.iterator();
        }
    };
    private final Deque<BlockPos> searchFrontier = new ArrayDeque<>();
    private final Deque<BlockPos> pendingLiquidPositions = new ArrayDeque<>();
    private final Set<Long> checkedPositions = new HashSet<>();

    private FluidVariant searchFluid = FluidVariant.blank();
    private boolean searchActive;
    private long lastSearchAttempt = Long.MIN_VALUE;
    private long lastWorkTime;

    public PumpBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.PUMP_TYPE, pos, state, CAPACITY);
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        return super.receiveEnergy(Math.min(maxReceive, MAX_INSERTION_PER_TICK));
    }

    public Storage<FluidVariant> getFluidStorage() {
        return outputPort;
    }

    public long getStoredFluidAmount() {
        return fluidTank.amount;
    }

    public String getFluidLabel() {
        return fluidTank.variant.isBlank() ? "empty" : fluidTank.variant.toString();
    }

    public boolean isBusy(long gameTime) {
        return gameTime - lastWorkTime < 40;
    }

    public String getStatus(long gameTime, int redstonePower) {
        if (searchActive) return "Searching for fluid";
        if (pendingLiquidPositions.isEmpty() && gameTime - lastSearchAttempt < SEARCH_RETRY_TICKS) {
            return "No fluid source found";
        }
        if (redstonePower > 0) return "Disabled by redstone";
        if (storedEnergy < ENERGY_PER_BLOCK) return "Insufficient energy";
        if (fluidTank.amount > FLUID_CAPACITY - FLUID_PER_SOURCE) return "Tank full";
        if (pendingLiquidPositions.isEmpty()) return "Ready to scan";
        return "Pumping " + searchFluid + " · " + pendingLiquidPositions.size() + " source positions";
    }

    public void serverTick(ServerLevel level) {
        long gameTime = level.getGameTime();

        if (searchActive) {
            processSearchBatch(level);
        } else if (pendingLiquidPositions.isEmpty()
                && (lastSearchAttempt == Long.MIN_VALUE
                    || gameTime - lastSearchAttempt >= SEARCH_RETRY_TICKS)) {
            beginSearch(level);
        }

        if (gameTime % PUMP_RATE_TICKS != 0
                || level.getBestNeighborSignal(worldPosition) > 0
                || storedEnergy < ENERGY_PER_BLOCK
                || pendingLiquidPositions.isEmpty()
                || fluidTank.amount > FLUID_CAPACITY - FLUID_PER_SOURCE) {
            setWorking(isBusy(gameTime));
            return;
        }

        BlockPos target = pendingLiquidPositions.peekLast();
        if (target == null) {
            setWorking(false);
            return;
        }

        FluidState fluidState = level.getFluidState(target);
        if (!fluidState.isSource() || !FluidVariant.of(fluidState.getType()).equals(searchFluid)) {
            pendingLiquidPositions.pollLast();
            setChanged();
            setWorking(false);
            return;
        }

        FluidVariant variant = FluidVariant.of(fluidState.getType());
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = fluidTank.insert(variant, FLUID_PER_SOURCE, transaction);
            if (inserted != FLUID_PER_SOURCE) {
                setWorking(false);
                return;
            }

            if (!fluidState.is(INFINITE_FLUIDS)) {
                level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
            }
            transaction.commit();
        }

        pendingLiquidPositions.pollLast();
        storedEnergy -= ENERGY_PER_BLOCK;
        lastWorkTime = gameTime;
        setChanged();
        setWorking(true);
    }

    /**
     * The original pump lowers its toolhead through replaceable blocks until
     * it reaches a fluid source or solid ground. The Fabric port keeps this
     * scan internal and bounds it to the world height.
     */
    private void beginSearch(ServerLevel level) {
        lastSearchAttempt = level.getGameTime();
        searchFrontier.clear();
        pendingLiquidPositions.clear();
        checkedPositions.clear();
        searchFluid = FluidVariant.blank();
        searchActive = false;

        BlockPos cursor = worldPosition;
        for (int depth = 0; depth < MAX_VERTICAL_SCAN; depth++) {
            BlockPos below = cursor.below();
            FluidState state = level.getFluidState(below);

            if (!state.isEmpty()) {
                if (!state.isSource()) return;
                searchFluid = FluidVariant.of(state.getType());
                searchFrontier.addLast(below.immutable());
                checkedPositions.add(below.asLong());
                searchActive = true;
                setChanged();
                return;
            }

            BlockState blockState = level.getBlockState(below);
            if (blockState.is(OritechFabricContent.PUMP_TRUNK_BLOCK)) {
                cursor = below;
                continue;
            }
            if (!blockState.canBeReplaced()) return;
            level.setBlockAndUpdate(below, OritechFabricContent.PUMP_TRUNK_BLOCK.defaultBlockState());
            cursor = below;
            if (cursor.getY() <= level.getMinY()) return;
        }
    }

    private void processSearchBatch(ServerLevel level) {
        int processed = 0;
        boolean foundInfiniteFluid = false;

        while (!searchFrontier.isEmpty() && processed < SEARCH_BATCH_PER_TICK
                && pendingLiquidPositions.size() < MAX_SEARCH_POSITIONS) {
            BlockPos current = searchFrontier.removeFirst();
            processed++;

            FluidState state = level.getFluidState(current);
            if (state.isEmpty() || !FluidVariant.of(state.getType()).equals(searchFluid)) continue;

            pendingLiquidPositions.addLast(current.immutable());
            if (state.is(INFINITE_FLUIDS)) {
                foundInfiniteFluid = true;
                break;
            }

            for (BlockPos neighbour : neighbours(current)) {
                long key = neighbour.asLong();
                if (checkedPositions.add(key)) {
                    searchFrontier.addLast(neighbour);
                }
            }
        }

        if (foundInfiniteFluid || searchFrontier.isEmpty()
                || pendingLiquidPositions.size() >= MAX_SEARCH_POSITIONS) {
            searchActive = false;
            searchFrontier.clear();
            lastSearchAttempt = level.getGameTime();
        }
        setChanged();
    }

    private static List<BlockPos> neighbours(BlockPos pos) {
        return List.of(pos.below(), pos.above(), pos.north(), pos.east(), pos.south(), pos.west());
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        fluidTank.write(output, "Fluid");
        output.store("SearchFluid", FluidVariant.CODEC, searchFluid);
        output.putBoolean("SearchActive", searchActive);
        output.putLong("LastSearchAttempt", lastSearchAttempt);
        output.putLong("LastWorkTime", lastWorkTime);

        var frontier = output.childrenList("SearchFrontier");
        for (BlockPos pos : searchFrontier) {
            frontier.addChild().store("pos", BlockPos.CODEC, pos);
        }

        var pending = output.childrenList("PendingLiquidPositions");
        for (BlockPos pos : pendingLiquidPositions) {
            pending.addChild().store("pos", BlockPos.CODEC, pos);
        }

        output.store("CheckedPositions", com.mojang.serialization.Codec.LONG.listOf(), new ArrayList<>(checkedPositions));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        fluidTank.read(input, "Fluid");
        searchFluid = input.read("SearchFluid", FluidVariant.CODEC).orElse(FluidVariant.blank());
        searchActive = input.getBooleanOr("SearchActive", false);
        lastSearchAttempt = input.getLongOr("LastSearchAttempt", Long.MIN_VALUE);
        lastWorkTime = Math.max(0, input.getLongOr("LastWorkTime", 0));

        searchFrontier.clear();
        input.childrenListOrEmpty("SearchFrontier").forEach(entry ->
                entry.read("pos", BlockPos.CODEC).ifPresent(searchFrontier::addLast));

        pendingLiquidPositions.clear();
        input.childrenListOrEmpty("PendingLiquidPositions").forEach(entry ->
                entry.read("pos", BlockPos.CODEC).ifPresent(pendingLiquidPositions::addLast));

        checkedPositions.clear();
        input.read("CheckedPositions", com.mojang.serialization.Codec.LONG.listOf())
                .ifPresent(checkedPositions::addAll);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<PumpBlockEntity>(
                "machine", 0,
                state -> state.setAndContinue(isBusy(level == null ? 0 : level.getGameTime())
                        ? WORKING_ANIMATION : IDLE_ANIMATION)));
    }
}
