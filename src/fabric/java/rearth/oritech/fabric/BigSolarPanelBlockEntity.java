package rearth.oritech.fabric;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LightLayer;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayList;
import java.util.List;

public final class BigSolarPanelBlockEntity extends FabricPoweredBlockEntity {
    public static final List<Vec3i> CORE_POSITIONS = List.of(
            new Vec3i(1, 1, 1), new Vec3i(0, 1, 1), new Vec3i(-1, 1, 1),
            new Vec3i(1, 1, 0), new Vec3i(0, 1, 0), new Vec3i(-1, 1, 0),
            new Vec3i(1, 1, -1), new Vec3i(0, 1, -1), new Vec3i(-1, 1, -1),
            new Vec3i(1, 0, 1), new Vec3i(0, 0, 1), new Vec3i(-1, 0, 1),
            new Vec3i(1, 0, -1), new Vec3i(0, 0, -1), new Vec3i(-1, 0, -1)
    );

    private static final RawAnimation PACKAGED = RawAnimation.begin().thenPlayAndHold("packaged");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation FOLD = RawAnimation.begin().thenPlayAndHold("fold");
    private static final RawAnimation UNFOLD = RawAnimation.begin().thenPlayAndHold("unfold");

    private final List<BlockPos> connectedCores = new ArrayList<>();
    private float coreQuality = 1.0F;
    private boolean folded;

    public BigSolarPanelBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.BIG_SOLAR_PANEL_TYPE, pos, state,
                OritechFabricConfig.bigSolarPanelCapacity());
    }

    @Override
    protected long getMaxEnergyInsertion() { return 0L; }

    @Override
    protected long getMaxEnergyExtraction() {
        return OritechFabricConfig.bigSolarPanelMaxExtraction();
    }

    public int getProductionRate() {
        return Math.max(0, Math.round(coreQuality * OritechFabricConfig.bigSolarPanelEnergyPerTick()));
    }

    public float getCoreQuality() { return coreQuality; }
    public List<BlockPos> getConnectedCores() { return List.copyOf(connectedCores); }

    public boolean isProducing() {
        return level != null && !level.isClientSide()
                && level.isBrightOutside()
                && level.getBrightness(LightLayer.SKY, worldPosition) >= 12
                && getBlockState().getValue(BigSolarPanelBlock.ASSEMBLED);
    }

    public boolean isFolded() { return folded; }

    public long getAdjustedTimeOfDay() {
        return level == null ? 0L : Math.floorMod(level.getDefaultClockTime() + getTimeOffset(), 24_000L);
    }

    public int getTimeOffset() {
        return (int) (Math.sin((double) (worldPosition.getX() + worldPosition.getZ()) / 60.0) * 100.0);
    }

    public void serverTick(ServerLevel serverLevel) {
        boolean producing = isProducing();
        long timeOfDay = getAdjustedTimeOfDay();
        folded = timeOfDay <= 0L || timeOfDay >= 12_500L
                || serverLevel.getBrightness(LightLayer.SKY, worldPosition) < 12;
        setWorking(producing);

        if (producing && storedEnergy < energyCapacity) {
            long produced = Math.min(getProductionRate(), energyCapacity - storedEnergy);
            if (produced > 0L) {
                storedEnergy += produced;
                setChanged();
            }
        }
        outputEnergy(serverLevel);
    }

    private void outputEnergy(ServerLevel serverLevel) {
        long outputBudget = Math.min(storedEnergy, OritechFabricConfig.bigSolarPanelMaxExtraction());
        if (outputBudget <= 0L) return;
        List<OutputTarget> targets = List.of(
                new OutputTarget(worldPosition.below(), Direction.DOWN),
                new OutputTarget(worldPosition.south(), Direction.NORTH),
                new OutputTarget(worldPosition.north(), Direction.SOUTH));
        for (OutputTarget output : targets) {
            if (outputBudget <= 0L) break;
            EnergyStorage target = EnergyStorage.SIDED.find(serverLevel, output.pos(), output.face());
            if (target == null) continue;
            try (Transaction transaction = Transaction.openOuter()) {
                long inserted = target.insert(outputBudget, transaction);
                if (inserted <= 0L) continue;
                long extracted = getEnergyStorage().extract(inserted, transaction);
                if (extracted == inserted) {
                    transaction.commit();
                    outputBudget -= inserted;
                }
            }
        }
    }

    public boolean placeNextCore(ServerLevel serverLevel, net.minecraft.world.item.ItemStack heldStack, Player player) {
        if (heldStack.isEmpty() || getBlockState().getValue(BigSolarPanelBlock.ASSEMBLED)) return false;
        for (Vec3i offset : CORE_POSITIONS) {
            BlockPos target = worldPosition.offset(offset);
            BlockState targetState = serverLevel.getBlockState(target);
            if (!targetState.isAir() && !targetState.canBeReplaced()) continue;
            serverLevel.setBlockAndUpdate(target, OritechFabricContent.MACHINE_CORE_BLOCK.defaultBlockState());
            if (!player.isCreative()) heldStack.shrink(1);
            return true;
        }
        return false;
    }

    public boolean assembleMultiblock(ServerLevel serverLevel) {
        if (getBlockState().getValue(BigSolarPanelBlock.ASSEMBLED)) return true;
        List<BlockPos> found = new ArrayList<>(CORE_POSITIONS.size());
        for (Vec3i offset : CORE_POSITIONS) {
            BlockPos corePos = worldPosition.offset(offset);
            BlockState state = serverLevel.getBlockState(corePos);
            if (!(state.getBlock() instanceof FabricMachineCoreBlock)
                    || state.getValue(FabricMachineCoreBlock.USED)
                    || !(serverLevel.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity)) return false;
            found.add(corePos);
        }

        connectedCores.clear();
        coreQuality = 1.0F;
        for (BlockPos corePos : found) {
            FabricMachineCoreBlockEntity core = (FabricMachineCoreBlockEntity) serverLevel.getBlockEntity(corePos);
            core.setControllerPos(worldPosition);
            serverLevel.setBlockAndUpdate(corePos,
                    serverLevel.getBlockState(corePos).setValue(FabricMachineCoreBlock.USED, true));
            connectedCores.add(corePos);
        }
        serverLevel.setBlockAndUpdate(worldPosition,
                getBlockState().setValue(BigSolarPanelBlock.ASSEMBLED, true));
        setChanged();
        return true;
    }

    public void onCoreBroken(BlockPos brokenCore) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        disconnectCores(serverLevel);
        if (getBlockState().getValue(BigSolarPanelBlock.ASSEMBLED)) {
            serverLevel.setBlockAndUpdate(worldPosition,
                    getBlockState().setValue(BigSolarPanelBlock.ASSEMBLED, false));
        }
        setWorking(false);
        setChanged();
    }

    public void onControllerBroken() {
        if (level instanceof ServerLevel serverLevel) disconnectCores(serverLevel);
    }

    private void disconnectCores(ServerLevel serverLevel) {
        for (BlockPos corePos : List.copyOf(connectedCores)) {
            if (serverLevel.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity core) {
                BlockState state = serverLevel.getBlockState(corePos);
                if (state.getBlock() instanceof FabricMachineCoreBlock && state.getValue(FabricMachineCoreBlock.USED)) {
                    serverLevel.setBlockAndUpdate(corePos, state.setValue(FabricMachineCoreBlock.USED, false));
                }
                core.clearController();
            }
        }
        connectedCores.clear();
        setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putFloat("CoreQuality", coreQuality);
        output.putBoolean("Folded", folded);
        var cores = output.childrenList("ConnectedCores");
        for (BlockPos corePos : connectedCores) {
            cores.addChild().store("pos", BlockPos.CODEC, corePos.subtract(worldPosition));
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        coreQuality = Math.max(0.0F, input.getFloatOr("CoreQuality", 1.0F));
        folded = input.getBooleanOr("Folded", false);
        connectedCores.clear();
        for (var data : input.childrenListOrEmpty("ConnectedCores")) {
            data.read("pos", BlockPos.CODEC).ifPresent(offset -> connectedCores.add(worldPosition.offset(offset)));
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<BigSolarPanelBlockEntity>("machine", 0, state -> {
            if (!getBlockState().getValue(BigSolarPanelBlock.ASSEMBLED)) return state.setAndContinue(PACKAGED);
            long time = getAdjustedTimeOfDay();
            boolean shouldFold = time <= 0L || time >= 12_500L
                    || level == null || level.getBrightness(LightLayer.SKY, worldPosition) < 12;
            folded = shouldFold;
            if (shouldFold) return state.setAndContinue(FOLD);
            if (state.isCurrentAnimation(IDLE)) return state.setAndContinue(IDLE);
            return state.setAndContinue(UNFOLD);
        }));
    }

    private record OutputTarget(BlockPos pos, Direction face) { }
}
