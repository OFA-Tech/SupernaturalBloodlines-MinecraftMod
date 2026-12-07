package net.ofatech.supernaturalbloodlines.core.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.witch.WitchMagic;

/** A witch's mana, her casts and her pool's size, sent to that player only (R781). An optional channel: a client without it draws no bar. */
public record WitchManaPayload(WitchMagic state, double max) implements CustomPacketPayload {
    public static final Type<WitchManaPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "witch_mana"));

    public static final StreamCodec<ByteBuf, WitchManaPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.fromCodec(WitchMagic.CODEC), WitchManaPayload::state,
            ByteBufCodecs.DOUBLE, WitchManaPayload::max,
            WitchManaPayload::new);

    @Override
    public Type<WitchManaPayload> type() {
        return TYPE;
    }
}
