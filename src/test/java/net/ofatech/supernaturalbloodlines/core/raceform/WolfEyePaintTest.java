package net.ofatech.supernaturalbloodlines.core.raceform;

import static net.ofatech.supernaturalbloodlines.core.raceform.Faces.NO_OVERLAY;
import static org.junit.jupiter.api.Assertions.assertEquals;

import net.ofatech.supernaturalbloodlines.core.appearance.WolfEyeColour;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank;
import org.junit.jupiter.api.Test;

class WolfEyePaintTest {
    private static int[] texture(int... pixels) {
        int[] t = new int[128 * 64];
        for (int i = 0; i < pixels.length; i += 3) {
            t[pixels[i + 1] * 128 + pixels[i]] = pixels[i + 2];
        }
        return t;
    }

    @Test
    void theLitPixelsTakeTheCoreAndTheDarkerOnesTheRim() {
        // Werewolves' large gold eye: bright pixels and darker ones round them
        int[] eye = texture(7, 8, 0xFFEADB84, 6, 8, 0xFFD1A75D, 7, 9, 0xFFD1A75D);
        WolfEyeColour.Colour c = WolfEyeColour.of(Rank.TRUE_ALPHA, false);
        int[] out = WolfEyePaint.recolour(eye, c);
        assertEquals(0xFF000000 | c.core(), out[8 * 128 + 7]);
        assertEquals(0xFF000000 | c.rim(), out[8 * 128 + 6]);
        assertEquals(0xFF000000 | c.rim(), out[9 * 128 + 7]);
    }

    @Test
    void anEyeOfOneToneIsAllCore() {
        int[] out = WolfEyePaint.recolour(texture(7, 8, 0xFFC75555, 11, 8, 0xFFC75555), WolfEyeColour.of(Rank.BETA, false));
        assertEquals(0xFF000000 | WolfEyeColour.GOLD, out[8 * 128 + 7]);
        assertEquals(0xFF000000 | WolfEyeColour.GOLD, out[8 * 128 + 11]);
    }

    @Test
    void whatWasClearStaysClearAndNothingIsAdded() {
        int[] eye = texture(7, 8, 0xFFEADB84);
        int[] out = WolfEyePaint.recolour(eye, WolfEyeColour.of(Rank.ALPHA, false));
        int lit = 0;
        for (int px : out) {
            lit += px != 0 ? 1 : 0;
        }
        assertEquals(1, lit);
        assertEquals(0, WolfEyePaint.recolour(new int[128 * 64], WolfEyeColour.of(Rank.ALPHA, false))[0]);
    }

    @Test
    void onTheSkinOnlyTheIrisIsPaintedAndTheWhiteIsLeftAlone() {
        FaceMap steve = FaceMap.of(Faces.STEVE, NO_OVERLAY);
        int[] mask = FaceMask.glowEyes(steve, false, 0xFF1E1E);
        // Steve's eyes: row 4 (y 12), white at x 1 and 6, iris at x 2 and 5 (head front starts at x 8)
        assertEquals(0, mask[12 * 64 + 9], "the white does not glow and is not tinted");
        assertEquals(0xFF000000 | 0xFF1E1E, mask[12 * 64 + 10]);
        assertEquals(0xFF000000 | 0xFF1E1E, mask[12 * 64 + 13]);
        assertEquals(0, mask[12 * 64 + 14]);
        int lit = 0;
        for (int px : mask) {
            lit += px != 0 ? 1 : 0;
        }
        assertEquals(2, lit);
    }

    @Test
    void theRimOfAWolfEyeAndItsCoreAreSeparateParts() {
        int[] eye = texture(7, 8, 0xFFEADB84, 6, 8, 0xFFD1A75D, 7, 9, 0xFFD1A75D);
        WolfEyeColour.Colour c = WolfEyeColour.of(Rank.TRUE_ALPHA, false);
        int[] core = WolfEyePaint.recolour(eye, c, WolfEyePaint.Part.CORE);
        int[] rim = WolfEyePaint.recolour(eye, c, WolfEyePaint.Part.RIM);
        assertEquals(0xFF000000 | c.core(), core[8 * 128 + 7]);
        assertEquals(0, core[8 * 128 + 6], "no rim pixel in the glowing part");
        assertEquals(0xFF000000 | c.rim(), rim[8 * 128 + 6]);
        assertEquals(0, rim[8 * 128 + 7], "no core pixel in the lit-like-the-fur part");
    }

    @Test
    void aOnePixelEyeIsJustTheCore() {
        FaceMap m = FaceMap.of(Faces.of("HHHHHHHH", "HHHHHHHH", "........", "........", "..d..d..", "........", "...mm...", "........"), NO_OVERLAY);
        int[] mask = FaceMask.glowEyes(m, false, 0xFF1E1E);
        assertEquals(0xFF000000 | 0xFF1E1E, mask[12 * 64 + 10]);
        assertEquals(0xFF000000 | 0xFF1E1E, mask[12 * 64 + 13]);
        int lit = 0;
        for (int px : mask) {
            lit += px != 0 ? 1 : 0;
        }
        assertEquals(2, lit);
    }

    @Test
    void underTheHatTheMaskIsInTheHatsPlace() {
        FaceMap steve = FaceMap.of(Faces.STEVE, NO_OVERLAY);
        int[] mask = FaceMask.glowEyes(steve, true, 0xFF1E1E);
        assertEquals(0xFF000000 | 0xFF1E1E, mask[12 * 64 + 42]);
        assertEquals(0, mask[12 * 64 + 10]);
    }
}
