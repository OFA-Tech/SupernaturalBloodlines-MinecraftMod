package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.ofatech.supernaturalbloodlines.core.raceform.Tint;

/** Turns a player's slot choices into the pieces to draw, and lists what the gallery shows for a slot. Pure. */
public final class SlotLooks {
    public enum Kind { RACE, PIECE, NONE }

    /** One gallery tile; {@code piece} is only set for {@link Kind#PIECE}. */
    public record Tile(Kind kind, String piece) {
    }

    /** Pieces that are drawn over another and mean nothing without it: choosing one of them draws the one it sits on too (the doll's seams, spurs and joints need its plating). */
    public static final Map<String, String> UNDER = Map.of("doll_veins", "metal_overlay", "doll_spikes", "metal_overlay", "doll_joints", "metal_overlay");

    private SlotLooks() {
    }

    /**
     * The pieces to draw: {@code drawnToday} (what the old rule draws) with each offered slot that has a choice replaced by it. An empty choice draws nothing, a list draws
     * exactly those pieces in the race's tint for them, a colour overrides the tint, and a colour alone recolours today's pieces. Slots not offered and pieces with no slot stay.
     */
    public static <T> List<T> resolve(List<T> drawnToday, List<T> raceAll, Function<T, String> name, Function<T, Integer> tint, BiFunction<String, Integer, T> make,
            FormChoices choices, Set<Slot> offered) {
        List<T> out = new ArrayList<>();
        for (T piece : drawnToday) {
            String n = name.apply(piece);
            Optional<Slot> slot = SlotCatalog.slotOf(n).filter(offered::contains);
            SlotChoice choice = slot.map(s -> choices.of(s).cleaned(s)).orElse(SlotChoice.DEFAULT);
            if (choice.pieces().isEmpty()) {
                out.add(choice.tint() >= 0 ? make.apply(n, drawn(choice.tint(), SlotCatalog.PALETTE)) : piece);
            }
        }
        for (Slot slot : Slot.values()) {
            SlotChoice choice = offered.contains(slot) ? choices.of(slot).cleaned(slot) : SlotChoice.DEFAULT;
            List<String> picked = choice.pieces().orElse(List.of());
            Set<String> chosen = new java.util.HashSet<>(picked);
            picked.forEach(n -> chosen.add(UNDER.getOrDefault(n, n)));
            for (String n : SlotCatalog.pieces(slot).stream().filter(chosen::contains).filter(p -> !net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.VIRTUAL.contains(p)).toList()) {
                var palette = SlotCatalog.palette(n);
                int colour = SlotChoice.colourOf(choice.tint(), palette).isPresent() ? drawn(choice.tint(), palette)
                        : raceAll.stream().filter(p -> name.apply(p).equals(n)).findFirst().map(tint).orElse(Tint.NONE);
                out.add(make.apply(n, colour));
            }
        }
        return out;
    }

    /** The tint a piece is drawn in for a choice's tint value: a palette colour, or a Custom colour still marked {@link Tint#CUSTOM} (drawn on the piece's grey ramp). */
    static int drawn(int value, List<Integer> palette) {
        return SlotChoice.isCustom(value) ? value : palette.get(value);
    }

    /**
     * The tiles of a slot: the race's own look (when it has pieces there), each offered piece ({@link SlotOffer#variants}), then nothing. When the race's look is one
     * piece, the race tile is that piece's tile: it is not listed a second time (owner 2026-12-13).
     */
    public static List<Tile> tiles(List<String> raceInSlot, List<String> variants) {
        List<Tile> out = new ArrayList<>();
        if (!raceInSlot.isEmpty()) {
            out.add(new Tile(Kind.RACE, ""));
        }
        List<String> own = raceInSlot.stream().distinct().toList();
        variants.stream().filter(p -> !(own.size() == 1 && own.getFirst().equals(p))).forEach(p -> out.add(new Tile(Kind.PIECE, p)));
        out.add(new Tile(Kind.NONE, ""));
        return out;
    }

    /**
     * The tiles of a slot of a show race, whose first tile is exactly what "Reset to race default" gives: the default's piece ({@code star}), or None when the defaults leave
     * the slot empty ({@code noneIsLook}), otherwise the race's own look.
     *
     * @param drakeTrue the dragon tree's true form, whose slots keep no None tile (except the spines)
     */
    public static List<Tile> raceTiles(Slot slot, boolean drakeTrue, String star, boolean noneIsLook, List<String> raceInSlot, List<String> variants) {
        List<Tile> out = new ArrayList<>();
        if (noneIsLook) {
            out.add(new Tile(Kind.NONE, ""));
            variants.forEach(n -> out.add(new Tile(Kind.PIECE, n)));
            return out;
        }
        if (star.isEmpty()) {
            return tiles(raceInSlot, variants);
        }
        out.add(new Tile(Kind.PIECE, star));
        variants.stream().filter(n -> !n.equals(star)).forEach(n -> out.add(new Tile(Kind.PIECE, n)));
        if (slot == Slot.BODY) {
            out.add(new Tile(Kind.RACE, ""));
        } else if (!drakeTrue || slot == Slot.SPINES) {
            out.add(new Tile(Kind.NONE, ""));
        }
        return out;
    }

    /** Whether the slot's tiles hold a look the race gives (the race's own tile, a default's piece, or None after a clear): only then may the gallery say its first tile is the race's. */
    public static boolean givesLook(List<Tile> tiles, String star, boolean noneIsLook) {
        return noneIsLook || !star.isEmpty() || tiles.stream().anyMatch(t -> t.kind() == Kind.RACE);
    }

    /** What picking a tile does to the current choice: the pieces change, the fit, colour and armour setting stay. */
    public static SlotChoice choiceFor(Tile tile, SlotChoice current) {
        Optional<List<String>> pieces = switch (tile.kind()) {
            case RACE -> Optional.empty();
            case PIECE -> Optional.of(List.of(tile.piece()));
            case NONE -> Optional.of(List.of());
        };
        return new SlotChoice(pieces, current.tint(), current.up(), current.forward(), current.size(), current.hideArmour(), current.sclera());
    }
}
