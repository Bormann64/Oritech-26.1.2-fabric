package rearth.oritech.fabric;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

/** Tooltip equivalent of the original SmartSplitterBlock TooltipProvider. */
public final class SmartSplitterBlockItem extends BlockItem {
    public SmartSplitterBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            Item.TooltipContext context,
            TooltipDisplay display,
            Consumer<Component> tooltip,
            TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, display, tooltip, tooltipFlag);
        tooltip.accept(Component.translatable("tooltip.oritech.smart_splitter")
                .withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.oritech.smart_splitter.configure")
                .withStyle(ChatFormatting.GRAY));
    }
}
