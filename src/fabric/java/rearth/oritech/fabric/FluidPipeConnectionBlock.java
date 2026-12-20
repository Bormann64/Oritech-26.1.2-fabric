package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Machine-facing Fluid Pipe segment. Each of its six connected sides can be
 * independently toggled between ordinary routing and fluid extraction.
 */
public final class FluidPipeConnectionBlock extends FluidPipeBlock {
    public static final MapCodec<FluidPipeConnectionBlock> CODEC = simpleCodec(FluidPipeConnectionBlock::new);
    public static final int EXTRACT = 2;

    public FluidPipeConnectionBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends net.minecraft.world.level.block.BaseEntityBlock> codec() {
        return CODEC;
    }

    public boolean isSideExtracting(BlockState state, Direction side) {
        return state.getValue(property(side)) == EXTRACT;
    }

    /**
     * Toggles a connected neighboring fluid handler between CONNECTION and EXTRACT.
     * The operation is intentionally rejected if that side no longer exposes fluid storage.
     */
    public boolean toggleExtractSide(Level level, BlockPos pos, Direction side) {
        if (level.isClientSide()) return false;

        BlockState state = level.getBlockState(pos);
        if (!state.is(this)) return false;

        var property = property(side);
        int current = state.getValue(property);
        if (current == NO_CONNECTION) return false;

        BlockPos neighborPos = pos.relative(side);
        if (FluidStorage.SIDED.find(level, neighborPos, side.getOpposite()) == null) return false;

        int next = current == EXTRACT ? CONNECTION : EXTRACT;
        level.setBlock(pos, state.setValue(property, next),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE, 0);
        FluidPipeNetworkCache.invalidate(level);
        return true;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        Direction clickedSide = hit.getDirection();
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        if (!toggleExtractSide(level, pos, clickedSide)) return InteractionResult.PASS;

        level.playSound(null, pos, SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_ON,
                SoundSource.BLOCKS, 0.9f, 1.2f);
        return InteractionResult.SUCCESS;
    }
}
