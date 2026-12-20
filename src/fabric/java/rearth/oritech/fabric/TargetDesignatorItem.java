package rearth.oritech.fabric;

import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/** Pole-linking subset of Oritech's original two-click Target Designator. */
public final class TargetDesignatorItem extends Item {
    public TargetDesignatorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null) return InteractionResult.PASS;

        var level = context.getLevel();
        var player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        GlobalPos storedTarget = stack.get(OritechFabricContent.TARGET_GLOBAL_POSITION);

        if (storedTarget != null && !storedTarget.dimension().equals(level.dimension())) {
            player.sendSystemMessage(Component.translatable("message.oritech.target_designator.pole_position_invalid"));
            return InteractionResult.FAIL;
        }
        if (storedTarget != null
                && level.getBlockEntity(context.getClickedPos()) instanceof EnergyTransmissionPoleBlockEntity pole) {
            boolean linked = pole.assignNewTarget(storedTarget.pos(), player);
            if (linked) {
                stack.remove(OritechFabricContent.TARGET_GLOBAL_POSITION);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.FAIL;
        }

        if (level.getBlockState(context.getClickedPos()).isAir()) return InteractionResult.PASS;
        stack.set(OritechFabricContent.TARGET_GLOBAL_POSITION,
                GlobalPos.of(level.dimension(), context.getClickedPos()));
        player.sendSystemMessage(Component.translatable("message.oritech.target_designator.position_stored"));
        return InteractionResult.SUCCESS;
    }
}
