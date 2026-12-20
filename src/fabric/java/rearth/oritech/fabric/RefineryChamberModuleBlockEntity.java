package rearth.oritech.fabric;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;

public final class RefineryChamberModuleBlockEntity extends BlockEntity implements GeoBlockEntity {
    private static final List<Vec3i> CORE_POSITIONS = List.of(
            new Vec3i(0,0,-1), new Vec3i(1,0,-1), new Vec3i(1,0,0),
            new Vec3i(2,0,-1), new Vec3i(2,0,0));
    private static final RawAnimation PACKAGED = RawAnimation.begin().thenLoop("packaged");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation DEPLOY = RawAnimation.begin().thenPlay("deploy");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final AnimationController<RefineryChamberModuleBlockEntity> controller =
            new AnimationController<RefineryChamberModuleBlockEntity>("machine", 0,
                    state -> state.setAndContinue(isActive() ? IDLE : PACKAGED))
                    .triggerableAnim("deploy", DEPLOY);

    private final List<BlockPos> connectedCores = new ArrayList<>();
    private BlockPos refineryOffset = BlockPos.ZERO;

    public RefineryChamberModuleBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.REFINERY_CHAMBER_MODULE_TYPE, pos, state);
    }

    public boolean isActive() { return getBlockState().getValue(RefineryChamberModuleBlock.ASSEMBLED); }
    public boolean isActive(BlockState state) { return state.getValue(RefineryChamberModuleBlock.ASSEMBLED); }

    public void setOwningRefinery(RefineryBlockEntity refinery) {
        BlockPos offset = refinery.getBlockPos().subtract(worldPosition);
        if (!refineryOffset.equals(offset)) {
            refineryOffset = offset;
            setChanged();
            sync();
        }
    }

    public void clearOwningRefinery() {
        if (refineryOffset.equals(BlockPos.ZERO)) return;
        refineryOffset = BlockPos.ZERO;
        setChanged();
        sync();
    }

    @Nullable
    public RefineryBlockEntity getOwningRefinery() {
        if (level == null || refineryOffset.equals(BlockPos.ZERO)) return null;
        BlockEntity entity = level.getBlockEntity(worldPosition.offset(refineryOffset));
        return entity instanceof RefineryBlockEntity refinery ? refinery : null;
    }

    @Nullable
    public FabricFluidTank getFluidStorage() {
        if (!isActive()) return null;
        RefineryBlockEntity refinery = getOwningRefinery();
        if (refinery == null) return null;
        return refinery.getModuleTank(worldPosition.getY() - refinery.getBlockPos().getY() - 2);
    }

    public String getStatusLine() {
        FabricFluidTank tank = getFluidStorage();
        if (tank == null) return "Refinery chamber: not linked to an active refinery";
        String fluid = tank.fluid().isBlank() ? "empty" :
                net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(tank.fluid().getFluid()).toString();
        return "Refinery chamber · " + fluid + " · " + tank.amount()/81 + "/" + tank.capacity()/81 + " mB";
    }

    public boolean placeNextCore(ServerLevel world, net.minecraft.world.item.ItemStack stack,
                                 FabricMachineCoreBlock coreBlock) {
        if (stack.isEmpty() || isActive()) return false;
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        for (Vec3i offset : CORE_POSITIONS) {
            BlockPos target = worldPosition.offset(rotate(offset, facing));
            BlockState targetState = world.getBlockState(target);
            if (!targetState.isAir() && !targetState.canBeReplaced()) continue;
            world.setBlockAndUpdate(target, coreBlock.defaultBlockState());
            stack.shrink(1);
            return true;
        }
        return false;
    }

    public boolean assembleMultiblock(ServerLevel world) {
        if (isActive()) return true;
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        List<BlockPos> found = new ArrayList<>(CORE_POSITIONS.size());
        for (Vec3i offset : CORE_POSITIONS) {
            BlockPos corePos = worldPosition.offset(rotate(offset, facing));
            BlockState state = world.getBlockState(corePos);
            if (!(state.getBlock() instanceof FabricMachineCoreBlock)
                    || state.getValue(FabricMachineCoreBlock.USED)
                    || !(world.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity)) return false;
            found.add(corePos);
        }

        connectedCores.clear();
        for (BlockPos corePos : found) {
            world.setBlockAndUpdate(corePos,
                    world.getBlockState(corePos).setValue(FabricMachineCoreBlock.USED, true));
            if (!(world.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity core)) {
                disconnectCores(world);
                return false;
            }
            core.setControllerPos(worldPosition);
            connectedCores.add(corePos);
        }
        world.setBlockAndUpdate(worldPosition,
                getBlockState().setValue(RefineryChamberModuleBlock.ASSEMBLED, true));

        RefineryBlockEntity refinery = findRefineryBelow(world);
        if (refinery != null) {
            setOwningRefinery(refinery);
            refinery.refreshModules(world);
        }
        triggerAnim("machine", "deploy");
        setChanged();
        return true;
    }

    private RefineryBlockEntity findRefineryBelow(ServerLevel world) {
        for (int distance = 2; distance <= 3; distance++) {
            BlockPos candidate = worldPosition.below(distance);
            if (world.getBlockEntity(candidate) instanceof RefineryBlockEntity refinery) return refinery;
        }
        return null;
    }

    public void onCoreBroken(BlockPos brokenCore) {
        if (!(level instanceof ServerLevel world)) return;
        disconnectCores(world);
        world.setBlockAndUpdate(worldPosition,
                getBlockState().setValue(RefineryChamberModuleBlock.ASSEMBLED, false));
        notifyRefinery(world);
        setChanged();
    }

    public void onControllerBroken() {
        if (!(level instanceof ServerLevel world)) return;
        disconnectCores(world);
        notifyRefinery(world);
        setChanged();
    }

    private void notifyRefinery(ServerLevel world) {
        RefineryBlockEntity refinery = getOwningRefinery();
        if (refinery == null) refinery = findRefineryBelow(world);
        if (refinery != null) refinery.refreshModules(world);
    }

    private void disconnectCores(ServerLevel world) {
        for (BlockPos corePos : List.copyOf(connectedCores)) {
            if (world.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity core) {
                BlockState state = world.getBlockState(corePos);
                if (state.getBlock() instanceof FabricMachineCoreBlock && state.getValue(FabricMachineCoreBlock.USED))
                    world.setBlockAndUpdate(corePos, state.setValue(FabricMachineCoreBlock.USED, false));
                core.clearController();
            }
        }
        connectedCores.clear();
    }

    private void sync() {
        if (level != null && !level.isClientSide())
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    private static Vec3i rotate(Vec3i p, Direction facing) {
        return switch (facing) {
            case NORTH -> new BlockPos(p.getZ(), p.getY(), p.getX());
            case WEST -> new BlockPos(p.getX(), p.getY(), -p.getZ());
            case SOUTH -> new BlockPos(-p.getZ(), p.getY(), -p.getX());
            case EAST -> new BlockPos(-p.getX(), p.getY(), p.getZ());
            default -> p;
        };
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("RefineryOffset", BlockPos.CODEC, refineryOffset);
        var list = output.childrenList("ConnectedCores");
        for (BlockPos core : connectedCores)
            list.addChild().store("pos", BlockPos.CODEC, core.subtract(worldPosition));
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        refineryOffset = input.read("RefineryOffset", BlockPos.CODEC).orElse(BlockPos.ZERO);
        connectedCores.clear();
        for (var child : input.childrenListOrEmpty("ConnectedCores"))
            child.read("pos", BlockPos.CODEC).ifPresent(offset -> connectedCores.add(worldPosition.offset(offset)));
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(controller);
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
