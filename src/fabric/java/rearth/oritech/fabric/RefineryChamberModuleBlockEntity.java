package rearth.oritech.fabric;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

public final class RefineryChamberModuleBlockEntity extends BlockEntity implements GeoBlockEntity {
    private static final List<BlockPos> CORE_POSITIONS = List.of(
            new BlockPos(0, 0, -1),
            new BlockPos(1, 0, -1),
            new BlockPos(1, 0, 0),
            new BlockPos(2, 0, -1),
            new BlockPos(2, 0, 0));
    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation PACKAGED_ANIMATION = RawAnimation.begin().thenPlay("packaged");

    private final AnimatableInstanceCache animatableCache = GeckoLibUtil.createInstanceCache(this);
    private final List<BlockPos> connectedCores = new ArrayList<>(CORE_POSITIONS.size());
    private float coreQuality = 1.0f;

    public RefineryChamberModuleBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.REFINERY_CHAMBER_MODULE_TYPE, pos, state);
    }

    public boolean isAssembled() {
        return getBlockState().getValue(RefineryChamberModuleBlock.ASSEMBLED);
    }

    public float getCoreQuality() {
        return coreQuality;
    }

    public int getConnectedCoreCount() {
        return connectedCores.size();
    }

    private static BlockPos rotate(BlockPos relative, Direction facing) {
        return switch (facing) {
            case NORTH -> new BlockPos(relative.getZ(), relative.getY(), relative.getX());
            case WEST -> new BlockPos(relative.getX(), relative.getY(), -relative.getZ());
            case SOUTH -> new BlockPos(-relative.getZ(), relative.getY(), -relative.getX());
            case EAST -> new BlockPos(-relative.getX(), relative.getY(), relative.getZ());
            default -> relative;
        };
    }

    private BlockPos worldCorePos(BlockPos relative) {
        return worldPosition.offset(rotate(relative, getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    public boolean placeNextCore(ServerLevel level, ItemStack heldStack, net.minecraft.world.entity.player.Player player) {
        if (isAssembled() || !(heldStack.getItem() instanceof BlockItem blockItem)
                || !(blockItem.getBlock() instanceof FabricMachineCoreBlock)) return false;

        for (BlockPos offset : CORE_POSITIONS) {
            BlockPos target = worldCorePos(offset);
            BlockState targetState = level.getBlockState(target);
            if (!targetState.isAir() && !targetState.canBeReplaced()) continue;

            if (level.setBlockAndUpdate(target, blockItem.getBlock().defaultBlockState())) {
                if (!player.isCreative()) heldStack.shrink(1);
                return true;
            }
        }
        return false;
    }

    public boolean assemble(ServerLevel level) {
        if (isAssembled()) return true;
        List<FabricMachineCoreBlockEntity> cores = new ArrayList<>(CORE_POSITIONS.size());
        int totalQuality = 0;

        for (BlockPos offset : CORE_POSITIONS) {
            BlockPos target = worldCorePos(offset);
            BlockState state = level.getBlockState(target);
            if (!(state.getBlock() instanceof FabricMachineCoreBlock)
                    || state.getValue(FabricMachineCoreBlock.USED)
                    || !(level.getBlockEntity(target) instanceof FabricMachineCoreBlockEntity core)) {
                return false;
            }
            cores.add(core);
            totalQuality += ((FabricMachineCoreBlock) state.getBlock()).getTier();
        }

        connectedCores.clear();
        for (int i = 0; i < CORE_POSITIONS.size(); i++) {
            BlockPos target = worldCorePos(CORE_POSITIONS.get(i));
            BlockState coreState = level.getBlockState(target).setValue(FabricMachineCoreBlock.USED, true);
            level.setBlockAndUpdate(target, coreState);
            cores.get(i).setControllerPos(worldPosition);
            connectedCores.add(target.immutable());
        }

        coreQuality = (float) totalQuality / CORE_POSITIONS.size();
        level.setBlockAndUpdate(worldPosition,
                getBlockState().setValue(RefineryChamberModuleBlock.ASSEMBLED, true));
        setChanged();
        return true;
    }

    public void onCoreBroken(net.minecraft.world.level.LevelAccessor level) {
        releaseCores(level);
    }

    public void releaseCores(net.minecraft.world.level.LevelAccessor level) {
        for (BlockPos offset : CORE_POSITIONS) {
            BlockPos target = worldCorePos(offset);
            BlockState state = level.getBlockState(target);
            if (!(state.getBlock() instanceof FabricMachineCoreBlock)
                    || !(level.getBlockEntity(target) instanceof FabricMachineCoreBlockEntity core)) continue;
            if (core.hasController() && core.getControllerPos().equals(worldPosition)) {
                if (state.getValue(FabricMachineCoreBlock.USED)) {
                    level.setBlock(target, state.setValue(FabricMachineCoreBlock.USED, false), net.minecraft.world.level.block.Block.UPDATE_ALL);
                }
                core.clearController();
            }
        }
        connectedCores.clear();
        BlockState controllerState = level.getBlockState(worldPosition);
        if (controllerState.getValue(RefineryChamberModuleBlock.ASSEMBLED)) {
            level.setBlock(worldPosition,
                    controllerState.setValue(RefineryChamberModuleBlock.ASSEMBLED, false),
                    net.minecraft.world.level.block.Block.UPDATE_ALL);
        }
        coreQuality = 1.0f;
        setChanged();
    }

    private RefineryBlockEntity findOwningRefinery() {
        if (level == null || !isAssembled()) return null;
        BlockEntity atTwo = level.getBlockEntity(worldPosition.below(2));
        if (atTwo instanceof RefineryBlockEntity refinery) return refinery;
        BlockEntity atThree = level.getBlockEntity(worldPosition.below(3));
        if (atThree instanceof RefineryBlockEntity refinery) return refinery;
        return null;
    }

    public Storage<FluidVariant> getFluidStorage() {
        RefineryBlockEntity refinery = findOwningRefinery();
        return refinery == null ? null : refinery.getFluidStorageForModule(worldPosition);
    }

    public long getFluidAmount() {
        RefineryBlockEntity refinery = findOwningRefinery();
        return refinery == null ? 0 : refinery.getModuleFluidAmount(worldPosition);
    }

    public String getFluidName() {
        RefineryBlockEntity refinery = findOwningRefinery();
        return refinery == null ? "disconnected" : refinery.getModuleFluidName(worldPosition);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putFloat("CoreQuality", coreQuality);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        coreQuality = Math.max(1.0f, input.getFloatOr("CoreQuality", 1.0f));
        connectedCores.clear();
        for (BlockPos offset : CORE_POSITIONS) {
            BlockPos target = worldCorePos(offset);
            if (level != null && level.getBlockState(target).getBlock() instanceof FabricMachineCoreBlock
                    && level.getBlockState(target).getValue(FabricMachineCoreBlock.USED)) {
                connectedCores.add(target);
            }
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<RefineryChamberModuleBlockEntity>(
                "machine", 0,
                state -> state.setAndContinue(isAssembled() ? IDLE_ANIMATION : PACKAGED_ANIMATION)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animatableCache;
    }
}
