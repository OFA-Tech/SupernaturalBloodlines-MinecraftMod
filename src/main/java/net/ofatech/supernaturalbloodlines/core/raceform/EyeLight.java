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
     * {@code wolfHuman}: the player is in Werewolves' human form. There the eyes always show the rank's colour; Glowing (or an angry wolf, which the caller passes as
     * glowing) only makes them full bright, otherwise they are lit like the skin.
     */
    public static Decision decide(boolean werewolfLike, boolean glowing, boolean dark, boolean wolfHuman) {
        Source chosen = dark ? Source.DARK : Source.OWN;
        return new Decision(werewolfLike && (glowing || wolfHuman) ? Source.RANK : chosen, glowing);
    }

    /**
     * The eye number drawn: owner rule, a hybrid kind (a hybrid, an Original hybrid, a tribrid) in Werewolves' human form always has a dark sclera round its rank-coloured
     * iris; everyone else wears the style they chose. (A plain werewolf's human-form eyes are the iris alone, drawn by {@code WolfEyes}, not here.)
     */
    public static int style(int stored, boolean hybridKind, boolean wolfHuman) {
        return hybridKind && wolfHuman ? EyeStyle.IRIS_DARK.store(false) : stored;
    }
}
