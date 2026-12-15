package net.ofatech.supernaturalbloodlines.core.raceform;

import static net.ofatech.supernaturalbloodlines.core.raceform.Faces.NO_OVERLAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.appearance.FurColours;
import net.ofatech.supernaturalbloodlines.core.appearance.WitchFlare;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import org.junit.jupiter.api.Test;

/**
 * Owner rule 2026-12-14: a pure witch (no vampire or werewolf side) flares on witch powers, by her own choice a violet glowing iris with her own sclera (the default) or
 * all-white eyes (iris and sclera), at the pure vampire's glow strength. Tribrids keep their hybrid flare; hunters get nothing.
 */
class WitchFlareTest {
    // Steve's face: iris at x 2 and 5 (row 4 of the face), sclera at x 1 and 6
    private static final int IRIS = 12 * 64 + 10;
    private static final int SCLERA = 12 * 64 + 9;

    @Test
    void aPureWitchIsTheWitchKindTribridsAndHuntersAreNot() {
        assertEquals(EyeLight.Kind.WITCH, EyeLight.kind(false, false, false, Species.WITCH));
        assertEquals(EyeLight.Kind.WITCH, EyeLight.kind(false, false, false, Species.SIPHONER));
        assertEquals(EyeLight.Kind.HYBRID, EyeLight.kind(true, false, false, Species.TRIBRID), "a tribrid keeps its hybrid flare");
        assertEquals(EyeLight.Kind.NONE, EyeLight.kind(false, false, false, Species.TRIBRID), "a tribrid is never a pure witch");
        assertEquals(EyeLight.Kind.VAMPIRE, EyeLight.kind(false, false, true, Species.HERETIC), "a heretic flares as the vampire it is");
        assertEquals(EyeLight.Kind.WOLF, EyeLight.kind(false, true, false, Species.WITCH), "a witch with a wolf side is no pure witch");
        assertEquals(EyeLight.Kind.NONE, EyeLight.kind(false, false, false, Species.HUNTER_OF_THE_FIVE), "hunters: no change");
        assertEquals(EyeLight.Kind.NONE, EyeLight.kind(false, false, false, Species.NONE));
    }

    @Test
    void aWitchGlowsOnlyWhileFlaring() {
        assertTrue(EyeLight.now(EyeLight.Kind.WITCH, -1, -1, false, false, false, true).glow());
        assertFalse(EyeLight.now(EyeLight.Kind.WITCH, -1, -1, false, false, false, false).glow());
    }

    @Test
    void violetIrisIsTheDefaultAndAnUnknownNumberReadsAsIt() {
        assertEquals(WitchFlare.VIOLET, WitchFlare.DEFAULT);
        assertEquals(WitchFlare.WHITE, WitchFlare.of(WitchFlare.WHITE.ordinal()));
        assertEquals(WitchFlare.VIOLET, WitchFlare.of(-1));
        assertEquals(WitchFlare.VIOLET, WitchFlare.of(99));
    }

    private static int[] paint(WitchFlare f) {
        FaceMap map = FaceMap.of(Faces.STEVE, NO_OVERLAY);
        return VampireEyes.paint(Faces.STEVE, NO_OVERLAY, map, f.style(), false, f.iris(), VampireEyes.NO_RANK, VampireEyes.Layer.VAMPIRE_GLOW,
                VampireEyes.NO_RANK, VampireEyes.NO_RANK, f.sclera());
    }

    private static float brightness(int argb) {
        return FurColours.toHsb(argb & 0xFFFFFF)[2];
    }

    @Test
    void violetIsAVioletGlowingIrisOnTheWitchsOwnSclera() {
        int[] m = paint(WitchFlare.VIOLET);
        float[] hsb = FurColours.toHsb(m[IRIS] & 0xFFFFFF);
        assertTrue(hsb[0] > 0.70f && hsb[0] < 0.82f, "violet hue, got " + hsb[0]);
        assertTrue(hsb[1] > 0.8f, "vivid");
        assertEquals(VampireEyes.glowColour(0xFF000000 | WitchFlare.VIOLET.iris()), m[IRIS], "the pure vampire's glow colour");
        assertEquals(0, m[SCLERA], "the sclera is left to the skin");
    }

    @Test
    void whiteEyesAreIrisAndScleraBothWhiteAtTheVampireGlowStrength() {
        int[] m = paint(WitchFlare.WHITE);
        assertEquals(m[IRIS], m[SCLERA], "one white over the whole eye");
        assertEquals(m[IRIS] & 0xFF, m[IRIS] >> 16 & 0xFF, "white, no hue");
        assertEquals(VampireEyes.GLOW_MAX_BRIGHTNESS, brightness(m[IRIS]), 0.01f, "a step below the rank glow, as a pure vampire's");
    }
}
