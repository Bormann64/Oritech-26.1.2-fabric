package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Server-authoritative visual for one item transaction travelling through a
 * transparent Item Pipe. The path is compressed to corners before transport.
 */
public record ItemPipeTransferVisualPayload(
        BlockPos sourcePipe,
        ItemStack rendered,
        List<BlockPos> path,
        int pathLength
) implements CustomPacketPayload {
    public static final Type<ItemPipeTransferVisualPayload> TYPE =
            new Type<>(OritechFabric.id("pipe_items"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ItemPipeTransferVisualPayload> CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, ItemPipeTransferVisualPayload::sourcePipe,
                    ItemStack.STREAM_CODEC, ItemPipeTransferVisualPayload::rendered,
                    BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(256)), ItemPipeTransferVisualPayload::path,
                    ByteBufCodecs.VAR_INT, ItemPipeTransferVisualPayload::pathLength,
                    ItemPipeTransferVisualPayload::new);

    public ItemPipeTransferVisualPayload {
        sourcePipe = sourcePipe.immutable();
        rendered = rendered.copy();
        path = path.stream().map(BlockPos::immutable).toList();
        if (path.isEmpty() || path.size() > 256) {
            throw new IllegalArgumentException("Item Pipe visual path must contain 1..256 positions");
        }
        if (pathLength < 1 || pathLength > 4096) {
            throw new IllegalArgumentException("Invalid Item Pipe visual path length: " + pathLength);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
