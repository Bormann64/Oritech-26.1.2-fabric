package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class BioGeneratorBlock extends FabricGeneratorBlock {
    public static final MapCodec<BioGeneratorBlock> CODEC = simpleCodec(BioGeneratorBlock::new);

    public BioGeneratorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends net.minecraft.world.level.block.BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends FabricMultiblockGeneratorBlockEntity> generatorType() {
        return OritechFabricContent.BIO_GENERATOR_TYPE;
    }

    @Override
    protected boolean insertInput(ServerLevel level, ItemStack stack, Player player,
                                  net.minecraft.world.InteractionHand hand) {
        return level.getBlockEntity(player.blockPosition()) instanceof BioGeneratorBlockEntity ignored
                ? false
                : false;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BioGeneratorBlockEntity(pos, state);
    }

    @Override
    protected boolean insertInputAt(ServerLevel level, BlockPos pos, ItemStack stack,
                                    Player player, net.minecraft.world.InteractionHand hand) {
        return level.getBlockEntity(pos) instanceof BioGeneratorBlockEntity generator
                && generator.insertFuel(stack);
    }
}
