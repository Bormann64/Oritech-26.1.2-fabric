package rearth.oritech.fabric;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client keepalive sent while the player is actively riding an Oritech cable. */
public record ZiplinePlayerUsePayload() implements CustomPacketPayload {
    public static final Type<ZiplinePlayerUsePayload> TYPE =
            new Type<>(OritechFabric.id("zipline_use"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ZiplinePlayerUsePayload> CODEC =
            StreamCodec.unit(new ZiplinePlayerUsePayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
