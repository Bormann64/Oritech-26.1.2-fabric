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

public final class AtomicForgeBlock extends BaseEntityBlock {
    public static final MapCodec<AtomicForgeBlock> CODEC = simpleCodec(AtomicForgeBlock::new);
    public static final BooleanProperty ASSEMBLED = BooleanProperty.create("machine_assembled");

    public AtomicForgeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ASSEMBLED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(ASSEMBLED);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AtomicForgeBlockEntity(pos, state);
    }

    @Override
    public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                       Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel serverLevel)
                || !(level.getBlockEntity(pos) instanceof AtomicForgeBlockEntity forge)) {
            return InteractionResult.PASS;
        }

        if (stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof FabricMachineCoreBlock
                && !forge.isAssembled()) {
            if (forge.placeNextCore(serverLevel, player, stack)) {
                player.sendOverlayMessage(Component.literal("Atomic Forge core placed"));
                return InteractionResult.SUCCESS;
            }
            player.sendOverlayMessage(Component.literal("No remaining Atomic Forge core position"));
            return InteractionResult.SUCCESS;
        }

        if (forge.insertInput(stack)) {
            player.sendOverlayMessage(Component.literal("Atomic Forge input loaded"));
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel serverLevel)
                || !(level.getBlockEntity(pos) instanceof AtomicForgeBlockEntity forge)) {
            return InteractionResult.PASS;
        }

        if (!forge.isAssembled()) {
            if (forge.assemble(serverLevel)) {
                player.sendOverlayMessage(Component.literal("Atomic Forge assembled"));
            } else {
                player.sendOverlayMessage(Component.literal("Atomic Forge requires eight Machine Cores around the controller"));
            }
            return InteractionResult.SUCCESS;
        }

        if (forge.extractOutput(player)) {
            player.sendOverlayMessage(Component.literal("Atomic Forge output collected"));
        } else {
            player.sendOverlayMessage(Component.literal(
                    "Atomic Forge · " + forge.getStoredEnergy() + "/" + forge.getEnergyCapacity() +
                    " RF · core quality " + String.format(java.util.Locale.ROOT, "%.1f", forge.getCoreQuality()) +
                    " · progress " + forge.getProgress() + "/" + forge.getProgressDuration()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof AtomicForgeBlockEntity forge) {
            forge.releaseCores(level);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void destroy(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockState state) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof AtomicForgeBlockEntity forge) {
            forge.releaseCores(level);
        }
        super.destroy(level, pos, state);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                   BlockEntityType<T> type) {
        if (level.isClientSide() || type != OritechFabricContent.ATOMIC_FORGE_TYPE) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<AtomicForgeBlockEntity>) (world, blockPos, blockState, entity) -> {
            if (world instanceof ServerLevel serverLevel) entity.serverTick(serverLevel);
        };
    }
}
