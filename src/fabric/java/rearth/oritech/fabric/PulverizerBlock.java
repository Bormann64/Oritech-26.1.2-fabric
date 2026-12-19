package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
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

public final class PulverizerBlock extends BaseEntityBlock {
    public static final MapCodec<PulverizerBlock> CODEC = simpleCodec(PulverizerBlock::new);

    public PulverizerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PulverizerBlockEntity(pos, state);
    }

    @Override
    public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                       net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof PulverizerBlockEntity pulverizer) {
            if (pulverizer.insertInput(stack)) {
                player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Input loaded"));
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof PulverizerBlockEntity pulverizer) {
            if (pulverizer.extractOutputs(player)) {
                player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Pulverizer output collected"));
            } else {
                player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(
                        "Oritech Pulverizer · " + pulverizer.getStoredEnergy() + "/" + pulverizer.getEnergyCapacity() +
                        " RF · progress " + pulverizer.getProgress() + "/" + PulverizerBlockEntity.RECIPE_TIME));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != OritechFabricContent.PULVERIZER_TYPE) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<PulverizerBlockEntity>) (world, pos, blockState, entity) -> {
            if (world instanceof ServerLevel serverLevel) entity.serverTick(serverLevel);
        };
    }
}
