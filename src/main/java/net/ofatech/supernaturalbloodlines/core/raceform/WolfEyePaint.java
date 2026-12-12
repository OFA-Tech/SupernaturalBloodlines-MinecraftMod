package net.ofatech.supernaturalbloodlines.core.raceform;

import net.ofatech.supernaturalbloodlines.core.appearance.WolfEyeColour;

/**
 * A werewolf's eye colour painted into the eye pixels of a texture. Werewolves' eye textures (the same layout as its beast and survivalist skins) hold only the
 * eye pixels, a lit tone and a darker one round it; here every pixel becomes the rank's colour, the lit tone its core and the darker tone its rim, so the shape is
 * Werewolves' and the colour is ours. Pure: ARGB ints in, ARGB ints out.
 */
public final class WolfEyePaint {
    /** A pixel at least this part of the brightest one (in percent) is the lit centre, the rest the rim. */
    private static final int LIT_PERCENT = 92;

    private WolfEyePaint() {
    }

    private static int tone(int argb) {
        return 299 * (argb >> 16 & 0xFF) + 587 * (argb >> 8 & 0xFF) + 114 * (argb & 0xFF);
    }

    /** The eye texture with each of its pixels in the colour; what has no pixel stays clear. */
    public static int[] recolour(int[] eyeTexture, WolfEyeColour.Colour colour) {
        int[] out = new int[eyeTexture.length];
        int brightest = 0;
        for (int argb : eyeTexture) {
            if (argb >>> 24 != 0) {
                brightest = Math.max(brightest, tone(argb));
            }
        }
        for (int i = 0; i < eyeTexture.length; i++) {
            int argb = eyeTexture[i];
            if (argb >>> 24 != 0) {
                out[i] = 0xFF000000 | (tone(argb) * 100 >= brightest * LIT_PERCENT ? colour.core() : colour.rim());
            }
        }
        return out;
    }
}
