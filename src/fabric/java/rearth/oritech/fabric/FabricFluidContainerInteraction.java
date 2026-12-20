package rearth.oritech.fabric;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Transactional bucket and portable-tank interaction shared by fluid machines.
 *
 * Insert and extract targets are separate so machines such as the Refinery
 * preserve their dedicated input and output tanks.
 */
public final class FabricFluidContainerInteraction {
    private FabricFluidContainerInteraction() {
    }

    public static boolean tryFluidBlockItemInteraction(
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            List<? extends Storage<FluidVariant>> insertionTargets,
            List<? extends Storage<FluidVariant>> extractionTargets
    ) {
        if (player.getItemInHand(hand).isEmpty()) return false;

        ContainerItemContext itemContext = ContainerItemContext.ofPlayerHand(player, hand);
        Storage<FluidVariant> itemStorage = itemContext.find(FluidStorage.ITEM);
        if (itemStorage == null) return false;

        boolean serverSide = !level.isClientSide();

        // A filled bucket/tank is emptied into the machine's input storages.
        boolean moved = moveIntoAny(itemStorage, insertionTargets, serverSide);

        // An empty bucket/tank is filled from output storages if insertion above
        // was not possible. The ContainerItemContext handles replacing buckets
        // and returning the empty/full item to the player's inventory.
        if (!moved) {
            moved = moveOutOfAny(extractionTargets, itemStorage, serverSide);
        }

        if (moved && serverSide) {
            level.playSound(null, pos, SoundEvents.AXOLOTL_SPLASH,
                    SoundSource.PLAYERS, 0.8f, 1.4f);
        }

        return moved;
    }

    private static boolean moveIntoAny(
            Storage<FluidVariant> source,
            List<? extends Storage<FluidVariant>> targets,
            boolean commit
    ) {
        for (Storage<FluidVariant> target : targets) {
            if (target == null) continue;
            try (Transaction transaction = Transaction.openOuter()) {
                long moved = StorageUtil.move(source, target, variant -> true,
                        Long.MAX_VALUE, transaction);
                if (moved <= 0) continue;
                if (commit) transaction.commit();
                return true;
            }
        }
        return false;
    }

    private static boolean moveOutOfAny(
            List<? extends Storage<FluidVariant>> sources,
            Storage<FluidVariant> target,
            boolean commit
    ) {
        for (Storage<FluidVariant> source : sources) {
            if (source == null) continue;
            try (Transaction transaction = Transaction.openOuter()) {
                long moved = StorageUtil.move(source, target, variant -> true,
                        Long.MAX_VALUE, transaction);
                if (moved <= 0) continue;
                if (commit) transaction.commit();
                return true;
            }
        }
        return false;
    }
}
