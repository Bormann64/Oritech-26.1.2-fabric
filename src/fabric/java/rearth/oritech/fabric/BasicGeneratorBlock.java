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

public final class BasicGeneratorBlock extends BaseEntityBlock {
    public static final MapCodec<BasicGeneratorBlock> CODEC = simpleCodec(BasicGeneratorBlock::new);

    public BasicGeneratorBlock(Properties properties) {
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
        return new BasicGeneratorBlockEntity(pos, state);
    }

    @Override
    public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                       net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof BasicGeneratorBlockEntity generator) {
            if (generator.insertFuel(serverLevel, stack)) {
                player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Fuel added"));
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof BasicGeneratorBlockEntity generator) {
            player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(
                    "Oritech Basic Generator · " + generator.getStoredEnergy() + "/" + generator.getEnergyCapacity() +
                    " RF · burn " + generator.getBurnTime() + "/" + generator.getMaxBurnTime()));
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != OritechFabricContent.BASIC_GENERATOR_TYPE) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BasicGeneratorBlockEntity>) (world, pos, blockState, entity) -> {
            if (world instanceof ServerLevel serverLevel) entity.serverTick(serverLevel);
        };
    }
}
