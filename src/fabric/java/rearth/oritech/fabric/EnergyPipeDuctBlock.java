package rearth.oritech.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class EnergyPipeDuctBlock extends Block implements EnergyPipeWrenchable {
    public static final MapCodec<EnergyPipeDuctBlock> CODEC = simpleCodec(EnergyPipeDuctBlock::new);

    private final boolean superConductor;

    public EnergyPipeDuctBlock(Properties properties) {
        this(properties, false);
    }

    protected EnergyPipeDuctBlock(Properties properties, boolean superConductor) {
        super(properties);
        this.superConductor = superConductor;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    public boolean isSuperConductor() {
        return superConductor;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean notify) {
        if (oldState.getBlock() == state.getBlock()) return;
        EnergyPipeNetworkCache.invalidate(level);
        if (level.isClientSide()) return;

        for (Direction side : Direction.values()) {
            EnergyPipeBlock.connectToNewDuct(level, pos.relative(side), side.getOpposite(), superConductor);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block sourceBlock,
                                   net.minecraft.world.level.redstone.Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, sourceBlock, orientation, movedByPiston);
        EnergyPipeNetworkCache.invalidate(level);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) EnergyPipeNetworkCache.invalidate(level);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public InteractionResult onWrenchUse(BlockState state, Level level, BlockPos pos,
                                         Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;
        level.destroyBlock(pos, true, player);
        EnergyPipeNetworkCache.invalidate(level);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult onWrenchUseNeighbor(BlockState state, BlockState neighborState,
                                                  Level level, BlockPos pos, BlockPos neighborPos,
                                                  Direction neighborFace, Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }
}
