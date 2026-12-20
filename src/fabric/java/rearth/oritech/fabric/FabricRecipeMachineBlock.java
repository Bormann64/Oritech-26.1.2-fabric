package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public abstract class FabricRecipeMachineBlock extends BaseEntityBlock {
    protected FabricRecipeMachineBlock(Properties properties) {
        super(properties);
    }

    protected abstract BlockEntityType<? extends FabricRecipeMachineBlockEntity> machineType();

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                       net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof FabricRecipeMachineBlockEntity machine
                && machine.insertInput(serverLevel, stack)) {
            player.sendOverlayMessage(Component.literal("Input loaded"));
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof FabricRecipeMachineBlockEntity machine))
            return InteractionResult.PASS;

        if (player.isShiftKeyDown() && machine.extractInputs(player)) {
            player.sendOverlayMessage(Component.literal("Machine inputs returned"));
            return InteractionResult.SUCCESS;
        }

        if (machine.extractOutput(player)) {
            player.sendOverlayMessage(Component.literal("Machine output collected"));
        } else {
            player.sendOverlayMessage(Component.literal(
                    getDescriptionId() + " · " + machine.getStoredEnergy() + "/" +
                    machine.getEnergyCapacity() + " RF · progress " + machine.getProgress()));
        }
        return InteractionResult.SUCCESS;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != machineType()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker) (world, pos, blockState, entity) -> {
            if (world instanceof ServerLevel serverLevel
                    && entity instanceof FabricRecipeMachineBlockEntity machine) {
                machine.serverTick(serverLevel);
            }
        };
    }
}
