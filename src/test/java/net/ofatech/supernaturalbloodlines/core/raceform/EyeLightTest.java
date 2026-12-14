package net.ofatech.supernaturalbloodlines.core.raceform;

import static net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.Source.DARK;
import static net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.Source.OWN;
import static net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.Source.RANK;
import static net.ofatech.supernaturalbloodlines.core.raceform.Faces.NO_OVERLAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class EyeLightTest {
    @Test
    void calmHybridUsesBareSkinOrTheChosenTileButFlareUsesRank() {
        var defaults = net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice.DEFAULT;
        var none = new net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice(java.util.Optional.of(java.util.List.of()), -1, 0, 0, 100, false);
        var extra = new net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice(java.util.Optional.of(java.util.List.of("extra_eyes")), -1, 0, 0, 100, false);
        assertEquals(true, EyeLight.hybridUsesGalleryEyes(none, false));
        assertEquals(true, EyeLight.hybridUsesGalleryEyes(extra, false));
        assertEquals(false, EyeLight.hybridUsesGalleryEyes(none, true));
        assertEquals(false, EyeLight.hybridUsesGalleryEyes(extra, true));
        assertEquals(false, EyeLight.hybridUsesGalleryEyes(defaults, false));
    }
    @Test
    void skippedHybridEyesNeverFallBackToStockVampireRed() {
        assertEquals(EyeLight.VampirePaint.NONE, EyeLight.vampirePaint(true, true, true));
        assertEquals(EyeLight.VampirePaint.NONE, EyeLight.vampirePaint(true, true, false));
        assertEquals(EyeLight.VampirePaint.NONE, EyeLight.vampirePaint(true, false, false));
        assertEquals(EyeLight.VampirePaint.FITTED, EyeLight.vampirePaint(true, false, true));
        assertEquals(EyeLight.VampirePaint.ORIGINAL, EyeLight.vampirePaint(false, false, false));
    }

    @Test
    void hybridFlareOverridesTheSkinSwatchesUntilCalm() {
        int skin = net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice.SKIN_COLOUR;
        assertEquals(new EyeLight.Eyes(skin, skin, false), EyeLight.now(EyeLight.Kind.HYBRID, skin, skin, false, false, false, false));
        var flare = EyeLight.now(EyeLight.Kind.HYBRID, skin, skin, false, false, false, true);
        assertEquals(new EyeLight.Eyes(-1, -1, true), flare);
        assertEquals(true, EyeLight.rankGlow(EyeLight.Kind.HYBRID, flare));
    }
    /** Owner rule (#1821): a hybrid kind's default eyes are a dark sclera round the rank iris, whatever style is stored; calm, its own picks go on top (EyeMoodTest). */
    @Test
    void aHybridKindsDefaultIsADarkScleraWhateverStyleIsStored() {
        for (int stored = 0; stored < 12; stored++) {
            assertEquals(EyeStyle.IRIS_DARK, EyeStyle.of(EyeLight.style(stored, true, true)), "eye " + stored);
            assertEquals(false, EyeStyle.dark(EyeLight.style(stored, true, true)), "the rank's own colour, not a darker one");
            assertEquals(EyeLight.style(stored, true, true), EyeLight.style(stored, true, false), "out of Werewolves' human form too");
            assertEquals(stored, EyeLight.style(stored, false, true), "a pure vampire keeps its style");
        }
        // the dark sclera round a rank iris, pixel by pixel on Steve: x 1 and 6 dark, x 2 and 5 in the rank's gold
        FaceMap map = FaceMap.of(Faces.STEVE, NO_OVERLAY);
        int[] mask = VampireEyes.paint(Faces.STEVE, NO_OVERLAY, map, EyeLight.style(2, true, true), false, 0xF0C020, VampireEyes.NO_RANK);
        assertEquals(EyePixel.DARK, mask[12 * 64 + 9]);
        assertEquals(0xFFF0C020, mask[12 * 64 + 10]);
    }

    @Test
    void inWerewolvesHumanFormTheEyesAlwaysShowTheRankAndGlowingOnlyMakesThemBright() {
        assertEquals(new EyeLight.Decision(RANK, false), EyeLight.decide(true, false, false, true));
        assertEquals(new EyeLight.Decision(RANK, true), EyeLight.decide(true, true, false, true));
        assertEquals(new EyeLight.Decision(RANK, false), EyeLight.decide(true, false, false, false), "the default is the rank's colour (the Rank swatch); a custom iris is drawn instead when calm (EyeMoodTest)");
        assertEquals(new EyeLight.Decision(DARK, false), EyeLight.decide(false, false, true, true), "a pure vampire is never a wolf");
    }

    /**
     * Owner #1883: a pure werewolf's flare or anger lights its rank iris added full bright, as a hybrid kind's does (the brighter step over a vampire's glow); calm, or a
     * vampire, it is not added. The round-3 sheet showed a pure werewolf's flared iris dull ochre: only the hybrid's draw added it.
     */
    @Test
    void aWerewolfLikesFlareAddsTheRankGlowAVampiresDoesNot() {
        for (EyeLight.Kind kind : new EyeLight.Kind[] {EyeLight.Kind.WOLF, EyeLight.Kind.HYBRID}) {
            assertEquals(true, EyeLight.rankGlow(kind, EyeLight.now(kind, 0x2FA8A0, 0xF0A0C0, false, false, false, true)), kind + " flaring");
            assertEquals(true, EyeLight.rankGlow(kind, EyeLight.now(kind, -1, -1, false, true, false, false)), kind + " angry");
            assertEquals(false, EyeLight.rankGlow(kind, EyeLight.now(kind, 0x2FA8A0, 0xF0A0C0, false, false, false, false)), kind + " calm");
        }
        assertEquals(false, EyeLight.rankGlow(EyeLight.Kind.VAMPIRE, EyeLight.now(EyeLight.Kind.VAMPIRE, 0x2FA8A0, -1, false, false, false, true)), "a vampire glows a step below");
        assertEquals(false, EyeLight.rankGlow(EyeLight.Kind.WOLF, new EyeLight.Eyes(0x2FA8A0, -1, true)), "a picked iris that glows (the Glow box) is not the rank's");
    }

    /** The face marks that colour the eyes (iris, sclera or both): a werewolf-like neither gets them offered nor drawn, its rank eyes would be painted over. */
    @Test
    void eyeColourMarksAreTheFaceMarksOfTheEyesSlot() {
        for (String colour : java.util.List.of("souka_eyes", "milim_eyes_slit", "wolf_eyes", "kakugan", "gold_eyes", "witch_eyes", "hinata_eyes", "luminous_eyes")) {
            org.junit.jupiter.api.Assertions.assertTrue(EyeLight.colourMark(colour), colour);
        }
        for (String shape : java.util.List.of("extra_eyes", "eye_stalk", "dnewt_slit", "ember_full", "tear_lines", "horns_small")) {
            org.junit.jupiter.api.Assertions.assertFalse(EyeLight.colourMark(shape), shape);
        }
    }

    @Test
    void aWerewolfLikeThatGlowsHasTheColourOfItsRankFullBright() {
        assertEquals(new EyeLight.Decision(RANK, true), EyeLight.decide(true, true, false));
        assertEquals(new EyeLight.Decision(RANK, true), EyeLight.decide(true, true, true), "the rank wins over the Eyes tab while glowing");
    }

    @Test
    void aWerewolfLikeThatDoesNotGlowStillHasTheRankColourNotBright() {
        assertEquals(new EyeLight.Decision(RANK, false), EyeLight.decide(true, false, false));
        assertEquals(new EyeLight.Decision(RANK, false), EyeLight.decide(true, false, true), "an old Dark choice is not drawn");
    }

    @Test
    void aPureVampireHasTheEyesTabColourEitherWayAndOnlyTheBrightnessChanges() {
        assertEquals(new EyeLight.Decision(OWN, true), EyeLight.decide(false, true, false));
        assertEquals(new EyeLight.Decision(OWN, false), EyeLight.decide(false, false, false));
        assertEquals(new EyeLight.Decision(DARK, true), EyeLight.decide(false, true, true));
        assertEquals(new EyeLight.Decision(DARK, false), EyeLight.decide(false, false, true));
    }

    @Test
    void glowingAndNotGlowingAreNeverTheSameDecisionForAnyKind() {
        for (boolean wolf : new boolean[] {true, false}) {
            for (boolean dark : new boolean[] {true, false}) {
                assertNotEquals(EyeLight.decide(wolf, true, dark), EyeLight.decide(wolf, false, dark), "wolf-like " + wolf + " dark " + dark);
            }
        }
    }

    private static final int[] OWNER = Faces.of("HHHHHHHH", "HHHHHHHH", "HHHHHHHH", "HHH..HHH", "........", ".wd..dw.", ".wd..dw.", "...mm...");

    @Test
    void theRankColourIsPaintedOnTheIrisPixelsOnlyAndTheWhitesAreLeftAlone() {
        FaceMap map = FaceMap.of(OWNER, NO_OVERLAY);
        int[] red = VampireEyes.paint(OWNER, null, map, 0, false, 0xFF1E1E, 0xFFC21A);
        assertEquals(0xFFFF1E1E, red[13 * 64 + 10], "the iris is the core colour");
        assertEquals(0, red[13 * 64 + 9], "True Alpha's ring does not tint the white pixel of the iris style");
        assertEquals(0, red[12 * 64 + 10], "nothing on the fringe or the brow line");
        int[] gold = VampireEyes.paint(OWNER, null, map, 0, false, 0xFFC21A, 0xFFC21A);
        assertEquals(0xFFFFC21A, gold[14 * 64 + 13]);
        assertEquals(0, gold[13 * 64 + 9], "an ordinary rank has no ring to paint");
        int[] own = VampireEyes.paint(OWNER, null, map, false, false);
        assertEquals(Faces.colour('d') | 0xFF000000, own[13 * 64 + 10], "no rank: the skin's own colour, as before");
    }
}
