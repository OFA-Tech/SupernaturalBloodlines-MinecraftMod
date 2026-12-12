package net.ofatech.supernaturalbloodlines.core.appearance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a player chose for one slot. {@code pieces} empty means the race's own look, an empty list means nothing, a list means exactly those pieces. {@code tint} is a
 * {@link SlotCatalog#PALETTE} index (raw RGB for colour-only slots) or -1 for the race's own colour; {@code up} and {@code forward} are pixels, {@code size} a percent. Pure.
 */
public record SlotChoice(Optional<List<String>> pieces, int tint, int up, int forward, int size, boolean hideArmour) {
    public static final int MAX_SHIFT = 8;
    public static final int MIN_SIZE = 50;
    public static final int MAX_SIZE = 150;
    public static final SlotChoice DEFAULT = new SlotChoice(Optional.empty(), -1, 0, 0, 100, false);

    public static final Codec<SlotChoice> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().optionalFieldOf("pieces").forGetter(SlotChoice::pieces),
            Codec.INT.optionalFieldOf("tint", -1).forGetter(SlotChoice::tint),
            Codec.INT.optionalFieldOf("up", 0).forGetter(SlotChoice::up),
            Codec.INT.optionalFieldOf("forward", 0).forGetter(SlotChoice::forward),
            Codec.INT.optionalFieldOf("size", 100).forGetter(SlotChoice::size),
            Codec.BOOL.optionalFieldOf("hide_armour", false).forGetter(SlotChoice::hideArmour)).apply(i, SlotChoice::new));

    public static final StreamCodec<ByteBuf, SlotChoice> STREAM = StreamCodec.composite(
            ByteBufCodecs.optional(ByteBufCodecs.stringUtf8(32).apply(ByteBufCodecs.list(SlotCatalog.MAX_PIECES))), SlotChoice::pieces,
            ByteBufCodecs.VAR_INT, SlotChoice::tint, ByteBufCodecs.VAR_INT, SlotChoice::up, ByteBufCodecs.VAR_INT, SlotChoice::forward,
            ByteBufCodecs.VAR_INT, SlotChoice::size, ByteBufCodecs.BOOL, SlotChoice::hideArmour, SlotChoice::new);

    public SlotChoice {
        pieces = pieces.map(List::copyOf);
    }

    public boolean isDefault() {
        return equals(DEFAULT);
    }

    /** The same choice limited to what the slot offers: its pieces only (no repeats, at most {@link SlotCatalog#MAX_PIECES}), numbers in range. */
    public SlotChoice cleaned(Slot slot) {
        List<String> allowed = SlotCatalog.pieces(slot);
        return new SlotChoice(pieces.map(l -> l.stream().filter(allowed::contains).distinct().limit(SlotCatalog.MAX_PIECES).toList()),
                tint >= 0 && tint < (slot.colourOnly() ? 0x1000000 : SlotCatalog.PALETTE.size()) ? tint : -1, clamp(up, -MAX_SHIFT, MAX_SHIFT), clamp(forward, -MAX_SHIFT, MAX_SHIFT),
                clamp(size, MIN_SIZE, MAX_SIZE), hideArmour && slot.armour().isPresent());
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
