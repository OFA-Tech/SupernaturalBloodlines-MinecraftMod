package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;

/**
 * What colour a vampire-side eye is painted in and whether it is lit, from the player's kind and their Glow choice. A werewolf-like (a werewolf, a hybrid, an Original
 * hybrid, a tribrid) that chooses Glowing has the eyes of its rank (gold, red, blue, a True Alpha's ring); not glowing, and a pure vampire either way, it is the colour
 * the Eyes tab chose (the skin's own, or a darker version). A rank glow is full bright and drawn with the eyes render type; a pure vampire's glow is its colour made
 * more vivid but lit like the skin ({@link VampireEyes#glowColour}); not glowing is lit like the skin. Pure.
 */
public final class EyeLight {
    public enum Source {
        /** The skin's own eye colour. */
        OWN,
        /** The skin's own eye colour at {@link VampireEyes#DARK_PERCENT} per cent. */
        DARK,
        /** The werewolf rank's colour ({@code WolfEyeColour}). */
        RANK
    }

    public record Decision(Source source, boolean fullBright) {
    }

    private EyeLight() {
    }

    public static Decision decide(boolean werewolfLike, boolean glowing, boolean dark) {
        return decide(werewolfLike, glowing, dark, false);
    }

    /**
     * A werewolf-like's eyes always show the rank's colour (owner #1821, "always" 2026-12-13): it has no eye colour to choose. Glowing (or an angry wolf, which the
     * caller passes as glowing) only makes them full bright, otherwise they are lit like the skin. {@code wolfHuman} (in Werewolves' human form) no longer changes this.
     */
    public static Decision decide(boolean werewolfLike, boolean glowing, boolean dark, boolean wolfHuman) {
        Source chosen = dark ? Source.DARK : Source.OWN;
        return new Decision(werewolfLike ? Source.RANK : chosen, glowing);
    }

    /**
     * The eye number drawn: owner rule, a hybrid kind (a hybrid, an Original hybrid, a tribrid) always has a dark sclera round its rank-coloured iris; everyone else
     * wears the style they chose. (A plain werewolf's human-form eyes are the iris alone, drawn by {@code WolfEyes}, not here.)
     */
    public static int style(int stored, boolean hybridKind, boolean wolfHuman) {
        return hybridKind ? EyeStyle.IRIS_DARK.store(false) : stored;
    }

    /** Whose eyes: no supernatural eyes, a pure vampire, a pure werewolf, a hybrid kind (a hybrid, an Original hybrid, a tribrid), or a pure witch (owner 2026-12-14). */
    public enum Kind { NONE, VAMPIRE, WOLF, HYBRID, WITCH }

    /**
     * The kind from the player's sides: a hybrid kind first, then a wolf side, then a vampire; with none of them a witch or a siphoner is a pure witch. A tribrid or a
     * heretic is never one (their flare is their hybrid's or vampire's), nor is a hunter.
     */
    public static Kind kind(boolean hybrid, boolean wolf, boolean vampire, net.ofatech.supernaturalbloodlines.core.bloodline.Species species) {
        if (hybrid) {
            return Kind.HYBRID;
        }
        if (wolf) {
            return Kind.WOLF;
        }
        if (vampire) {
            return Kind.VAMPIRE;
        }
        return species == net.ofatech.supernaturalbloodlines.core.bloodline.Species.WITCH || species == net.ofatech.supernaturalbloodlines.core.bloodline.Species.SIPHONER
                ? Kind.WITCH : Kind.NONE;
    }

    public enum VampirePaint { FITTED, ORIGINAL, NONE }

    /** In calm human form a hybrid can use bare skin, or a tile which paints its own eyes. */
    public static boolean hybridUsesGalleryEyes(SlotChoice pick, boolean ranked) {
        if (ranked || pick.pieces().isEmpty() || net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.rank(pick)) {
            // Natural on Rank: the hybrid's own eye draw paints the rank iris
            return false;
        }
        var pieces = pick.pieces().orElseThrow();
        if (pieces.isEmpty()) {
            return !SlotChoice.isCustom(pick.tint()) && !SlotChoice.isCustom(pick.sclera());
        }
        return pieces.stream().noneMatch(piece -> FaceMask.oddEyes(piece) != null)
                || pick.tint() == SlotChoice.SKIN_COLOUR || pick.sclera() == SlotChoice.SKIN_COLOUR;
    }

    /** A painted tile owns the eyes when selected; stock vampire red is only a fallback for pure vampires. */
    public static VampirePaint vampirePaint(boolean hybrid, boolean pickedType, boolean fitted) {
        if (pickedType) {
            return VampirePaint.NONE;
        }
        if (fitted) {
            return VampirePaint.FITTED;
        }
        return hybrid ? VampirePaint.NONE : VampirePaint.ORIGINAL;
    }

    /**
     * What the eyes show now. {@code iris} and {@code sclera} are the colours to paint (0xrrggbb), or -1 for the kind's default: the rank's colour as the iris of a
     * werewolf-like (the "Rank" swatch) and the skin's own for anyone else; the dark sclera of a hybrid kind and the skin's own for anyone else.
     * A wolf's explicit {@link SlotChoice#SKIN_COLOUR} leaves the iris pixels alone.
     */
    public record Eyes(int iris, int sclera, boolean glow) {
        public boolean rankIris(Kind kind) {
            return iris == -1 && (kind == Kind.WOLF || kind == Kind.HYBRID);
        }
    }

    /**
     * Owner rules 2026-12-13 and 2026-12-18. Calm, everyone wears the iris and sclera they picked ({@code pickIris}, {@code pickSclera}, -1 for the default), unlit.
     * Angry, in a Werewolves form, flaring (a supernatural action, feeding, a fight, hunger: {@code flare}) or with the Glow (flare) box ticked ({@code glowBox}: the
     * flare worn always), the eyes show the kind's flare: they glow, a werewolf-like's iris takes the rank's colour and a hybrid kind's sclera goes dark too; a pure
     * werewolf keeps its sclera and a pure vampire its own iris. Calm again with the box off, the picks come back. No supernatural kind: no change.
     */
    public static Eyes now(Kind kind, int pickIris, int pickSclera, boolean glowBox, boolean angry, boolean transformed, boolean flare) {
        boolean out = kind != Kind.NONE && (glowBox || angry || transformed || flare);
        boolean wolfSide = kind == Kind.WOLF || kind == Kind.HYBRID;
        int iris = out && wolfSide ? -1 : pickIris;
        int sclera = out && kind == Kind.HYBRID ? -1 : pickSclera;
        return new Eyes(iris, sclera, out);
    }

    /**
     * Pure werewolf on a player head ({@code glowBox}: the Glow (flare) box or anger; {@code flaring}: the flare now). Empty leaves the eyes to the chosen piece;
     * a thumbnail always shows the tile's own design (#1930).
     */
    public static Optional<Eyes> wolfFace(SlotChoice pick, boolean glowBox, boolean flaring, boolean thumbnail) {
        if (thumbnail) {
            return Optional.empty();
        }
        boolean out = glowBox || flaring;
        if (!out && !NaturalEyes.rank(pick) && pick.pieces().filter(pieces -> !pieces.isEmpty()).isPresent()) {
            return Optional.empty();
        }
        int iris = pick.tint() == SlotChoice.SKIN_COLOUR ? SlotChoice.SKIN_COLOUR : NaturalEyes.calmIris(pick);
        int sclera = SlotChoice.isCustom(pick.sclera()) ? pick.sclera() & 0xFFFFFF : -1;
        return Optional.of(now(Kind.WOLF, iris, sclera, out, false, false, false));
    }

    /**
     * Whether the eyes get the rank glow: a werewolf-like whose iris is the rank's ({@code iris} -1) and glows (angry, transformed, flaring, or its Rank glow box) has its
     * rank colour added full bright over the eyes, the brighter step over a vampire's glow (#1821, #1883). A picked iris that glows is not the rank's.
     */
    public static boolean rankGlow(Kind kind, Eyes eyes) {
        return eyes.rankIris(kind) && eyes.glow();
    }

    /** A face mark of the Eyes slot: it paints the eyes' colour, so a werewolf-like is neither offered it nor has it drawn over its rank eyes. */
    public static boolean colourMark(String piece) {
        return PieceNames.FACE.contains(piece) && net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog.slotOf(piece)
                .filter(net.ofatech.supernaturalbloodlines.core.appearance.Slot.EYES::equals).isPresent();
    }
}
