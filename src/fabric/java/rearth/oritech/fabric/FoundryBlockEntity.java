package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

public final class FoundryBlockEntity extends FabricRecipeMachineBlockEntity implements FabricMachineAddonController {
    public static final List<Vec3i> CORE_POSITIONS = List.of(
            new Vec3i(0, 0, 1),
            new Vec3i(0, 1, 0),
            new Vec3i(0, 1, 1)
    );
    public static final List<Vec3i> ADDON_POSITIONS = List.of(
            new Vec3i(0, 0, -1),
            new Vec3i(0, 0, 2)
    );

    private final List<BlockPos> connectedCores = new ArrayList<>();
    private final List<BlockPos> connectedYieldAddons = new ArrayList<>();

    public FoundryBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.FOUNDRY_TYPE, pos, state, MachineKind.FOUNDRY);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !level.isClientSide()
                && state.getBlock() instanceof FoundryBlock
                && state.getValue(FoundryBlock.ASSEMBLED)) {
            onControllerBroken();
        }
    }

    @Override
    public boolean supportRecoloring() {
        return true;
    }

    @Override
    protected boolean canOperate() {
        return getBlockState().getValue(FoundryBlock.ASSEMBLED);
    }

    public List<BlockPos> getRequiredCorePositions() {
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        return CORE_POSITIONS.stream()
                .map(offset -> worldPosition.offset(rotatePosition(offset, facing)))
                .toList();
    }

    public List<BlockPos> getPotentialYieldAddonPositions() {
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        return ADDON_POSITIONS.stream()
                .map(offset -> worldPosition.offset(rotatePosition(offset, facing)))
                .toList();
    }

    public boolean placeNextCore(Player player) {
        ItemStack heldStack = player.getMainHandItem();
        if (heldStack.isEmpty() || getBlockState().getValue(FoundryBlock.ASSEMBLED)
                || !(heldStack.getItem() instanceof net.minecraft.world.item.BlockItem blockItem)
                || !(blockItem.getBlock() instanceof FabricMachineCoreBlock)
                || !(level instanceof ServerLevel serverLevel)) {
            return false;
        }

        // Keep the original core-socket ordering and skip occupied, non-replaceable positions.
        for (BlockPos target : getRequiredCorePositions()) {
            BlockState targetState = serverLevel.getBlockState(target);
            if (!targetState.isAir() && !targetState.canBeReplaced()) continue;
            serverLevel.setBlockAndUpdate(target, blockItem.getBlock().defaultBlockState());
            if (!player.isCreative()) {
                heldStack.shrink(1);
                if (heldStack.isEmpty()) player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
            return true;
        }
        return false;
    }

    /**
     * Validates every original core socket before changing any block state or controller link.
     * This mirrors the upstream all-or-nothing assembly rule.
     */
    public boolean assembleMultiblock(ServerLevel serverLevel) {
        if (getBlockState().getValue(FoundryBlock.ASSEMBLED)) return true;

        List<BlockPos> found = new ArrayList<>(CORE_POSITIONS.size());
        for (BlockPos corePos : getRequiredCorePositions()) {
            BlockState state = serverLevel.getBlockState(corePos);
            if (!(state.getBlock() instanceof FabricMachineCoreBlock)
                    || state.getValue(FabricMachineCoreBlock.USED)
                    || !(serverLevel.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity)) {
                return false;
            }
            found.add(corePos);
        }

        connectedCores.clear();
        for (BlockPos corePos : found) {
            FabricMachineCoreBlockEntity core =
                    (FabricMachineCoreBlockEntity) serverLevel.getBlockEntity(corePos);
            core.setControllerPos(worldPosition);
            serverLevel.setBlockAndUpdate(corePos,
                    serverLevel.getBlockState(corePos).setValue(FabricMachineCoreBlock.USED, true));
            connectedCores.add(corePos);
        }
        serverLevel.setBlockAndUpdate(worldPosition,
                getBlockState().setValue(FoundryBlock.ASSEMBLED, true));
        refreshYieldAddons(null);
        setChanged();
        return true;
    }

    @Override
    public List<BlockPos> getConnectedCorePositions() {
        return List.copyOf(connectedCores);
    }

    @Override
    public List<BlockPos> getConnectedPaintableAddons() {
        return List.copyOf(connectedYieldAddons);
    }

    /**
     * Rebuilds the Foundry's two original fixed addon sockets. Only Fabric Yield Addons
     * are linked in this slice; unsupported addon families are not claimed as ported.
     */
    public void refreshYieldAddons(BlockPos excludedPosition) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!getBlockState().getValue(FoundryBlock.ASSEMBLED)) {
            disconnectYieldAddons(serverLevel);
            return;
        }

        List<BlockPos> found = new ArrayList<>(ADDON_POSITIONS.size());
        for (BlockPos addonPos : getPotentialYieldAddonPositions()) {
            if (addonPos.equals(excludedPosition) || !serverLevel.hasChunkAt(addonPos)) continue;
            BlockState state = serverLevel.getBlockState(addonPos);
            if (!(state.getBlock() instanceof FabricMachineYieldAddonBlock)
                    || !(serverLevel.getBlockEntity(addonPos) instanceof FabricMachineYieldAddonBlockEntity addon)) {
                continue;
            }

            if (state.getValue(FabricMachineYieldAddonBlock.ADDON_USED)
                    && !addon.getControllerPos().equals(worldPosition)) {
                BlockEntity owner = serverLevel.getBlockEntity(addon.getControllerPos());
                if (owner instanceof FabricMachineAddonController) continue;
            }
            found.add(addonPos);
        }

        for (BlockPos previous : List.copyOf(connectedYieldAddons)) {
            if (found.contains(previous)) continue;
            if (serverLevel.getBlockEntity(previous) instanceof FabricMachineYieldAddonBlockEntity addon
                    && addon.getControllerPos().equals(worldPosition)) {
                BlockState state = serverLevel.getBlockState(previous);
                if (state.getBlock() instanceof FabricMachineYieldAddonBlock
                        && state.getValue(FabricMachineYieldAddonBlock.ADDON_USED)) {
                    serverLevel.setBlockAndUpdate(previous,
                            state.setValue(FabricMachineYieldAddonBlock.ADDON_USED, false));
                }
                addon.clearController();
            }
        }

        connectedYieldAddons.clear();
        for (BlockPos addonPos : found) {
            FabricMachineYieldAddonBlockEntity addon =
                    (FabricMachineYieldAddonBlockEntity) serverLevel.getBlockEntity(addonPos);
            addon.setControllerPos(worldPosition);
            BlockState state = serverLevel.getBlockState(addonPos);
            if (!state.getValue(FabricMachineYieldAddonBlock.ADDON_USED)) {
                serverLevel.setBlockAndUpdate(addonPos,
                        state.setValue(FabricMachineYieldAddonBlock.ADDON_USED, true));
            }
            connectedYieldAddons.add(addonPos);
        }
        setChanged();
    }

    /** Revalidates saved links when the controller BlockEntity is loaded. */
    public void rescanMultiblock() {
        if (!(level instanceof ServerLevel serverLevel) || !serverLevel.hasChunkAt(worldPosition)) return;

        List<BlockPos> found = new ArrayList<>(CORE_POSITIONS.size());
        for (BlockPos corePos : getRequiredCorePositions()) {
            if (!serverLevel.hasChunkAt(corePos)) return;
            BlockState state = serverLevel.getBlockState(corePos);
            if (!(state.getBlock() instanceof FabricMachineCoreBlock)
                    || !(serverLevel.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity core)) {
                resetInvalidMultiblock(serverLevel);
                return;
            }

            if (state.getValue(FabricMachineCoreBlock.USED)
                    && !core.getControllerPos().equals(worldPosition)) {
                // Never steal a core already owned by another machine controller.
                resetInvalidMultiblock(serverLevel);
                return;
            }
            found.add(corePos);
        }

        connectedCores.clear();
        for (BlockPos corePos : found) {
            FabricMachineCoreBlockEntity core =
                    (FabricMachineCoreBlockEntity) serverLevel.getBlockEntity(corePos);
            core.setControllerPos(worldPosition);
            BlockState state = serverLevel.getBlockState(corePos);
            if (!state.getValue(FabricMachineCoreBlock.USED)) {
                serverLevel.setBlockAndUpdate(corePos, state.setValue(FabricMachineCoreBlock.USED, true));
            }
            connectedCores.add(corePos);
        }

        BlockState state = serverLevel.getBlockState(worldPosition);
        if (!state.getValue(FoundryBlock.ASSEMBLED)) {
            serverLevel.setBlockAndUpdate(worldPosition, state.setValue(FoundryBlock.ASSEMBLED, true));
        }
        refreshYieldAddons(null);
        setChanged();
    }

    private void resetInvalidMultiblock(ServerLevel serverLevel) {
        disconnectCores(serverLevel);
        BlockState state = serverLevel.getBlockState(worldPosition);
        if (state.getBlock() instanceof FoundryBlock && state.getValue(FoundryBlock.ASSEMBLED)) {
            serverLevel.setBlockAndUpdate(worldPosition, state.setValue(FoundryBlock.ASSEMBLED, false));
        }
        disconnectYieldAddons(serverLevel);
        setWorking(false);
        setChanged();
    }

    public void onCoreBroken(BlockPos brokenCore) {
        if (!(level instanceof ServerLevel serverLevel) || !connectedCores.contains(brokenCore)) return;
        disconnectCores(serverLevel);
        BlockState state = serverLevel.getBlockState(worldPosition);
        if (state.getBlock() instanceof FoundryBlock && state.getValue(FoundryBlock.ASSEMBLED)) {
            serverLevel.setBlockAndUpdate(worldPosition, state.setValue(FoundryBlock.ASSEMBLED, false));
        }
        disconnectYieldAddons(serverLevel);
        setWorking(false);
        setChanged();
    }

    public void onControllerBroken() {
        if (!(level instanceof ServerLevel serverLevel)) return;
        disconnectCores(serverLevel);
        disconnectYieldAddons(serverLevel);
        setWorking(false);
        setChanged();
    }

    private void disconnectCores(ServerLevel serverLevel) {
        for (BlockPos corePos : List.copyOf(connectedCores)) {
            if (!(serverLevel.getBlockEntity(corePos) instanceof FabricMachineCoreBlockEntity core)
                    || !core.getControllerPos().equals(worldPosition)) continue;
            BlockState state = serverLevel.getBlockState(corePos);
            if (state.getBlock() instanceof FabricMachineCoreBlock
                    && state.getValue(FabricMachineCoreBlock.USED)) {
                serverLevel.setBlockAndUpdate(corePos, state.setValue(FabricMachineCoreBlock.USED, false));
            }
            core.clearController();
        }
        connectedCores.clear();
    }

    private void disconnectYieldAddons(ServerLevel serverLevel) {
        for (BlockPos addonPos : List.copyOf(connectedYieldAddons)) {
            if (!(serverLevel.getBlockEntity(addonPos) instanceof FabricMachineYieldAddonBlockEntity addon)
                    || !addon.getControllerPos().equals(worldPosition)) continue;
            BlockState state = serverLevel.getBlockState(addonPos);
            if (state.getBlock() instanceof FabricMachineYieldAddonBlock
                    && state.getValue(FabricMachineYieldAddonBlock.ADDON_USED)) {
                serverLevel.setBlockAndUpdate(addonPos,
                        state.setValue(FabricMachineYieldAddonBlock.ADDON_USED, false));
            }
            addon.clearController();
        }
        connectedYieldAddons.clear();
    }

    private static BlockPos rotatePosition(Vec3i relative, Direction facing) {
        return switch (facing) {
            case NORTH -> new BlockPos(relative.getZ(), relative.getY(), relative.getX());
            case WEST -> new BlockPos(relative.getX(), relative.getY(), -relative.getZ());
            case SOUTH -> new BlockPos(-relative.getZ(), relative.getY(), -relative.getX());
            case EAST -> new BlockPos(-relative.getX(), relative.getY(), relative.getZ());
            default -> new BlockPos(relative.getX(), relative.getY(), relative.getZ());
        };
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        var cores = output.childrenList("ConnectedCores");
        for (BlockPos corePos : connectedCores) {
            cores.addChild().store("pos", BlockPos.CODEC, corePos.subtract(worldPosition));
        }
        var addons = output.childrenList("ConnectedYieldAddons");
        for (BlockPos addonPos : connectedYieldAddons) {
            addons.addChild().store("pos", BlockPos.CODEC, addonPos.subtract(worldPosition));
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        connectedCores.clear();
        for (var data : input.childrenListOrEmpty("ConnectedCores")) {
            data.read("pos", BlockPos.CODEC).ifPresent(offset -> connectedCores.add(worldPosition.offset(offset)));
        }
        connectedYieldAddons.clear();
        for (var data : input.childrenListOrEmpty("ConnectedYieldAddons")) {
            data.read("pos", BlockPos.CODEC).ifPresent(offset -> connectedYieldAddons.add(worldPosition.offset(offset)));
        }
    }
}
