package net.ofatech.supernaturalbloodlines.core.copied;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** What a player's held form gives right now: the ability kinds and the traits. The server decides it; the client reads it to know what to list. */
public record CopiedView(List<String> kinds, List<String> traits) {
    public static final CopiedView NONE = new CopiedView(List.of(), List.of());

    public static final Codec<CopiedView> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().lenientOptionalFieldOf("kinds", List.of()).forGetter(CopiedView::kinds),
            Codec.STRING.listOf().lenientOptionalFieldOf("traits", List.of()).forGetter(CopiedView::traits)).apply(i, CopiedView::new));

    public static final StreamCodec<ByteBuf, CopiedView> STREAM = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(8)), CopiedView::kinds,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(8)), CopiedView::traits, CopiedView::new);

    public CopiedView {
        kinds = List.copyOf(kinds);
        traits = List.copyOf(traits);
    }

    public boolean has(String kind) {
        return kinds.contains(kind);
    }

    public boolean hasTrait(String trait) {
        return traits.contains(trait);
    }
}
