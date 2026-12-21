package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class FabricMachineCoreBlockEntity extends BlockEntity {
    private BlockPos controllerOffset = BlockPos.ZERO;
    private boolean controllerBreakNotified;

    public FabricMachineCoreBlockEntity(BlockPos pos, BlockState state) {
        super(OritechFabricContent.MACHINE_CORE_TYPE, pos, state);
    }

    public BlockPos getControllerPos() { return worldPosition.offset(controllerOffset); }

    public team.reborn.energy.api.EnergyStorage getEnergyStorage(Direction side) {
        if (level == null || !getBlockState().getValue(FabricMachineCoreBlock.USED)) return null;
        BlockEntity controller = level.getBlockEntity(getControllerPos());
        if (controller instanceof EnergyTransmissionPoleBlockEntity pole) {
            return pole.getEnergyStorage(side);
        }
        return null;
    }

    public void setControllerPos(BlockPos controllerPos) {
        BlockPos offset = controllerPos.subtract(worldPosition);
        if (controllerOffset.equals(offset)) return;
        controllerOffset = offset;
        controllerBreakNotified = false;
        setChanged();
        sync();
    }

    public void clearController() {
        if (controllerOffset.equals(BlockPos.ZERO)) return;
        controllerOffset = BlockPos.ZERO;
        setChanged();
        sync();
    }

    private void sync() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !level.isClientSide()
                && state.getBlock() instanceof FabricMachineCoreBlock
                && state.getValue(FabricMachineCoreBlock.USED)) {
            notifyControllerCoreBroken();
        }
    }

    public void notifyControllerCoreBroken() {
        if (level == null || level.isClientSide() || controllerBreakNotified) return;
        controllerBreakNotified = true;
        BlockEntity controller = level.getBlockEntity(getControllerPos());
        if (controller instanceof FragmentForgeBlockEntity forge) {
            forge.onCoreBroken(worldPosition);
        } else if (controller instanceof FoundryBlockEntity foundry) {
            foundry.onCoreBroken(worldPosition);
        } else if (controller instanceof RefineryBlockEntity refinery) {
            refinery.onCoreBroken(worldPosition);
        } else if (controller instanceof RefineryChamberModuleBlockEntity module) {
            module.onCoreBroken(worldPosition);
        } else if (controller instanceof EnergyTransmissionPoleBlockEntity pole) {
            pole.onCoreBroken(worldPosition);
        } else if (controller instanceof BigSolarPanelBlockEntity solarPanel) {
            solarPanel.onCoreBroken(worldPosition);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("controller", BlockPos.CODEC, controllerOffset);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        controllerOffset = input.read("controller", BlockPos.CODEC).orElse(BlockPos.ZERO);
    }

    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
