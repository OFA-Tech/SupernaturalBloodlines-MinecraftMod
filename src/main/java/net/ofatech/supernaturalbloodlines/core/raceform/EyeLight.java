package net.ofatech.supernaturalbloodlines.core.raceform;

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

    /** A face mark of the Eyes slot: it paints the eyes' colour, so a werewolf-like is neither offered it nor has it drawn over its rank eyes. */
    public static boolean colourMark(String piece) {
        return PieceNames.FACE.contains(piece) && net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog.slotOf(piece)
                .filter(net.ofatech.supernaturalbloodlines.core.appearance.Slot.EYES::equals).isPresent();
    }
}
