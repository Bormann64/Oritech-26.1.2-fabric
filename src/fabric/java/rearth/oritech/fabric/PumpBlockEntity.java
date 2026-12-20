package rearth.oritech.fabric;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PumpBlockEntity extends BlockEntity implements GeoBlockEntity, FabricEnergyReceiver {
    public static final long FLUID_CAPACITY = 16L * 81_000L;
    public static final long ENERGY_CAPACITY = 20_000L;
    public static final long MAX_ENERGY_RECEIVE_PER_TICK = 1_000L;
    public static final long ENERGY_PER_BLOCK = 512L;
    public static final long BUCKET_DROPLETS = 81_000L;
    public static final int PUMP_RATE = 5;
    public static final int MAX_SEARCH_COUNT = 100_000;

    public static final TagKey<Fluid> INFINITE_FLUIDS = TagKey.create(
            Registries.FLUID, OritechFabric.id("pump/infinite"));

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WORKING = RawAnimation.begin().thenLoop("working");

    private final AnimatableInstanceCache animatableCache = GeckoLibUtil.createInstanceCache(this);
    private final AnimationController<PumpBlockEntity> animationController =
            new AnimationController<PumpBlockEntity>("machine", 0,
                    state -> state.setAndContinue(isBusy() ? WORKING : IDLE));

    private final FabricFluidTank fluidTank =
            new FabricFluidTank(FLUID_CAPACITY, this::setChanged);
    private long storedEnergy;
    private final FabricEnergyStorageAdapter energyStorage = new FabricEnergyStorageAdapter(
            () -> storedEnergy,
            value -> storedEnergy = value,
            () -> ENERGY_CAPACITY,
            () -> MAX_ENERGY_RECEIVE_PER_TICK,
            () -> 0L,
            this::setChanged
    );
    private boolean initialized;
    private boolean toolheadLowered;
    private boolean searchActive;
    private BlockPos toolheadPosition;
    private FloodFillSearch searchInstance;
    private final ArrayDeque<BlockPos> pendingLiquidPositions = new ArrayDeque<>();
    private long lastWorkTime = Long.MIN_VALUE;

    public PumpBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.PUMP_TYPE, pos, state);
        toolheadPosition = pos;
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        if (maxReceive <= 0) return 0L;
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = energyStorage.insert(maxReceive, transaction);
            if (inserted > 0L) transaction.commit();
            return inserted;
        }
    }

    public FabricEnergyStorageAdapter getEnergyStorage() {
        return energyStorage;
    }

    public FabricFluidTank getFluidStorage() {
        return fluidTank;
    }

    public long getStoredEnergy() {
        return storedEnergy;
    }

    public long getEnergyCapacity() {
        return ENERGY_CAPACITY;
    }

    private boolean hasEnoughEnergy() {
        return storedEnergy >= ENERGY_PER_BLOCK;
    }

    private boolean tankIsFull() {
        return fluidTank.amount() > fluidTank.capacity() - BUCKET_DROPLETS;
    }

    private boolean isBusy() {
        return level != null && lastWorkTime != Long.MIN_VALUE
                && level.getGameTime() - lastWorkTime < 40L;
    }

    public void onUsed(Player player) {
        Component message;
        if (!initialized) {
            if (!toolheadLowered) {
                message = Component.translatable("message.oritech.pump.extending");
            } else if (searchActive) {
                message = Component.translatable("message.oritech.pump.initializing");
            } else {
                message = Component.translatable("message.oritech.pump.no_fluids");
            }
        } else if (isBusy()) {
            message = Component.translatable("message.oritech.pump.busy");
        } else if (!hasEnoughEnergy()) {
            message = Component.translatable("message.oritech.pump.low_energy");
        } else if (pendingLiquidPositions.isEmpty()) {
            message = Component.translatable("message.oritech.pump.pump_finished");
        } else if (tankIsFull()) {
            message = Component.translatable("message.oritech.pump.full");
        } else {
            message = Component.translatable("message.oritech.pump.starting");
        }
        player.sendSystemMessage(message);
    }

    public void serverTick(ServerLevel serverLevel) {
        long gameTime = serverLevel.getGameTime();

        if ((initialized && pendingLiquidPositions.isEmpty() && gameTime % 62L == 0L)
                || (!initialized && toolheadLowered && !searchActive && gameTime % 62L == 0L)) {
            initialized = false;
            toolheadLowered = false;
            searchActive = false;
            searchInstance = null;
            toolheadPosition = worldPosition;
            pendingLiquidPositions.clear();
            setChanged();
        }

        if (!initialized) {
            progressStartup(serverLevel);
            return;
        }

        if (gameTime % PUMP_RATE != 0L || !hasEnoughEnergy()
                || serverLevel.getBestNeighborSignal(worldPosition) > 0) {
            return;
        }

        if (pendingLiquidPositions.isEmpty() || tankIsFull()) return;

        BlockPos target = pendingLiquidPositions.peekLast();
        FluidState targetState = serverLevel.getFluidState(target);
        if (!targetState.isSource()) {
            pendingLiquidPositions.pollLast();
            setChanged();
            return;
        }

        if (!addLiquidToTank(targetState)) return;

        if (!targetState.is(INFINITE_FLUIDS)) {
            serverLevel.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
            pendingLiquidPositions.pollLast();
        }

        storedEnergy -= ENERGY_PER_BLOCK;
        lastWorkTime = gameTime;
        setChanged();
    }

    private void progressStartup(ServerLevel serverLevel) {
        if (toolheadPosition == null) toolheadPosition = worldPosition;

        if (!toolheadLowered) {
            // Preserve Oritech's original nearly-per-tick drilling cadence.
            if (serverLevel.getGameTime() % 10L != 0L) moveToolheadDown(serverLevel);
            return;
        }

        if (searchActive && searchInstance != null && searchInstance.nextGeneration()) {
            pendingLiquidPositions.clear();
            pendingLiquidPositions.addAll(searchInstance.foundTargets);
            searchInstance = null;
            searchActive = false;
            initialized = true;
            setChanged();
        }
    }

    private void moveToolheadDown(ServerLevel serverLevel) {
        if (checkToolheadEnd(serverLevel, toolheadPosition)) {
            toolheadLowered = true;
            startLiquidSearch(serverLevel, toolheadPosition.below());
            setChanged();
            return;
        }

        toolheadPosition = toolheadPosition.below();
        serverLevel.setBlockAndUpdate(
                toolheadPosition,
                OritechFabricContent.PUMP_TRUNK_BLOCK.defaultBlockState()
        );
        setChanged();
    }

    private boolean checkToolheadEnd(ServerLevel serverLevel, BlockPos position) {
        BlockPos belowPos = position.below();
        BlockState belowState = serverLevel.getBlockState(belowPos);
        boolean airOrTrunk = belowState.canBeReplaced()
                || belowState.is(OritechFabricContent.PUMP_TRUNK_BLOCK);
        boolean fluid = !belowState.getFluidState().isEmpty();
        return fluid || !airOrTrunk;
    }

    private void startLiquidSearch(ServerLevel serverLevel, BlockPos start) {
        FluidState state = serverLevel.getFluidState(start);
        if (!state.isSource()) return;
        searchInstance = new FloodFillSearch(start, serverLevel, state.getType());
        searchActive = true;
    }

    private boolean addLiquidToTank(FluidState state) {
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = fluidTank.insert(FluidVariant.of(state.getType()), BUCKET_DROPLETS, transaction);
            if (inserted != BUCKET_DROPLETS) return false;
            transaction.commit();
            return true;
        }
    }

    public boolean isInitialized() {
        return initialized;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        String fluidId = fluidTank.fluid().isBlank()
                ? ""
                : BuiltInRegistries.FLUID.getKey(fluidTank.fluid().getFluid()).toString();
        output.putString("Fluid", fluidId);
        output.putLong("FluidAmount", fluidTank.amount());
        output.putLong("Energy", storedEnergy);
        output.putBoolean("Initialized", initialized);
        output.putBoolean("ToolheadLowered", toolheadLowered);
        output.store("ToolheadPosition", BlockPos.CODEC,
                toolheadPosition == null ? worldPosition : toolheadPosition);
        output.putLong("LastWorkTime", lastWorkTime);
        var pending = output.childrenList("PendingLiquidPositions");
        for (BlockPos target : pendingLiquidPositions) {
            pending.addChild().store("pos", BlockPos.CODEC, target);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        String fluidId = input.getStringOr("Fluid", "");
        long amount = Math.max(0L, Math.min(FLUID_CAPACITY, input.getLongOr("FluidAmount", 0L)));
        if (!fluidId.isEmpty() && amount > 0L) {
            net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.parse(fluidId);
            Fluid fluid = BuiltInRegistries.FLUID.getValue(id);
            if (fluid != null) {
                try (Transaction transaction = Transaction.openOuter()) {
                    if (fluidTank.insert(FluidVariant.of(fluid), amount, transaction) == amount) {
                        transaction.commit();
                    }
                }
            }
        }
        storedEnergy = Math.max(0L, Math.min(ENERGY_CAPACITY, input.getLongOr("Energy", 0L)));
        initialized = input.getBooleanOr("Initialized", false);
        toolheadLowered = input.getBooleanOr("ToolheadLowered", false);
        toolheadPosition = input.read("ToolheadPosition", BlockPos.CODEC).orElse(worldPosition);
        lastWorkTime = input.getLongOr("LastWorkTime", Long.MIN_VALUE);
        pendingLiquidPositions.clear();
        for (var targetData : input.childrenListOrEmpty("PendingLiquidPositions")) {
            targetData.read("pos", BlockPos.CODEC).ifPresent(pendingLiquidPositions::addLast);
        }
        // Search frontiers are transient. The normal restart timer safely
        // repositions the toolhead and re-scans after a world reload.
        searchActive = false;
        searchInstance = null;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(animationController);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animatableCache;
    }

    private static final class FloodFillSearch {
        private final Set<BlockPos> checkedPositions = new HashSet<>();
        private final Set<BlockPos> nextTargets = new HashSet<>();
        private final ArrayDeque<BlockPos> foundTargets = new ArrayDeque<>();
        private final ServerLevel level;
        private final Fluid fluidType;

        private FloodFillSearch(BlockPos start, ServerLevel level, Fluid fluidType) {
            this.level = level;
            this.fluidType = fluidType;
            nextTargets.add(start.immutable());
        }

        private boolean nextGeneration() {
            Set<BlockPos> currentGeneration = new HashSet<>(nextTargets);
            boolean earlyStop = false;

            for (BlockPos target : currentGeneration) {
                if (isValidTarget(target)) {
                    foundTargets.addLast(target.immutable());
                    addNeighbors(target);
                    if (level.getFluidState(target).is(INFINITE_FLUIDS)) earlyStop = true;
                }
                checkedPositions.add(target);
                nextTargets.remove(target);
            }

            if (foundTargets.size() >= MAX_SEARCH_COUNT || earlyStop) nextTargets.clear();
            return nextTargets.isEmpty();
        }

        private boolean isValidTarget(BlockPos target) {
            FluidState state = level.getFluidState(target);
            return !state.isEmpty() && state.is(fluidType);
        }

        private void addNeighbors(BlockPos pos) {
            for (BlockPos neighbor : List.of(
                    pos.below(), pos.above(), pos.north(), pos.east(), pos.south(), pos.west())) {
                if (!checkedPositions.contains(neighbor)) nextTargets.add(neighbor);
            }
        }
    }
}
