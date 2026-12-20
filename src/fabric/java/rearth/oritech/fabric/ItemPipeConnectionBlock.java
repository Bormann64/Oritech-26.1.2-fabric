package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;

/**
 * Inventory-facing item-pipe segment. It shares the buffered Fabric transport
 * entity with normal segments while using the original interface blockstate.
 */
public final class ItemPipeConnectionBlock extends ItemPipeBlock {
    public static final MapCodec<ItemPipeConnectionBlock> CODEC = simpleCodec(ItemPipeConnectionBlock::new);

    public ItemPipeConnectionBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends net.minecraft.world.level.block.BaseEntityBlock> codec() {
        return CODEC;
    }
}
