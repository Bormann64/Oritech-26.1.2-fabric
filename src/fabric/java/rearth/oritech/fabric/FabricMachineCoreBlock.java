package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import org.jetbrains.annotations.Nullable;

public final class FabricMachineCoreBlock extends BaseEntityBlock {
    public static final MapCodec<FabricMachineCoreBlock> CODEC = simpleCodec(properties -> new FabricMachineCoreBlock(properties, 1));
    public static final BooleanProperty USED = BooleanProperty.create("core_used");

    private final int tier;

    public FabricMachineCoreBlock(Properties properties, int tier) {
        super(properties);
        this.tier = Math.max(1, tier);
        registerDefaultState(defaultBlockState().setValue(USED, false));
    }

    public int getTier() {
        return tier;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(USED);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return state.getValue(USED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                               BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FabricMachineCoreBlockEntity(pos, state);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.player.Player player) {
        if (!level.isClientSide()) notifyController(level, pos, state);
        return super.playerWillDestroy(level, pos, state, player);
    }

    private static void notifyController(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockState state) {
        if (state.getValue(USED)
                && level.getBlockEntity(pos) instanceof FabricMachineCoreBlockEntity core
                && core.hasController()
                && level.getBlockEntity(core.getControllerPos()) instanceof BlockEntity controller) {
            if (controller instanceof AtomicForgeBlockEntity forge) {
                forge.onCoreBroken(level);
            } else if (controller instanceof RefineryChamberModuleBlockEntity module) {
                module.onCoreBroken(level);
            }
        }
    }

    @Override
    public void destroy(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockState state) {
        if (!level.isClientSide() && state.getValue(USED)
                && level.getBlockEntity(pos) instanceof FabricMachineCoreBlockEntity core
                && core.hasController()
                && level.getBlockEntity(core.getControllerPos()) instanceof BlockEntity controller) {
            if (controller instanceof AtomicForgeBlockEntity forge) {
                forge.onCoreBroken(level);
            } else if (controller instanceof RefineryChamberModuleBlockEntity module) {
                module.onCoreBroken(level);
            }
        }
        super.destroy(level, pos, state);
    }
}
