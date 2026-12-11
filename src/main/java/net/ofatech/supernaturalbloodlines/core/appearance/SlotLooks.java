package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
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
                out.add(choice.tint() >= 0 ? make.apply(n, SlotCatalog.PALETTE.get(choice.tint())) : piece);
            }
        }
        for (Slot slot : Slot.values()) {
            SlotChoice choice = offered.contains(slot) ? choices.of(slot).cleaned(slot) : SlotChoice.DEFAULT;
            List<String> chosen = choice.pieces().orElse(List.of());
            for (String n : SlotCatalog.pieces(slot).stream().filter(chosen::contains).toList()) {
                int colour = choice.tint() >= 0 ? SlotCatalog.PALETTE.get(choice.tint())
                        : raceAll.stream().filter(p -> name.apply(p).equals(n)).findFirst().map(tint).orElse(Tint.NONE);
                out.add(make.apply(n, colour));
            }
        }
        return out;
    }

    /**
     * The slots a player can change: every slot that has pieces to pick from, in Human Form for any race and in the true form when it is drawn on the player's own body
     * ({@code trueFormOnPlayer}); none when the true form is a creature or one of our bodies.
     */
    public static Set<Slot> offered(boolean humanForm, boolean trueFormOnPlayer) {
        if (!humanForm && !trueFormOnPlayer) {
            return Set.of();
        }
        Set<Slot> out = EnumSet.noneOf(Slot.class);
        for (Slot slot : Slot.values()) {
            if (!SlotCatalog.pieces(slot).isEmpty()) {
                out.add(slot);
            }
        }
        return Set.copyOf(out);
    }

    /** The tiles of a slot: the race's own look (when it has pieces there), each piece, then nothing. */
    public static List<Tile> tiles(Slot slot, List<String> raceInSlot) {
        List<Tile> out = new ArrayList<>();
        if (!raceInSlot.isEmpty()) {
            out.add(new Tile(Kind.RACE, ""));
        }
        SlotCatalog.pieces(slot).forEach(p -> out.add(new Tile(Kind.PIECE, p)));
        out.add(new Tile(Kind.NONE, ""));
        return out;
    }

    /** What picking a tile does to the current choice: the pieces change, the fit, colour and armour setting stay. */
    public static SlotChoice choiceFor(Tile tile, SlotChoice current) {
        Optional<List<String>> pieces = switch (tile.kind()) {
            case RACE -> Optional.empty();
            case PIECE -> Optional.of(List.of(tile.piece()));
            case NONE -> Optional.of(List.of());
        };
        return new SlotChoice(pieces, current.tint(), current.up(), current.forward(), current.size(), current.hideArmour());
    }
}
