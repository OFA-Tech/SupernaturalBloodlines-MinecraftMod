package net.ofatech.supernaturalbloodlines.parts.hud.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.attachment.MobBloodStorage;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;

/**
 * The blood of a creature Vampirism keeps no blood for (a Tensura mob that is not a PathfinderMob), sent to the players who see it after a bite, so their fang
 * crosshair drains as Vampirism's own sync does for the rest.
 */
public record MobBloodPayload(int entity, int blood, int max) implements CustomPacketPayload {
    public static final Type<MobBloodPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "mob_blood"));
    public static final StreamCodec<ByteBuf, MobBloodPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MobBloodPayload::entity,
            ByteBufCodecs.VAR_INT, MobBloodPayload::blood,
            ByteBufCodecs.VAR_INT, MobBloodPayload::max,
            MobBloodPayload::new);

    @Override
    public Type<MobBloodPayload> type() {
        return TYPE;
    }

    public static void send(LivingEntity mob) {
        MobBloodStorage s = mob.getData(ModAttachments.MOB_BLOOD.get());
        PacketDistributor.sendToPlayersTrackingEntity(mob, new MobBloodPayload(mob.getId(), s.blood(), s.maxBlood()));
    }
}
