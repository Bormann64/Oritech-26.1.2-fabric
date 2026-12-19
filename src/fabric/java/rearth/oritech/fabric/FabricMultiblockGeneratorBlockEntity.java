package rearth.oritech.fabric;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

public abstract class FabricMultiblockGeneratorBlockEntity extends FabricPoweredBlockEntity {
    public static final long CAPACITY = 250_000L;
    public static final long PRODUCTION_PER_TICK = 128L;
    public static final long MAX_EXTRACTION_PER_TICK = 1_024L;

    private static final List<BlockPos> OUTPUT_OFFSETS = List.of(
            new BlockPos(0, 2, 0),
            new BlockPos(0, -1, 0),
            new BlockPos(1, 0, 0), new BlockPos(1, 1, 0),
            new BlockPos(-1, 0, 0), new BlockPos(-1, 1, 0),
            new BlockPos(0, 0, 1), new BlockPos(0, 1, 1),
            new BlockPos(0, 0, -1), new BlockPos(0, 1, -1));

    private static final RawAnimation GENERATOR_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation GENERATOR_WORKING = RawAnimation.begin().thenLoop("working");

    protected int burnTime;
    protected int maxBurnTime;
    private float coreQuality = 1.0f;

    protected FabricMultiblockGeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, CAPACITY);
    }

    protected abstract int consumeFuel(ServerLevel level);

    @Override
    public final long receiveEnergy(long maxReceive) {
        // Generators export energy; they are not batteries that accept power.
        return 0;
    }

    public final boolean isAssembled() {
        return getBlockState().hasProperty(FabricGeneratorBlock.ASSEMBLED)
                && getBlockState().getValue(FabricGeneratorBlock.ASSEMBLED);
    }

    public final float getCoreQuality() {
        return coreQuality;
    }

    public final boolean placeCore(ServerLevel level, ItemStack heldStack, Player player) {
        if (isAssembled() || !(heldStack.getItem() instanceof BlockItem blockItem)
                || !(blockItem.getBlock() instanceof FabricMachineCoreBlock)) return false;

        BlockPos target = worldPosition.above();
        BlockState current = level.getBlockState(target);
        if (!current.isAir() && !current.canBeReplaced()) return false;

        if (!level.setBlockAndUpdate(target, blockItem.getBlock().defaultBlockState())) return false;
        if (!player.isCreative()) heldStack.shrink(1);
        return true;
    }

    public final boolean assemble(ServerLevel level) {
        if (isAssembled()) return true;
        BlockPos corePos = worldPosition.above();
        BlockState coreState = level.getBlockState(corePos);
        if (!(coreState.getBlock() instanceof FabricMachineCoreBlock coreBlock)
                || coreState.getValue(FabricMachineCoreBlock.USED)
                || !(level.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity core)) return false;

        level.setBlockAndUpdate(corePos, coreState.setValue(FabricMachineCoreBlock.USED, true));
        core.setControllerPos(worldPosition);
        coreQuality = coreBlock.getTier();
        level.setBlockAndUpdate(worldPosition,
                getBlockState().setValue(FabricGeneratorBlock.ASSEMBLED, true));
        setChanged();
        return true;
    }

    public final void onCoreBroken(net.minecraft.world.level.LevelAccessor level) {
        releaseCore(level);
    }

    public final void releaseCore(net.minecraft.world.level.LevelAccessor level) {
        BlockPos corePos = worldPosition.above();
        BlockState coreState = level.getBlockState(corePos);
        if (coreState.getBlock() instanceof FabricMachineCoreBlock
                && level.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity core
                && core.hasController() && core.getControllerPos().equals(worldPosition)) {
            if (coreState.getValue(FabricMachineCoreBlock.USED)) {
                level.setBlock(corePos, coreState.setValue(FabricMachineCoreBlock.USED, false), Block.UPDATE_ALL);
            }
            core.clearController();
        }

        BlockState controllerState = level.getBlockState(worldPosition);
        if (controllerState.hasProperty(FabricGeneratorBlock.ASSEMBLED)
                && controllerState.getValue(FabricGeneratorBlock.ASSEMBLED)) {
            level.setBlock(worldPosition,
                    controllerState.setValue(FabricGeneratorBlock.ASSEMBLED, false), Block.UPDATE_ALL);
        }
        coreQuality = 1.0f;
        setChanged();
    }

    public final void serverTick(ServerLevel level) {
        if (!isAssembled()) {
            setWorking(false);
            return;
        }

        boolean disabledByRedstone = level.getBestNeighborSignal(worldPosition) > 0;
        if (!disabledByRedstone && storedEnergy < energyCapacity) {
            if (burnTime <= 0) {
                int duration = consumeFuel(level);
                if (duration > 0) {
                    burnTime = duration;
                    maxBurnTime = duration;
                    setChanged();
                }
            }

            if (burnTime > 0) {
                storedEnergy = Math.min(energyCapacity, storedEnergy + PRODUCTION_PER_TICK);
                burnTime--;
                setChanged();
            }
        }

        if (!disabledByRedstone) exportEnergy(level);
        setWorking(!disabledByRedstone && burnTime > 0);
    }

    private void exportEnergy(ServerLevel level) {
        long remaining = Math.min(storedEnergy, MAX_EXTRACTION_PER_TICK);
        long movedTotal = 0;

        for (BlockPos offset : OUTPUT_OFFSETS) {
            if (remaining <= 0) break;
            BlockPos targetPos = worldPosition.offset(offset);
            if (!level.hasChunkAt(targetPos)) continue;
            if (level.getBlockEntity(targetPos) instanceof FabricEnergyReceiver receiver) {
                long moved = Math.max(0, Math.min(remaining, receiver.receiveEnergy(remaining)));
                remaining -= moved;
                movedTotal += moved;
            }
        }

        if (movedTotal > 0) {
            storedEnergy -= movedTotal;
            setChanged();
        }
    }

    public final int getBurnTime() {
        return burnTime;
    }

    public final int getMaxBurnTime() {
        return maxBurnTime;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("BurnTime", burnTime);
        output.putInt("MaxBurnTime", maxBurnTime);
        output.putFloat("CoreQuality", coreQuality);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        burnTime = Math.max(0, input.getIntOr("BurnTime", 0));
        maxBurnTime = Math.max(0, input.getIntOr("MaxBurnTime", 0));
        coreQuality = Math.max(1.0f, input.getFloatOr("CoreQuality", 1.0f));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<FabricMultiblockGeneratorBlockEntity>(
                "machine", 0,
                state -> state.setAndContinue(isWorking() ? GENERATOR_WORKING : GENERATOR_IDLE)));
    }
}
