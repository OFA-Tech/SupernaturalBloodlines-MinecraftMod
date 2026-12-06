package net.ofatech.supernaturalbloodlines.parts.artifacts;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/** The optional channel {@code mountain_ash} (protocol 1): where a blocked player met the barrier, so the client lets a little dark ash rise there. */
public record AshHintPayload(double x, double y, double z) implements CustomPacketPayload {
    public static final String PROTOCOL = "1";
    public static final Type<AshHintPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "ash_hint"));
    public static final StreamCodec<ByteBuf, AshHintPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, AshHintPayload::x, ByteBufCodecs.DOUBLE, AshHintPayload::y, ByteBufCodecs.DOUBLE, AshHintPayload::z, AshHintPayload::new);

    @Override
    public Type<AshHintPayload> type() {
        return TYPE;
    }
}
