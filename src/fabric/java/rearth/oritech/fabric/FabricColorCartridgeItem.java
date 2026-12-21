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

import java.util.LinkedHashSet;
import java.util.function.Consumer;

/** Fabric equivalent of the original ColorCartridgeItem for ported paintable targets/controllers. */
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
        BlockPos clickedPos = context.getClickedPos();
        var clickedState = level.getBlockState(clickedPos);

        // A used Machine Core is an interaction surface. Resolve its persisted controller offset.
        BlockPos targetPos = clickedPos;
        if (clickedState.getBlock() instanceof FabricMachineCoreBlock
                && clickedState.getValue(FabricMachineCoreBlock.USED)
                && level.getBlockEntity(clickedPos) instanceof FabricMachineCoreBlockEntity core) {
            targetPos = core.getControllerPos();
        }

        var targetState = level.getBlockState(targetPos);
        var targetEntity = level.getBlockEntity(targetPos);
        FabricColorableMachine colorableMachine =
                targetEntity instanceof FabricColorableMachine machine && machine.supportRecoloring()
                        ? machine : null;
        FabricMachineAddonController controller =
                targetEntity instanceof FabricMachineAddonController value ? value : null;

        boolean machineNeedsColor = colorableMachine != null && colorableMachine.getCurrentColor() != variant;
        boolean targetBlockNeedsColor = targetState.hasProperty(FabricPaintableBlock.COLOR)
                && targetState.getValue(FabricPaintableBlock.COLOR) != variant;

        LinkedHashSet<BlockPos> addonPositions = new LinkedHashSet<>();
        if (controller != null) {
            for (BlockPos addonPos : controller.getConnectedPaintableAddons()) {
                if (!level.hasChunkAt(addonPos)) continue;
                var addonState = level.getBlockState(addonPos);
                if (addonState.hasProperty(FabricPaintableBlock.COLOR)
                        && addonState.getValue(FabricPaintableBlock.COLOR) != variant) {
                    addonPositions.add(addonPos);
                }
            }
        }

        if (!machineNeedsColor && !targetBlockNeedsColor && addonPositions.isEmpty()) {
            return InteractionResult.PASS;
        }

        // The client predicts success; persistent mutation and item consumption are server-owned.
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (machineNeedsColor) {
            colorableMachine.assignColor(variant);
        }
        if (targetBlockNeedsColor) {
            level.setBlockAndUpdate(targetPos, targetState.setValue(FabricPaintableBlock.COLOR, variant));
        }
        for (BlockPos addonPos : addonPositions) {
            var state = level.getBlockState(addonPos);
            level.setBlockAndUpdate(addonPos, state.setValue(FabricPaintableBlock.COLOR, variant));
        }

        ItemStack stack = context.getItemInHand();
        stack.shrink(1);
        if (context.getPlayer() != null) {
            context.getPlayer().setItemInHand(context.getHand(), stack);
        }

        level.playSound(null, targetPos, SoundEvents.AXOLOTL_SPLASH, SoundSource.PLAYERS, 1.0f, 0.6f);
        if (level instanceof ServerLevel serverLevel) {
            LinkedHashSet<BlockPos> particleTargets = new LinkedHashSet<>();
            particleTargets.add(targetPos);
            if (controller != null) {
                particleTargets.addAll(controller.getConnectedPaintableAddons());
                particleTargets.addAll(controller.getConnectedCorePositions());
            }
            for (BlockPos particlePos : particleTargets) {
                if (!level.hasChunkAt(particlePos)) continue;
                var random = level.getRandom();
                var at = particlePos.getCenter().add(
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
        }

        return InteractionResult.SUCCESS;
    }
}
