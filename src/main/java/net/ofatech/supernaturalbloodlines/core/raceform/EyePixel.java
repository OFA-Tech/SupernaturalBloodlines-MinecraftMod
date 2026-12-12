package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * What one pixel of an eye is painted and whether it is full bright, from the eye style, the role of the pixel and whether the eyes glow. Only an IRIS pixel ever
 * glows (full bright, the eyes render type, in the glow colour). A SCLERA pixel is never bright and is never tinted by the glow colour: a white sclera is off-white and
 * a dark one dark, both lit like the skin; a sclera that a style colours (white iris, full colour, slit) is in the eye colour, lit like the skin. A PUPIL pixel (the
 * slit style only, where the iris is two or more pixels) is dark and lit like the skin. A pixel with no colour (argb 0) is left to the skin. Pure.
 */
public final class EyePixel {
    public enum Role {
        IRIS, SCLERA, PUPIL
    }

    /** The colour (ARGB, 0 for none) and whether it is drawn full bright. */
    public record Paint(int argb, boolean bright) {
        static final Paint NONE = new Paint(0, false);
    }

    public static final int WHITE = 0xFFEBEBEB;
    public static final int DARK = 0xFF0A0A0A;

    private EyePixel() {
    }

    /**
     * @param main the eye colour (the skin's own, a darker version, or the werewolf rank's core), ARGB
     * @param ring the colour of a coloured sclera: {@code main}, or a True Alpha's ring
     */
    public static Paint decide(EyeStyle style, Role role, boolean glowing, int main, int ring) {
        return switch (role) {
            case PUPIL -> new Paint(DARK, false);
            case IRIS -> new Paint(style == EyeStyle.WHITE_IRIS ? WHITE : main, glowing);
            case SCLERA -> switch (style) {
                case IRIS -> Paint.NONE;
                case IRIS_WHITE -> new Paint(WHITE, false);
                case IRIS_DARK -> new Paint(DARK, false);
                case WHITE_IRIS, FULL, SLIT -> new Paint(ring, false);
            };
        };
    }
}
