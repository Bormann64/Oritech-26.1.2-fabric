package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public final class BedrockExtractorBlock extends BaseEntityBlock {
    public static final MapCodec<BedrockExtractorBlock> CODEC = simpleCodec(BedrockExtractorBlock::new);

    public BedrockExtractorBlock(Properties properties) {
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
        return new BedrockExtractorBlockEntity(pos, state);
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof BedrockExtractorBlockEntity extractor) {
            if (extractor.extractOutput(player)) {
                player.sendOverlayMessage(Component.literal("Bedrock Extractor output collected"));
            } else {
                player.sendOverlayMessage(Component.literal(
                        "Oritech Bedrock Extractor · " + extractor.getStoredEnergy() + "/" +
                        extractor.getEnergyCapacity() + " RF · progress " +
                        extractor.getProgress() + "/" + extractor.getRequiredProgress() +
                        " · resource nodes " + extractor.getTargetCount()));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                   BlockEntityType<T> type) {
        if (level.isClientSide() || type != OritechFabricContent.BEDROCK_EXTRACTOR_TYPE) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BedrockExtractorBlockEntity>) (world, pos, blockState, entity) -> {
            if (world instanceof ServerLevel serverLevel) entity.serverTick(serverLevel);
        };
    }
}
