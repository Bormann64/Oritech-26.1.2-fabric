package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import java.util.List;

public final class FabricMachineYieldAddonBlock extends FaceAttachedHorizontalDirectionalBlock
        implements EntityBlock, FabricPaintableBlock {
    public static final MapCodec<FabricMachineYieldAddonBlock> CODEC =
            simpleCodec(FabricMachineYieldAddonBlock::new);
    public static final BooleanProperty ADDON_USED = BooleanProperty.create("addon_used");
    public static final EnumProperty<FabricPaintableBlock.ColorVariant> COLOR = FabricPaintableBlock.COLOR;

    private static final List<Vec3iOffset> FORGE_ADDON_POSITIONS = List.of(
            new Vec3iOffset(0, 0, 2),
            new Vec3iOffset(1, 0, 2),
            new Vec3iOffset(2, 0, 0),
            new Vec3iOffset(1, 0, -1),
            new Vec3iOffset(-1, 0, 1)
    );

    public FabricMachineYieldAddonBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(ADDON_USED, false)
                .setValue(FACING, Direction.NORTH)
                .setValue(FACE, AttachFace.FLOOR)
                .setValue(COLOR, FabricPaintableBlock.ColorVariant.ORANGE));
    }

    @Override
    protected MapCodec<? extends FaceAttachedHorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ADDON_USED, FACING, FACE, COLOR);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state == null) return null;
        return state.setValue(ADDON_USED, false).setValue(COLOR, FabricPaintableBlock.ColorVariant.ORANGE);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FabricMachineYieldAddonBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!(level instanceof ServerLevel serverLevel)) return;

        for (Direction facing : List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST)) {
            for (Vec3iOffset relative : FORGE_ADDON_POSITIONS) {
                BlockPos controllerPos = pos.subtract(rotateOffset(relative, facing));
                if (serverLevel.getBlockState(controllerPos).getBlock() instanceof FragmentForgeBlock
                        && serverLevel.getBlockEntity(controllerPos) instanceof FragmentForgeBlockEntity forge) {
                    serverLevel.getServer().execute(() -> {
                        if (!forge.isRemoved()) forge.refreshYieldAddons(null);
                    });
                    return;
                }
            }
            for (Vec3i relative : FoundryBlockEntity.ADDON_POSITIONS) {
                BlockPos controllerPos = pos.subtract(rotateOffset(
                        new Vec3iOffset(relative.getX(), relative.getY(), relative.getZ()), facing));
                if (serverLevel.getBlockState(controllerPos).getBlock() instanceof FoundryBlock
                        && serverLevel.getBlockEntity(controllerPos) instanceof FoundryBlockEntity foundry) {
                    serverLevel.getServer().execute(() -> {
                        if (!foundry.isRemoved()) foundry.refreshYieldAddons(null);
                    });
                    return;
                }
            }
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && state.getValue(ADDON_USED)
                && level.getBlockEntity(pos) instanceof FabricMachineYieldAddonBlockEntity addon) {
            BlockPos controllerPos = addon.getControllerPos();
            if (level.getBlockEntity(controllerPos) instanceof FragmentForgeBlockEntity forge) {
                forge.refreshYieldAddons(pos);
            } else if (level.getBlockEntity(controllerPos) instanceof FoundryBlockEntity foundry) {
                foundry.refreshYieldAddons(pos);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (state.getBlock() != newState.getBlock() && !level.isClientSide()
                && state.getValue(ADDON_USED)
                && level.getBlockEntity(pos) instanceof FabricMachineYieldAddonBlockEntity addon) {
            BlockPos controllerPos = addon.getControllerPos();
            if (level.getBlockEntity(controllerPos) instanceof FragmentForgeBlockEntity forge) {
                forge.refreshYieldAddons(pos);
            } else if (level.getBlockEntity(controllerPos) instanceof FoundryBlockEntity foundry) {
                foundry.refreshYieldAddons(pos);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    private static BlockPos rotateOffset(Vec3iOffset offset, Direction facing) {
        return switch (facing) {
            case NORTH -> new BlockPos(offset.z(), offset.y(), offset.x());
            case WEST -> new BlockPos(offset.x(), offset.y(), -offset.z());
            case SOUTH -> new BlockPos(-offset.z(), offset.y(), -offset.x());
            case EAST -> new BlockPos(-offset.x(), offset.y(), offset.z());
            default -> new BlockPos(offset.x(), offset.y(), offset.z());
        };
    }

    private record Vec3iOffset(int x, int y, int z) {}
}
