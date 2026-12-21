package rearth.oritech.fabric;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public abstract class FabricPoweredBlockEntity extends BlockEntity implements GeoBlockEntity, FabricEnergyReceiver, FabricColorableMachine {
    protected static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    protected static final RawAnimation WORKING = RawAnimation.begin().thenLoop("working");

    protected final AnimatableInstanceCache animatableCache = GeckoLibUtil.createInstanceCache(this);
    protected long storedEnergy;
    protected final long energyCapacity;
    protected boolean working;
    private FabricPaintableBlock.ColorVariant currentColor = FabricPaintableBlock.ColorVariant.ORANGE;
    private final FabricEnergyStorageAdapter energyStorage;

    private final AnimationController<FabricPoweredBlockEntity> animationController =
            new AnimationController<FabricPoweredBlockEntity>("machine", 0,
                    state -> state.setAndContinue(isWorking() ? WORKING : IDLE));

    protected FabricPoweredBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, long energyCapacity) {
        super(type, pos, state);
        this.energyCapacity = energyCapacity;
        this.energyStorage = new FabricEnergyStorageAdapter(
                () -> storedEnergy,
                value -> storedEnergy = value,
                () -> this.energyCapacity,
                this::getMaxEnergyInsertion,
                this::getMaxEnergyExtraction,
                this::setChanged
        );
    }

    /**
     * Maximum energy accepted by one sided Transfer API operation. Concrete
     * machines override this to retain their original Oritech insertion rate.
     */
    protected long getMaxEnergyInsertion() {
        return energyCapacity;
    }

    /**
     * Powered machines are sinks; extraction is disabled unless a machine
     * explicitly overrides this storage contract.
     */
    protected long getMaxEnergyExtraction() {
        return 0L;
    }

    public FabricEnergyStorageAdapter getEnergyStorage() {
        return energyStorage;
    }

    @Override
    public long receiveEnergy(long maxReceive) {
        if (maxReceive <= 0) return 0L;
        try (net.fabricmc.fabric.api.transfer.v1.transaction.Transaction transaction =
                     net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            long inserted = energyStorage.insert(maxReceive, transaction);
            if (inserted > 0L) transaction.commit();
            return inserted;
        }
    }

    public long getStoredEnergy() {
        return storedEnergy;
    }

    public long getEnergyCapacity() {
        return energyCapacity;
    }

    @Override
    public FabricPaintableBlock.ColorVariant getCurrentColor() {
        return currentColor;
    }

    /** Concrete machine types opt in only after their original color renderer is ported. */
    @Override
    public boolean supportRecoloring() {
        return false;
    }

    @Override
    public void assignColor(FabricPaintableBlock.ColorVariant color) {
        if (color == null || color == currentColor) return;
        currentColor = color;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public boolean isWorking() {
        return working;
    }

    protected void setWorking(boolean active) {
        if (working == active) return;
        working = active;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("OritechEnergy", storedEnergy);
        output.putBoolean("OritechWorking", working);
        output.putShort("color", (short) currentColor.ordinal());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        storedEnergy = Math.max(0, Math.min(energyCapacity, input.getLongOr("OritechEnergy", 0L)));
        working = input.getBooleanOr("OritechWorking", false);
        int savedColor = input.getShortOr("color", (short) 0);
        FabricPaintableBlock.ColorVariant[] variants = FabricPaintableBlock.ColorVariant.values();
        currentColor = variants[Math.max(0, Math.min(savedColor, variants.length - 1))];
    }

    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(animationController);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animatableCache;
    }
}
