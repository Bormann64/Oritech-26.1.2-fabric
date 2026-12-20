package rearth.oritech.fabric;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;

import java.util.function.Consumer;

/**
 * Fabric-side equivalent of the original ColorCartridgeItem for blocks exposing
 * the shared paint color property. Connected multiblock/addon propagation is
 * deliberately kept separate until those controller systems are ported.
 */
public final class FabricColorCartridgeItem extends Item {
    private final FabricPaintableBlock.ColorVariant variant;

    public FabricColorCartridgeItem(Properties properties, FabricPaintableBlock.ColorVariant variant) {
        super(properties);
        this.variant = variant;
    }

    public FabricPaintableBlock.ColorVariant variant() {
        return variant;
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            Item.TooltipContext context,
            TooltipDisplay display,
            Consumer<Component> tooltip,
            TooltipFlag tooltipFlag) {
        tooltip.accept(Component.translatable("tooltip.oritech.paint.1")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.accept(Component.translatable("tooltip.oritech.paint.2")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, display, tooltip, tooltipFlag);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        var state = level.getBlockState(pos);

        if (!state.hasProperty(FabricPaintableBlock.COLOR)
                || state.getValue(FabricPaintableBlock.COLOR) == variant) {
            return InteractionResult.PASS;
        }

        // Match vanilla prediction: the client predicts success; the server owns mutation/consumption.
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        level.setBlockAndUpdate(pos, state.setValue(FabricPaintableBlock.COLOR, variant));

        ItemStack stack = context.getItemInHand();
        stack.shrink(1);
        if (context.getPlayer() != null) {
            context.getPlayer().setItemInHand(context.getHand(), stack);
        }

        level.playSound(null, pos, SoundEvents.AXOLOTL_SPLASH, SoundSource.PLAYERS, 1.0f, 0.6f);
        if (level instanceof ServerLevel serverLevel) {
            var random = level.getRandom();
            var at = pos.getCenter().add(
                    random.nextFloat() * 0.1,
                    random.nextFloat() * 0.1,
                    random.nextFloat() * 0.1);
            serverLevel.sendParticles(
                    ParticleTypes.GUST,
                    at.x, at.y, at.z,
                    1,
                    random.nextFloat(), random.nextFloat(), random.nextFloat(),
                    0.15f);
        }

        return InteractionResult.SUCCESS;
    }
}
