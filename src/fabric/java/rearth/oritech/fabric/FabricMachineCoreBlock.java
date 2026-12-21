package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public final class FabricMachineCoreBlock extends Block implements EntityBlock {
    public static final MapCodec<FabricMachineCoreBlock> CODEC = simpleCodec(FabricMachineCoreBlock::new);
    public static final BooleanProperty USED = BooleanProperty.create("core_used");

    public FabricMachineCoreBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(USED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(USED);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return state.getValue(USED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FabricMachineCoreBlockEntity(pos, state);
    }



    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        notifyControllerIfUsed(state, level, pos);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              BlockEntity blockEntity, ItemStack tool) {
        notifyControllerIfUsed(state, level, pos);
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
    }

    @Override
    public void destroy(LevelAccessor level, BlockPos pos, BlockState state) {
        notifyControllerIfUsed(state, level, pos);
        super.destroy(level, pos, state);
    }

    @Override
    protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos,
                                  net.minecraft.world.level.Explosion explosion,
                                  java.util.function.BiConsumer<ItemStack, BlockPos> onHit) {
        notifyControllerIfUsed(state, level, pos);
        super.onExplosionHit(state, level, pos, explosion, onHit);
    }

    private static void notifyControllerIfUsed(BlockState state, LevelAccessor level, BlockPos pos) {
        if (!level.isClientSide() && state.getValue(USED)
                && level.getBlockEntity(pos) instanceof FabricMachineCoreBlockEntity core) {
            core.notifyControllerCoreBroken();
        }
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        if (!state.getValue(USED)) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof FabricMachineCoreBlockEntity core) {
            BlockPos controllerPos = core.getControllerPos();
            if (controllerPos.equals(pos)) return InteractionResult.PASS;
            BlockState controllerState = level.getBlockState(controllerPos);
            BlockHitResult forwarded = new BlockHitResult(
                    hit.getLocation(), hit.getDirection(), controllerPos, hit.isInside());
            if (controllerState.getBlock() instanceof EnergyTransmissionPoleBlock poleBlock) {
                return poleBlock.useWithoutItem(controllerState, level, controllerPos, player, forwarded);
            }
            if (controllerState.getBlock() instanceof FragmentForgeBlock forgeBlock) {
                return forgeBlock.useWithoutItem(controllerState, level, controllerPos, player, forwarded);
            }
            if (controllerState.getBlock() instanceof FoundryBlock foundryBlock) {
                return foundryBlock.useWithoutItem(controllerState, level, controllerPos, player, forwarded);
            }
            if (controllerState.getBlock() instanceof RefineryBlock refineryBlock) {
                return refineryBlock.useWithoutItem(controllerState, level, controllerPos, player, forwarded);
            }
            if (controllerState.getBlock() instanceof RefineryChamberModuleBlock moduleBlock) {
                return moduleBlock.useWithoutItem(controllerState, level, controllerPos, player, forwarded);
            }
            if (controllerState.getBlock() instanceof BigSolarPanelBlock solarPanelBlock) {
                return solarPanelBlock.useWithoutItem(controllerState, level, controllerPos, player, forwarded);
            }
            return InteractionResult.PASS;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
                                          BlockPos pos, Player player,
                                          net.minecraft.world.InteractionHand hand,
                                          BlockHitResult hit) {
        if (!state.getValue(USED)) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof FabricMachineCoreBlockEntity core) {
            BlockPos controllerPos = core.getControllerPos();
            if (controllerPos.equals(pos)) return InteractionResult.PASS;
            BlockState controllerState = level.getBlockState(controllerPos);
            BlockHitResult forwarded = new BlockHitResult(
                    hit.getLocation(), hit.getDirection(), controllerPos, hit.isInside());
            if (controllerState.getBlock() instanceof EnergyTransmissionPoleBlock poleBlock) {
                return poleBlock.useItemOn(stack, controllerState, level, controllerPos, player, hand, forwarded);
            }
            if (controllerState.getBlock() instanceof FragmentForgeBlock forgeBlock) {
                return forgeBlock.useItemOn(stack, controllerState, level, controllerPos, player, hand, forwarded);
            }
            if (controllerState.getBlock() instanceof FoundryBlock foundryBlock) {
                return foundryBlock.useItemOn(stack, controllerState, level, controllerPos, player, hand, forwarded);
            }
            if (controllerState.getBlock() instanceof RefineryBlock refineryBlock) {
                return refineryBlock.useItemOn(stack, controllerState, level, controllerPos, player, hand, forwarded);
            }
            if (controllerState.getBlock() instanceof RefineryChamberModuleBlock moduleBlock) {
                return moduleBlock.useItemOn(stack, controllerState, level, controllerPos, player, hand, forwarded);
            }
            if (controllerState.getBlock() instanceof BigSolarPanelBlock solarPanelBlock) {
                return solarPanelBlock.useItemOn(stack, controllerState, level, controllerPos, player, hand, forwarded);
            }
        }
        return InteractionResult.PASS;
    }
}
