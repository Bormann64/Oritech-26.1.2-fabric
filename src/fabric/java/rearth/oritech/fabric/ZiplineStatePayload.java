package rearth.oritech.fabric;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server-authoritative zipline state for remote player visuals and audio. */
public record ZiplineStatePayload(int entityId, boolean active) implements CustomPacketPayload {
    public static final Type<ZiplineStatePayload> TYPE =
            new Type<>(OritechFabric.id("zipline_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ZiplineStatePayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, ZiplineStatePayload::entityId,
                    ByteBufCodecs.BOOL, ZiplineStatePayload::active,
                    ZiplineStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
