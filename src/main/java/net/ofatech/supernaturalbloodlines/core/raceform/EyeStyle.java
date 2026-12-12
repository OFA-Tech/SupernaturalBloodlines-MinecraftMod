package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * How the iris and the sclera of an eye are painted, read off Vampirism's own eye textures (eyes0 to eyes16): ten of its seventeen are a coloured inner pixel with a black
 * outer pixel ({@link #IRIS_DARK}), five are a lone coloured pixel with the skin left round it ({@link #IRIS}), one has nothing on the face front. Vampirism has no white
 * and no fully coloured eye: those styles are this mod's. The style and whether its colour is dark are kept together in the eye number ({@code style * 2 + dark}, 0 to 11);
 * a stored number from 12 up (or negative) reads as {@link #IRIS}, own colour. Pure.
 */
public enum EyeStyle {
    /** The iris pixels in the colour, the sclera left as the skin has it (a werewolf rank's ring shows on it). What eye 0 and 1 meant before there were styles. */
    IRIS,
    /** A coloured iris with a white sclera. */
    IRIS_WHITE,
    /** A coloured iris with a dark sclera (Vampirism's own look). */
    IRIS_DARK,
    /** A white iris with a coloured sclera. */
    WHITE_IRIS,
    /** The whole eye coloured. */
    FULL,
    /** The sclera coloured with a dark iris: a slit pupil on colour. */
    SLIT;

    public static final int COUNT = values().length;

    /** The style a stored eye number means. */
    public static EyeStyle of(int stored) {
        return stored < 0 || stored >= COUNT * 2 ? IRIS : values()[stored / 2];
    }

    /** Whether a stored eye number asks for the dark version of the colour. */
    public static boolean dark(int stored) {
        return stored >= 0 && stored < COUNT * 2 && stored % 2 == 1;
    }

    /** The eye number of this style in the own or the dark colour. */
    public int store(boolean dark) {
        return ordinal() * 2 + (dark ? 1 : 0);
    }

    /** A stored number as the number it reads as (a number outside 0 to 11 is the first style, own colour). */
    public static int normalise(int stored) {
        return of(stored).store(dark(stored));
    }
}
