package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public abstract class FabricGeneratorBlock extends BaseEntityBlock {
    public static final BooleanProperty ASSEMBLED = BooleanProperty.create("machine_assembled");

    protected FabricGeneratorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ASSEMBLED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(ASSEMBLED);
    }

    protected abstract BlockEntityType<? extends FabricMultiblockGeneratorBlockEntity> generatorType();

    protected abstract boolean insertInput(ServerLevel level, BlockPos pos, ItemStack stack, Player player,
                                           net.minecraft.world.InteractionHand hand);

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                       Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel serverLevel)
                || !(level.getBlockEntity(pos) instanceof FabricMultiblockGeneratorBlockEntity generator)) {
            return InteractionResult.PASS;
        }

        if (stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof FabricMachineCoreBlock
                && generator.placeCore(serverLevel, stack, player)) {
            player.sendOverlayMessage(Component.literal("Generator core placed"));
            return InteractionResult.SUCCESS;
        }

        if (insertInput(serverLevel, pos, stack, player, hand)) {
            player.sendOverlayMessage(Component.literal("Generator fuel/input loaded"));
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel serverLevel)
                || !(level.getBlockEntity(pos) instanceof FabricMultiblockGeneratorBlockEntity generator)) {
            return InteractionResult.PASS;
        }

        if (!generator.isAssembled()) {
            if (generator.assemble(serverLevel)) {
                player.sendOverlayMessage(Component.literal("Generator assembled"));
            } else {
                player.sendOverlayMessage(Component.literal("Generator requires one Machine Core directly above"));
            }
            return InteractionResult.SUCCESS;
        }

        player.sendOverlayMessage(Component.literal(
                getDescriptionId() + " · " + generator.getStoredEnergy() + "/" +
                generator.getEnergyCapacity() + " RF · burn " +
                generator.getBurnTime() + "/" + generator.getMaxBurnTime()));
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()
                && level.getBlockEntity(pos) instanceof FabricMultiblockGeneratorBlockEntity generator) {
            generator.releaseCore(level);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void destroy(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockState state) {
        if (!level.isClientSide()
                && level.getBlockEntity(pos) instanceof FabricMultiblockGeneratorBlockEntity generator) {
            generator.releaseCore(level);
        }
        super.destroy(level, pos, state);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                   BlockEntityType<T> type) {
        if (level.isClientSide() || type != generatorType()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<FabricMultiblockGeneratorBlockEntity>)
                (world, pos, blockState, generator) -> {
                    if (world instanceof ServerLevel serverLevel) generator.serverTick(serverLevel);
                };
    }
}
