package net.ofatech.supernaturalbloodlines.core.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.restart.SealedState;

/** The sealed powers of a player, sent to that player only, so the hub, the map, the wheel and the slots can show the lock. An optional channel. */
public record RestartSealedPayload(SealedState state) implements CustomPacketPayload {
    public static final Type<RestartSealedPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "restart_sealed"));

    public static final StreamCodec<ByteBuf, RestartSealedPayload> STREAM_CODEC =
            ByteBufCodecs.fromCodec(SealedState.CODEC).map(RestartSealedPayload::new, RestartSealedPayload::state);

    @Override
    public Type<RestartSealedPayload> type() {
        return TYPE;
    }
}
