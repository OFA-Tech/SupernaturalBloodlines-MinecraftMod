package net.ofatech.supernaturalbloodlines.core.raceform;

import static net.ofatech.supernaturalbloodlines.core.raceform.EyePixel.Role.IRIS;
import static net.ofatech.supernaturalbloodlines.core.raceform.EyePixel.Role.PUPIL;
import static net.ofatech.supernaturalbloodlines.core.raceform.EyePixel.Role.SCLERA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The per-pixel rule: (style, role, glowing) to (colour, bright). Only an iris pixel is ever bright, and the glow colour never reaches a white or dark sclera. */
class EyePixelTest {
    private static final int GOLD = 0xFFFFC21A;
    private static final int RING = 0xFFCC9B15;

    private static EyePixel.Paint d(EyeStyle s, EyePixel.Role r, boolean glowing) {
        return EyePixel.decide(s, r, glowing, GOLD, RING);
    }

    @Test
    void anIrisPixelGlowsInTheEyeColourWhenTheEyesGlowAndNotOtherwise() {
        for (EyeStyle s : EyeStyle.values()) {
            EyePixel.Paint on = d(s, IRIS, true);
            assertTrue(on.bright(), s + " iris glows");
            assertEquals(s == EyeStyle.WHITE_IRIS ? EyePixel.WHITE : GOLD, on.argb(), s + " iris colour");
            assertFalse(d(s, IRIS, false).bright(), s + " iris lit like the skin when not glowing");
            assertEquals(on.argb(), d(s, IRIS, false).argb(), "the colour is the same glowing or not");
        }
    }

    @Test
    void aScleraPixelIsNeverBrightWhateverTheStyleAndWhetherOrNotTheEyesGlow() {
        for (EyeStyle s : EyeStyle.values()) {
            assertFalse(d(s, SCLERA, true).bright(), s.name());
            assertFalse(d(s, SCLERA, false).bright(), s.name());
            assertEquals(d(s, SCLERA, true), d(s, SCLERA, false), s + ": the sclera does not change when the glow does");
        }
    }

    @Test
    void aWhiteScleraStaysOffWhiteAndADarkOneStaysDarkWithNoGlowColourOnThem() {
        assertEquals(new EyePixel.Paint(EyePixel.WHITE, false), d(EyeStyle.IRIS_WHITE, SCLERA, true));
        assertEquals(new EyePixel.Paint(EyePixel.DARK, false), d(EyeStyle.IRIS_DARK, SCLERA, true));
        assertEquals(0, d(EyeStyle.IRIS, SCLERA, true).argb(), "the iris style leaves the skin's own sclera");
    }

    @Test
    void aColouredScleraIsInTheEyeColourOrItsRingButNotBright() {
        for (EyeStyle s : new EyeStyle[] {EyeStyle.WHITE_IRIS, EyeStyle.FULL, EyeStyle.SLIT}) {
            assertEquals(new EyePixel.Paint(RING, false), d(s, SCLERA, true), s.name());
        }
    }

    @Test
    void theWhiteIrisStyleGlowsWhite() {
        assertEquals(new EyePixel.Paint(EyePixel.WHITE, true), d(EyeStyle.WHITE_IRIS, IRIS, true));
    }

    @Test
    void aPupilIsDarkAndNeverBright() {
        assertEquals(new EyePixel.Paint(EyePixel.DARK, false), d(EyeStyle.SLIT, PUPIL, true));
        assertEquals(new EyePixel.Paint(EyePixel.DARK, false), d(EyeStyle.SLIT, PUPIL, false));
    }
}