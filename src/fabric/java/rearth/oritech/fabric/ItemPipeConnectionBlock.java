package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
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
import net.minecraft.world.phys.shapes.Shapes;

/**
 * Inventory-facing item-pipe segment. It shares the buffered Fabric transport
 * entity with normal segments while using the original interface blockstate.
 */
public class ItemPipeConnectionBlock extends ItemPipeBlock {
    public static final MapCodec<ItemPipeConnectionBlock> CODEC = simpleCodec(ItemPipeConnectionBlock::new);
    public static final int EXTRACT = 2;

    public ItemPipeConnectionBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends net.minecraft.world.level.block.BaseEntityBlock> codec() {
        return CODEC;
    }

    /**
     * Returns whether this interface is configured to extract from the given side.
     * The state values match the original pipe: 0 = disconnected, 1 = normal
     * connection, 2 = extraction source.
     */
    public boolean isSideExtracting(BlockState state, Direction side) {
        return state.getValue(ItemPipeBlock.property(side)) == EXTRACT;
    }

    /**
     * Toggles extraction for one connected inventory side. Only a side that
     * currently exposes item storage can be switched.
     */
    public boolean toggleExtractSide(Level level, BlockPos pos, Direction side) {
        if (level.isClientSide()) return false;

        BlockState state = level.getBlockState(pos);
        if (!state.is(this)) return false;

        var property = ItemPipeBlock.property(side);
        if (state.getValue(property) == 0) return false;

        BlockPos inventoryPos = pos.relative(side);
        if (ItemStorage.SIDED.find(level, inventoryPos, side.getOpposite()) == null) return false;

        int nextValue = isSideExtracting(state, side) ? 1 : EXTRACT;
        level.setBlock(pos, state.setValue(property, nextValue),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE, 0);
        ItemPipeNetworkCache.invalidate(level);
        return true;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        Direction clickedSide = hit.getDirection();
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        if (!toggleExtractSide(level, pos, clickedSide)) {
            return InteractionResult.PASS;
        }

        level.playSound(null, pos, SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_ON,
                SoundSource.BLOCKS, 0.9f, 1.2f);
        return InteractionResult.SUCCESS;
    }

    public static final class FramedItemPipeConnectionBlock extends ItemPipeConnectionBlock {
        public static final MapCodec<FramedItemPipeConnectionBlock> CODEC =
                simpleCodec(FramedItemPipeConnectionBlock::new);
        public FramedItemPipeConnectionBlock(Properties properties) { super(properties); }
        @Override protected MapCodec<? extends net.minecraft.world.level.block.BaseEntityBlock> codec() { return CODEC; }
        @Override protected BlockState normalVariantState() {
            return OritechFabricContent.FRAMED_ITEM_PIPE_BLOCK.defaultBlockState();
        }
        @Override protected BlockState connectionVariantState() {
            return OritechFabricContent.FRAMED_ITEM_PIPE_CONNECTION_BLOCK.defaultBlockState();
        }
        @Override protected net.minecraft.world.phys.shapes.VoxelShape shapeFor(BlockState state) { return Shapes.block(); }
    }

    public static final class TransparentItemPipeConnectionBlock extends ItemPipeConnectionBlock {
        public static final MapCodec<TransparentItemPipeConnectionBlock> CODEC =
                simpleCodec(TransparentItemPipeConnectionBlock::new);
        public TransparentItemPipeConnectionBlock(Properties properties) { super(properties); }
        @Override protected MapCodec<? extends net.minecraft.world.level.block.BaseEntityBlock> codec() { return CODEC; }
        @Override protected BlockState normalVariantState() {
            return OritechFabricContent.TRANSPARENT_ITEM_PIPE_BLOCK.defaultBlockState();
        }
        @Override protected BlockState connectionVariantState() {
            return OritechFabricContent.TRANSPARENT_ITEM_PIPE_CONNECTION_BLOCK.defaultBlockState();
        }
        @Override protected net.minecraft.world.phys.shapes.VoxelShape shapeFor(BlockState state) {
            return THICK_SHAPES[connectionMask(state)];
        }
    }

}
