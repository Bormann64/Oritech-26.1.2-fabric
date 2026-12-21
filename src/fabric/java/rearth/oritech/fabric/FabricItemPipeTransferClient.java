package rearth.oritech.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Applies server transfer visuals to the client-side transparent pipe interface. */
public final class FabricItemPipeTransferClient {
    private FabricItemPipeTransferClient() {
    }

    public static void receive(ItemPipeTransferVisualPayload payload) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return;

        BlockEntity blockEntity = client.level.getBlockEntity(payload.sourcePipe());
        if (!(blockEntity instanceof ItemPipeBlockEntity pipe)) return;
        if (!client.level.getBlockState(payload.sourcePipe())
                .is(OritechFabricContent.TRANSPARENT_ITEM_PIPE_CONNECTION_BLOCK)) return;

        // The client clock is local, matching the original Oritech packet receiver.
        pipe.addActiveTransfer(payload.rendered(), payload.path(), payload.pathLength());
    }
}
