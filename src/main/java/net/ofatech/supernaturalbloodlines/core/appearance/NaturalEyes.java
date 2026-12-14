package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMask;

/**
 * The Natural and Supernatural eye tiles (owner rule #1925, 2026-12-14). Natural is the skin's own eyes with the iris and sclera of the palette rows; it replaces the
 * types that were only colours on those eyes: Round eyes (the group led by {@code crimson_eyes}, Diablo's eyes aside) and Coloured iris ({@code gold_eyes}).
 * Supernatural is the flare's look (#1883) worn always: the rank's glowing iris on a werewolf-like (a hybrid kind's dark sclera round it), a pure vampire's own colour
 * glowing. A look that wears an old type reads as Natural in that type's colours ({@link #migrate}, run wherever a look is read), so nobody's look changes (#1869). Pure.
 */
public final class NaturalEyes {
    public static final String NATURAL = "natural_eyes";
    public static final String SUPERNATURAL = "supernatural_eyes";

    /**
     * The types Natural redraws pixel for pixel (#1869). Lined eyes ({@code gold_rim}, its lid line) and Diablo's eyes and slit (the whole eye on a face whose iris fills
     * it) are not, so they stay pieces of their own (owner 2026-12-14).
     */
    private static final Set<String> REPLACED = Stream.concat(ColourGroups.of("crimson_eyes").map(ColourGroups.Group::members).orElse(List.of()).stream()
            .filter(p -> !p.startsWith("diablo_")), Stream.of("gold_eyes")).collect(Collectors.toUnmodifiableSet());

    private NaturalEyes() {
    }

    /** Natural with the Rank swatch (owner 2026-12-14): the skin's own eyes with the rank's colour as the iris while calm. */
    public static boolean rank(SlotChoice c) {
        return c.tint() == SlotChoice.RANK && c.pieces().map(l -> l.contains(NATURAL)).orElse(false);
    }

    /** The calm iris for {@code EyeLight.now}: a Custom colour's RGB, else -1 (the kind's default: the rank's colour on a werewolf-like). */
    public static int calmIris(SlotChoice c) {
        return SlotChoice.isCustom(c.tint()) ? c.tint() & 0xFFFFFF : -1;
    }

    /** Whether Natural's Iris row offers Rank: a werewolf-like only (a werewolf, a hybrid, a tribrid, an Original kind), never a pure vampire or anyone else. */
    public static boolean rankSwatch(net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.Kind kind) {
        return kind == net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.Kind.WOLF || kind == net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.Kind.HYBRID;
    }

    /** Whether the piece is one of the old types Natural replaces. */
    public static boolean replaced(String piece) {
        return REPLACED.contains(piece);
    }

    /**
     * The Eyes choice with its first old type made Natural (any other old type dropped, the other pieces kept in their places), the type's iris and sclera as Custom
     * colours unless the player chose a Custom or the skin's colour: a palette index never coloured an eye piece. A sclera the type does not paint is the skin's.
     */
    public static SlotChoice migrate(SlotChoice c) {
        List<String> pieces = c.pieces().orElse(List.of());
        String old = pieces.stream().filter(NaturalEyes::replaced).findFirst().orElse(null);
        if (old == null) {
            return c;
        }
        List<String> now = new ArrayList<>();
        for (String p : pieces) {
            String q = replaced(p) ? NATURAL : p;
            if (!now.contains(q)) {
                now.add(q);
            }
        }
        int[] own = FaceMask.eyeColours(old);
        return new SlotChoice(Optional.of(now), kept(c.tint(), own[0]), c.up(), c.forward(), c.size(), c.hideArmour(), kept(c.sclera(), own[1]));
    }

    private static int kept(int chosen, int ownArgb) {
        if (SlotChoice.isCustom(chosen) || chosen == SlotChoice.SKIN_COLOUR) {
            return chosen;
        }
        return ownArgb >>> 24 == 0 ? SlotChoice.SKIN_COLOUR : SlotChoice.custom(ownArgb);
    }

    /** The tile a piece shows as: Natural for an old type, else itself. */
    public static String tile(String piece) {
        return replaced(piece) ? NATURAL : piece;
    }

    /** The Eyes tiles: Natural first (offered to everyone with the slot), then Supernatural for a supernatural kind, then the other pieces without the old types. */
    public static List<String> offer(List<String> offered, boolean supernaturalKind) {
        List<String> out = new ArrayList<>(List.of(NATURAL));
        if (supernaturalKind) {
            out.add(SUPERNATURAL);
        }
        offered.stream().filter(p -> !replaced(p) && !out.contains(p)).forEach(out::add);
        return out;
    }

    /** Whether the choice wears the Supernatural tile. */
    public static boolean supernatural(SlotChoice c) {
        return c.pieces().map(l -> l.contains(SUPERNATURAL)).orElse(false);
    }

    /** Whether the eyes show the flare's look: flaring, or wearing Supernatural. */
    public static boolean out(SlotChoice c, boolean flare) {
        return flare || supernatural(c);
    }
}
