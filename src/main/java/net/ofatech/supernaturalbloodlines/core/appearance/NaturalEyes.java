package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMask;

/**
 * The Natural eye tile (owner rule #1925, 2026-12-14) and the Glow (flare) box (owner 2026-12-18). Natural is the skin's own eyes with the iris and sclera of the palette
 * rows; it replaces the types that were only colours on those eyes: Round eyes (the group led by {@code crimson_eyes}, Diablo's eyes aside) and Coloured iris
 * ({@code gold_eyes}). The Glow box is the flare's look (#1883) worn always, on whatever tile is worn: it is kept in the Eyes choice as the {@link #FLARE} piece, which
 * paints nothing and is never a tile. The old Supernatural tile ({@link #SUPERNATURAL}) reads as Natural with the box on, in its colours. A look that wears an old type
 * reads as Natural in that type's colours ({@link #migrate}, run wherever a look is read), so nobody's look changes (#1869). Pure.
 */
public final class NaturalEyes {
    public static final String NATURAL = "natural_eyes";
    /** The old Supernatural tile (#1925), removed 2026-12-18: only read, to migrate it. */
    public static final String SUPERNATURAL = "supernatural_eyes";
    /** The Glow (flare) box, ticked: the last piece of the Eyes choice. */
    public static final String FLARE = "eye_flare";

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

    /** Whether the piece is one of the old types Natural replaces (the old Supernatural tile included). */
    public static boolean replaced(String piece) {
        return REPLACED.contains(piece) || SUPERNATURAL.equals(piece);
    }

    /**
     * The Eyes choice with its first old type made Natural (any other old type dropped, the other pieces kept in their places), the type's iris and sclera as Custom
     * colours unless the player chose a Custom or the skin's colour: a palette index never coloured an eye piece. A sclera the type does not paint is the skin's.
     * The old Supernatural tile becomes Natural with the Glow box on, its colours kept as they were.
     */
    public static SlotChoice migrate(SlotChoice c) {
        List<String> pieces = c.pieces().orElse(List.of());
        String old = pieces.stream().filter(NaturalEyes::replaced).findFirst().orElse(null);
        if (old == null) {
            return c;
        }
        boolean flare = pieces.contains(SUPERNATURAL) || pieces.contains(FLARE);
        List<String> now = new ArrayList<>();
        for (String p : pieces) {
            String q = replaced(p) ? NATURAL : p;
            if (!now.contains(q) && !q.equals(FLARE)) {
                now.add(q);
            }
        }
        if (flare) {
            now.add(FLARE);
        }
        if (old.equals(SUPERNATURAL)) {
            return new SlotChoice(Optional.of(now), c.tint(), c.up(), c.forward(), c.size(), c.hideArmour(), c.sclera());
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

    /** The Eyes tiles: Natural first (offered to everyone with the slot), then the other pieces without the old types and the Glow box's marker. */
    public static List<String> offer(List<String> offered) {
        List<String> out = new ArrayList<>(List.of(NATURAL));
        offered.stream().filter(p -> !replaced(p) && !FLARE.equals(p) && !out.contains(p)).forEach(out::add);
        return out;
    }

    /** Whether the Glow (flare) box is ticked in this Eyes choice. */
    public static boolean flare(SlotChoice c) {
        return c.pieces().map(l -> l.contains(FLARE)).orElse(false);
    }

    /** The choice without the Glow box: the tile and the calm picks it shows. */
    public static SlotChoice calm(SlotChoice c) {
        if (!flare(c)) {
            return c;
        }
        return new SlotChoice(c.pieces().map(l -> l.stream().filter(p -> !FLARE.equals(p)).toList()), c.tint(), c.up(), c.forward(), c.size(), c.hideArmour(), c.sclera());
    }

    /**
     * The choice with the Glow box ticked ({@code on}) or not, the tile and the calm picks kept. {@code racePieces} stands in for the race's own look (no list), which a
     * marker cannot be added to: the race's own eye pieces, written out.
     */
    public static SlotChoice withFlare(SlotChoice c, boolean on, List<String> racePieces) {
        SlotChoice calm = calm(c);
        if (!on) {
            return calm;
        }
        List<String> pieces = new ArrayList<>(calm.pieces().orElse(racePieces));
        pieces.add(FLARE);
        return new SlotChoice(Optional.of(pieces), calm.tint(), calm.up(), calm.forward(), calm.size(), calm.hideArmour(), calm.sclera());
    }

    /** A hybrid kind's dark sclera, as its swatch shows it. */
    public static final int HYBRID_SCLERA = 0x0A0A0A;

    /**
     * The Iris and Sclera swatches shown as chosen while the Glow (flare) box is ticked (owner 2026-12-18): the flare's colours. A werewolf-like's iris is the Rank
     * swatch, a hybrid kind's sclera its dark one ({@code ownEyes}: its own eyes' default, else a dark Custom), a witch's the Witch flare's colours; a pure vampire's
     * flare is its own pick, unchanged. Display only: the calm picks stay saved and show again when the box is unticked.
     */
    public static SlotChoice flareSwatches(net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.Kind kind, SlotChoice calm, boolean ownEyes, WitchFlare witch) {
        return switch (kind) {
            case WOLF -> calm.withTint(SlotChoice.RANK);
            case HYBRID -> calm.withTint(SlotChoice.RANK).withSclera(ownEyes ? -1 : SlotChoice.custom(HYBRID_SCLERA));
            case WITCH -> {
                SlotChoice s = calm.withTint(SlotChoice.custom(witch.iris()));
                yield witch.sclera() >= 0 ? s.withSclera(SlotChoice.custom(witch.sclera())) : s;
            }
            default -> calm;
        };
    }

    /** Whether the eyes show the flare's look: flaring, or the Glow box ticked. */
    public static boolean out(SlotChoice c, boolean flare) {
        return flare || flare(c);
    }
}
