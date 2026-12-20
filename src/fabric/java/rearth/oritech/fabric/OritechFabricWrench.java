package rearth.oritech.fabric;

import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Fabric implementation of the Oritech wrench interaction flow for energy pipes. */
public final class OritechFabricWrench extends Item {
    public static final int ACTION_COOLDOWN = 8;

    @FunctionalInterface
    public interface ClientUseHandler {
        InteractionResult use(Level level, Player player, InteractionHand hand);
    }

    private static ClientUseHandler clientUseHandler;

    public static void registerClientUseHandler(ClientUseHandler handler) {
        clientUseHandler = handler;
    }

    public OritechFabricWrench(Properties properties) {
        super(properties);
    }

    public static Tool createToolComponent() {
        HolderSet<Block> mineablePipes = HolderSet.direct(
                OritechFabricContent.ENERGY_PIPE_BLOCK.builtInRegistryHolder(),
                OritechFabricContent.ENERGY_PIPE_CONNECTION_BLOCK.builtInRegistryHolder(),
                OritechFabricContent.ENERGY_PIPE_DUCT_BLOCK.builtInRegistryHolder(),
                OritechFabricContent.SUPERCONDUCTOR_BLOCK.builtInRegistryHolder(),
                OritechFabricContent.SUPERCONDUCTOR_CONNECTION_BLOCK.builtInRegistryHolder(),
                OritechFabricContent.SUPERCONDUCTOR_DUCT_BLOCK.builtInRegistryHolder(),
                OritechFabricContent.ITEM_PIPE_BLOCK.builtInRegistryHolder(),
                OritechFabricContent.ITEM_PIPE_CONNECTION_BLOCK.builtInRegistryHolder(),
                OritechFabricContent.FRAMED_ITEM_PIPE_BLOCK.builtInRegistryHolder(),
                OritechFabricContent.FRAMED_ITEM_PIPE_CONNECTION_BLOCK.builtInRegistryHolder(),
                OritechFabricContent.TRANSPARENT_ITEM_PIPE_BLOCK.builtInRegistryHolder(),
                OritechFabricContent.TRANSPARENT_ITEM_PIPE_CONNECTION_BLOCK.builtInRegistryHolder(),
                OritechFabricContent.ITEM_PIPE_DUCT_BLOCK.builtInRegistryHolder(),
                OritechFabricContent.FLUID_PIPE_BLOCK.builtInRegistryHolder(),
                OritechFabricContent.FLUID_PIPE_CONNECTION_BLOCK.builtInRegistryHolder(),
                OritechFabricContent.FLUID_PIPE_DUCT_BLOCK.builtInRegistryHolder()
        );
        return new Tool(List.of(Tool.Rule.minesAndDrops(mineablePipes, 25.0f)), 1.0f, 1, true);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide() && clientUseHandler != null) {
            return clientUseHandler.use(level, player, hand);
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        var level = context.getLevel();
        var clickedPos = context.getClickedPos();
        var clickedState = level.getBlockState(clickedPos);
        var clickedBlock = clickedState.getBlock();

        PipeWrenchable wrenchable = findWrenchable(clickedBlock);
        boolean neighborUse = false;
        var targetPos = clickedPos;
        var targetState = clickedState;

        if (wrenchable == null) {
            targetPos = clickedPos.relative(context.getClickedFace());
            targetState = level.getBlockState(targetPos);
            wrenchable = findWrenchable(targetState.getBlock());
            neighborUse = wrenchable != null;
        }
        if (wrenchable == null) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer)) return InteractionResult.PASS;

        ItemStack stack = context.getItemInHand();
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;

        InteractionResult result;
        if (neighborUse) {
            result = wrenchable.onWrenchUseNeighbor(targetState, clickedState, level,
                    targetPos, clickedPos, context.getClickedFace(), player, context.getHand());
        } else {
            result = wrenchable.onWrenchUse(targetState, level, targetPos, player, context.getHand());
        }

        if (result == InteractionResult.SUCCESS) {
            player.getCooldowns().addCooldown(stack, ACTION_COOLDOWN);
            level.playSound(null, player.blockPosition(), OritechFabricContent.WRENCH_TURN_SOUND,
                    SoundSource.PLAYERS, 1.0f, 1.0f);
        }
        return result;
    }

    private static PipeWrenchable findWrenchable(Block block) {
        return block instanceof PipeWrenchable wrenchable ? wrenchable : null;
    }
}
