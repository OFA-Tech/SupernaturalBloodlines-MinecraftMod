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
 * {@link SlotCatalog#PALETTE} index, a Custom colour ({@link #CUSTOM} plus RGB, owner 2026-12-13), raw RGB for colour-only slots, or -1 for the race's own colour (the
 * iris colour in Eyes, where -1 is the rank's colour for a werewolf-like); {@code sclera} (Eyes only) is a Custom colour or -1 for the type's own. Either eye channel
 * can also reveal the skin with {@link #SKIN_COLOUR}. {@code up} and
 * {@code forward} are pixels, {@code size} a percent. Pure.
 */
public record SlotChoice(Optional<List<String>> pieces, int tint, int up, int forward, int size, boolean hideArmour, int sclera) {
    public static final int MAX_SHIFT = 8;
    public static final int MIN_SIZE = 50;
    public static final int MAX_SIZE = 150;
    /** The mark of a Custom colour: {@code CUSTOM | 0xrrggbb}. */
    public static final int CUSTOM = 0x1000000;
    public static final int SKIN_COLOUR = -2;
    /** The Eyes iris value of the Rank swatch: the rank's colour while calm, without changing the selected eye tile. */
    public static final int RANK = -3;
    public static final SlotChoice DEFAULT = new SlotChoice(Optional.empty(), -1, 0, 0, 100, false, -1);

    public static final Codec<SlotChoice> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().optionalFieldOf("pieces").forGetter(SlotChoice::pieces),
            Codec.INT.optionalFieldOf("tint", -1).forGetter(SlotChoice::tint),
            Codec.INT.optionalFieldOf("up", 0).forGetter(SlotChoice::up),
            Codec.INT.optionalFieldOf("forward", 0).forGetter(SlotChoice::forward),
            Codec.INT.optionalFieldOf("size", 100).forGetter(SlotChoice::size),
            Codec.BOOL.optionalFieldOf("hide_armour", false).forGetter(SlotChoice::hideArmour),
            Codec.INT.optionalFieldOf("sclera", -1).forGetter(SlotChoice::sclera)).apply(i, SlotChoice::new));

    private static final StreamCodec<ByteBuf, Optional<List<String>>> PIECES = ByteBufCodecs.optional(ByteBufCodecs.stringUtf8(32).apply(ByteBufCodecs.list(SlotCatalog.MAX_PIECES)));

    /** Protocol 12: the sclera follows the six fields of protocol 11. */
    public static final StreamCodec<ByteBuf, SlotChoice> STREAM = StreamCodec.of((buf, c) -> {
        PIECES.encode(buf, c.pieces());
        ByteBufCodecs.VAR_INT.encode(buf, c.tint());
        ByteBufCodecs.VAR_INT.encode(buf, c.up());
        ByteBufCodecs.VAR_INT.encode(buf, c.forward());
        ByteBufCodecs.VAR_INT.encode(buf, c.size());
        ByteBufCodecs.BOOL.encode(buf, c.hideArmour());
        ByteBufCodecs.VAR_INT.encode(buf, c.sclera());
    }, buf -> new SlotChoice(PIECES.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
            ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.BOOL.decode(buf), ByteBufCodecs.VAR_INT.decode(buf)));

    public SlotChoice {
        pieces = pieces.map(List::copyOf);
    }

    /** A choice from before the sclera (its own colour). */
    public SlotChoice(Optional<List<String>> pieces, int tint, int up, int forward, int size, boolean hideArmour) {
        this(pieces, tint, up, forward, size, hideArmour, -1);
    }

    public boolean isDefault() {
        return equals(DEFAULT);
    }

    public SlotChoice withTint(int value) {
        return new SlotChoice(pieces, value, up, forward, size, hideArmour, sclera);
    }

    public SlotChoice withSclera(int value) {
        return new SlotChoice(pieces, tint, up, forward, size, hideArmour, value);
    }

    /** A Custom colour value for RGB. */
    public static int custom(int rgb) {
        return CUSTOM | rgb & 0xFFFFFF;
    }

    public static boolean isCustom(int value) {
        return (value & ~0xFFFFFF) == CUSTOM;
    }

    /** The colour (0xrrggbb) a tint or sclera value stands for: a Custom colour, or a {@code palette} index; empty for -1 or a value out of range. */
    public static Optional<Integer> colourOf(int value, List<Integer> palette) {
        if (isCustom(value)) {
            return Optional.of(value & 0xFFFFFF);
        }
        return value >= 0 && value < palette.size() ? Optional.of(palette.get(value)) : Optional.empty();
    }

    /**
     * The same choice limited to what the slot offers: its pieces only (no repeats, at most {@link SlotCatalog#MAX_PIECES}), numbers in range, a tint that is a palette
     * index, raw RGB in a colour slot or a Custom colour, and a sclera only in Eyes. This is the server's check of what a client sends, and what every look read from
     * disk or the wire goes through: an old eye type there is Natural in its colours ({@link NaturalEyes#migrate}, #1925).
     */
    public SlotChoice cleaned(Slot slot) {
        if (slot == Slot.EYES && pieces.isPresent() && pieces.get().stream().anyMatch(NaturalEyes::replaced)) {
            return NaturalEyes.migrate(this).cleaned(slot);
        }
        List<String> allowed = SlotCatalog.pieces(slot);
        boolean eyes = slot == Slot.EYES;
        boolean tintOk = tint >= 0 && tint < (slot.colourOnly() ? 0x1000000 : SlotCatalog.PALETTE.size())
                || !slot.colourOnly() && isCustom(tint) || eyes && (tint == SKIN_COLOUR || tint == RANK);
        // the Glow (flare) box is the Eyes slot's last piece (owner 2026-12-18); with it the wire's list of MAX_PIECES still fits
        boolean flare = eyes && NaturalEyes.flare(this);
        return new SlotChoice(pieces.map(l -> {
                    List<String> kept = new java.util.ArrayList<>(l.stream().filter(p -> allowed.contains(p) && !NaturalEyes.FLARE.equals(p)).distinct().limit(SlotCatalog.MAX_PIECES - (flare ? 1 : 0)).toList());
                    if (flare) {
                        kept.add(NaturalEyes.FLARE);
                    }
                    return List.copyOf(kept);
                }),
                tintOk ? tint : -1, clamp(up, -MAX_SHIFT, MAX_SHIFT), clamp(forward, -MAX_SHIFT, MAX_SHIFT),
                clamp(size, MIN_SIZE, MAX_SIZE), hideArmour && slot.armour().isPresent(), eyes && (isCustom(sclera) || sclera == SKIN_COLOUR) ? sclera : -1);
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
