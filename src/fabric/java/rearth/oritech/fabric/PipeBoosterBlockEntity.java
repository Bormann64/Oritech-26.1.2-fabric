package rearth.oritech.fabric;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import team.reborn.energy.api.base.SimpleEnergyStorage;

/**
 * Pipe Booster server logic and GeckoLib animation state.
 * Discovers an Item Pipe interface or Fluid Pipe segment behind the block and
 * spends energy only after a boosted delivery succeeds.
 */
public final class PipeBoosterBlockEntity extends BlockEntity implements FabricEnergyReceiver, GeoBlockEntity {
    public static final long ENERGY_CAPACITY = 50_000L;
    public static final long MAX_ENERGY_RECEIVE_PER_OPERATION = 4_000L;
    public static final long BOOST_ENERGY_COST = 32L;
    public static final int BOOST_TRANSFER_AMOUNT = 64;
    public static final int BOOST_TRANSFER_INTERVAL_TICKS = 1;

    public static final RawAnimation EXPAND = RawAnimation.begin().thenPlayAndHold("expand");
    public static final RawAnimation RETRACT = RawAnimation.begin().thenPlayAndHold("retract");
    public static final RawAnimation EXTENDED = RawAnimation.begin().thenPlay("extended");
    public static final RawAnimation RETRACTED = RawAnimation.begin().thenPlay("retracted");
    public static final RawAnimation WORK = RawAnimation.begin().thenPlay("work");

    private final AnimatableInstanceCache animatableInstanceCache = GeckoLibUtil.createInstanceCache(this);

    private final SimpleEnergyStorage energyStorage = new SimpleEnergyStorage(
            ENERGY_CAPACITY, MAX_ENERGY_RECEIVE_PER_OPERATION, 0L) {
        @Override
        protected void onFinalCommit() {
            PipeBoosterBlockEntity.this.setChanged();
        }
    };

    private BlockPos connectedPipePos;

    public PipeBoosterBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.PIPE_BOOSTER_TYPE, pos, state);
    }

    public SimpleEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    /**
     * Bridge for Oritech's existing energy-pipe/generator network. The same
     * 4,000-per-operation limit applies as for external Team Reborn providers.
     */
    @Override
    public long receiveEnergy(long maxReceive) {
        if (maxReceive <= 0) return 0L;
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = energyStorage.insert(maxReceive, transaction);
            if (inserted > 0) transaction.commit();
            return inserted;
        }
    }

    public long getStoredEnergy() {
        return energyStorage.amount;
    }

    public boolean canUseBoost() {
        return energyStorage.amount >= BOOST_ENERGY_COST;
    }

    /**
     * Consume exactly one upstream boost charge. Failed transfers must not call this method.
     */
    public boolean consumeBoost() {
        if (!canUseBoost()) return false;
        energyStorage.amount -= BOOST_ENERGY_COST;
        setChanged();
        triggerAnim("machine", "work");
        return true;
    }

    public void serverTick(ServerLevel level) {
        serverTick(level, level.getGameTime());
    }

    /**
     * Link validation follows the original periodic bit-mask cadence. Animation
     * state refresh remains on its own 42-tick cadence, matching the upstream entity.
     */
    public void serverTick(ServerLevel level, long gameTime) {
        if ((gameTime & 25L) == 0L) {
            boolean wasConnected = connectedPipePos != null;

            BlockState state = level.getBlockState(worldPosition);
            Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            BlockPos targetPos = PipeBoosterBlock.getTargetPipePos(worldPosition, facing);
            BlockEntity candidate = level.getBlockEntity(targetPos);

            if (candidate instanceof ItemPipeBlockEntity itemPipe
                    && level.getBlockState(targetPos).getBlock() instanceof ItemPipeConnectionBlock) {
                if (connectedPipePos != null && !connectedPipePos.equals(targetPos)) disconnectFromPipe(level);
                itemPipe.setConnectedBooster(worldPosition);
                connectedPipePos = targetPos.immutable();
            } else if (candidate instanceof FluidPipeBlockEntity fluidPipe) {
                if (connectedPipePos != null && !connectedPipePos.equals(targetPos)) disconnectFromPipe(level);
                fluidPipe.setConnectedBooster(worldPosition);
                connectedPipePos = targetPos.immutable();
            } else {
                disconnectFromPipe(level);
            }

            boolean isConnected = connectedPipePos != null;
            if (!wasConnected && isConnected) {
                triggerAnim("machine", "expand");
            } else if (wasConnected && !isConnected) {
                triggerAnim("machine", "retract");
            }
        }

        if (gameTime % 42L == 0L) {
            triggerAnim("machine", connectedPipePos != null ? "extended" : "retracted");
        }
    }

    private void disconnectFromPipe(ServerLevel level) {
        if (connectedPipePos != null) {
            BlockEntity pipe = level.getBlockEntity(connectedPipePos);
            if (pipe instanceof ItemPipeBlockEntity itemPipe) {
                itemPipe.clearConnectedBooster(worldPosition);
            } else if (pipe instanceof FluidPipeBlockEntity fluidPipe) {
                fluidPipe.clearConnectedBooster(worldPosition);
            }
        }
        connectedPipePos = null;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("energy_stored", energyStorage.amount);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        energyStorage.amount = Math.clamp(input.getLongOr("energy_stored", 0L), 0L, ENERGY_CAPACITY);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("machine", 5, state -> PlayState.CONTINUE)
                .triggerableAnim("work", WORK)
                .triggerableAnim("extended", EXTENDED)
                .triggerableAnim("retracted", RETRACTED)
                .triggerableAnim("expand", EXPAND)
                .triggerableAnim("retract", RETRACT)
                .setSoundKeyframeHandler(new FabricMachineSoundHandler<>()));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animatableInstanceCache;
    }
}
