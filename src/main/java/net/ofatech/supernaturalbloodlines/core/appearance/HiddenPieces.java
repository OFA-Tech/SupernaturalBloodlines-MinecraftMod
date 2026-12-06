package net.ofatech.supernaturalbloodlines.core.appearance;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** The pieces a player hides while in a human-like form. What trackers are told is exactly this set: nothing secret. */
public record HiddenPieces(Set<String> names) {
    public static final HiddenPieces NONE = new HiddenPieces(Set.of());

    public static final Codec<HiddenPieces> CODEC = Codec.STRING.listOf().xmap(l -> new HiddenPieces(PieceHide.sanitize(l)), h -> h.names().stream().sorted().toList());

    public static final StreamCodec<ByteBuf, HiddenPieces> STREAM = ByteBufCodecs.stringUtf8(32).apply(ByteBufCodecs.list(PieceHide.MAX))
            .map(l -> new HiddenPieces(PieceHide.sanitize(l)), h -> h.names().stream().sorted().toList());

    public HiddenPieces {
        names = Set.copyOf(new TreeSet<>(names));
    }

    public HiddenPieces with(String piece, boolean hide) {
        Set<String> copy = new TreeSet<>(names);
        if (hide) {
            copy.add(piece);
        } else {
            copy.remove(piece);
        }
        return new HiddenPieces(PieceHide.sanitize(copy));
    }
}
