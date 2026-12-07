package net.ofatech.supernaturalbloodlines.parts.supernatural.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Client to server: buy or unlock one node of the skill map. The id is a name only: one of ours ({@code S-VAM-4}) or a foreign node ({@code vampirism:regen#vampire});
 * the server decides everything, through our rules or through the other mod's own skill handler.
 */
public record SkillMapUnlockPayload(String nodeId) implements CustomPacketPayload {
    public static final Type<SkillMapUnlockPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "skill_map_unlock"));

    public static final StreamCodec<ByteBuf, SkillMapUnlockPayload> STREAM_CODEC =
            ByteBufCodecs.stringUtf8(96).map(SkillMapUnlockPayload::new, SkillMapUnlockPayload::nodeId);

    @Override
    public Type<SkillMapUnlockPayload> type() {
        return TYPE;
    }
}
