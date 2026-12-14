package net.ofatech.supernaturalbloodlines.core.raceform;

import static net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice.SKIN_COLOUR;
import static net.ofatech.supernaturalbloodlines.core.raceform.Faces.NO_OVERLAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class FaceMaskTest {
    private static final int BLACK = 0xFF000000;
    private static final int IRIS = 0xFFE01010;

    private static FaceMap steve() {
        return FaceMap.of(Faces.STEVE, NO_OVERLAY);
    }

    private static Map<String, Integer> lit(int[] mask) {
        Map<String, Integer> out = new TreeMap<>();
        for (int i = 0; i < mask.length; i++) {
            if (mask[i] != 0) {
                out.put(i % 64 + "," + i / 64, mask[i]);
            }
        }
        return out;
    }

    private static int at(int[] mask, int x, int y) {
        return mask[y * 64 + x];
    }

    @Test
    void theKakuganOnSteveIsTheOldPlaceholderPixelForPixel() {
        int[] mask = FaceMask.paint("kakugan", steve(), false);
        assertEquals(4, lit(mask).size(), lit(mask).toString());
        assertEquals(BLACK, at(mask, 9, 12));
        assertEquals(IRIS, at(mask, 10, 12));
        assertEquals(IRIS, at(mask, 13, 12));
        assertEquals(BLACK, at(mask, 14, 12));
    }

    @Test
    void skinColourRevealsOnlyTheSelectedEyeChannel() {
        int[] ownIris = FaceMask.recolour("kakugan", steve(), false, SKIN_COLOUR, 0xCCAABB, -1);
        assertEquals(0, at(ownIris, 10, 12));
        assertEquals(0xFFCCAABB, at(ownIris, 9, 12));

        int[] ownSclera = FaceMask.recolour("kakugan", steve(), false, 0x336699, SKIN_COLOUR, -1);
        assertEquals(0xFF336699, at(ownSclera, 10, 12));
        assertEquals(0, at(ownSclera, 9, 12));
    }

    @Test
    void theKakuganFollowsEyesThatSitLower() {
        int[] mask = FaceMask.paint("kakugan", FaceMap.of(Faces.FRINGE_LOW_EYES, NO_OVERLAY), false);
        assertEquals(4, lit(mask).size());
        assertEquals(BLACK, at(mask, 9, 13));
        assertEquals(IRIS, at(mask, 10, 13));
        assertEquals(0, at(mask, 10, 12), "nothing is left on Steve's row");
    }

    @Test
    void theKakuganOfAOnePixelEyeIsJustTheIris() {
        FaceMap m = FaceMap.of(Faces.of("HHHHHHHH", "HHHHHHHH", "........", "........", "..d..d..", "........", "...mm...", "........"), NO_OVERLAY);
        Map<String, Integer> lit = lit(FaceMask.paint("kakugan", m, false));
        assertEquals(Map.of("10,12", IRIS, "13,12", IRIS), lit);
    }

    @Test
    void whenTheOverlayCoversTheEyesTheMaskIsInTheOverlaysPlace() {
        int[] shades = Faces.of("xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xkkxxkkx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx");
        FaceMap m = FaceMap.of(Faces.STEVE, shades);
        int[] mask = FaceMask.paint("kakugan", m, m.eyesOnOverlay());
        assertEquals(BLACK, at(mask, 41, 12));
        assertEquals(IRIS, at(mask, 42, 12));
        assertEquals(IRIS, at(mask, 45, 12));
        assertEquals(BLACK, at(mask, 46, 12));
        assertEquals(0, at(mask, 9, 12), "and not on the face under it");
    }

    @Test
    void theWolfEyesLightTheEyePixelsAndAFaintGlowAboveAndBelow() {
        int[] mask = FaceMask.paint("wolf_eyes", steve(), false);
        assertEquals(0xFFC8C8C8, at(mask, 9, 12));
        assertEquals(0xFFFFFFFF, at(mask, 10, 12));
        assertEquals(0xFFFFFFFF, at(mask, 13, 12));
        assertEquals(0xFFC8C8C8, at(mask, 14, 12));
        assertEquals(0xFF303030, at(mask, 9, 11));
        assertEquals(0xFF303030, at(mask, 14, 13));
        assertEquals(12, lit(mask).size(), "four eye pixels and eight of glow, as the old placeholder");
    }

    @Test
    void noGlowIsAddedOnTheHairOfAFringeDownToTheEyes() {
        FaceMap m = FaceMap.of(Faces.of("HHHHHHHH", "HHHHHHHH", "HHHHHHHH", "HHHHHHHH", ".wb..bw.", "........", "...mm...", "........"), NO_OVERLAY);
        int[] mask = FaceMask.paint("wolf_eyes", m, false);
        assertEquals(0, at(mask, 9, 11), "row 3 is hair");
        assertEquals(0xFF303030, at(mask, 9, 13));
        assertEquals(0xFFFFFFFF, at(mask, 10, 12));
    }

    private static final Map<String, Integer> OLD_VEINS = Map.ofEntries(
            Map.entry("9,11", 0), Map.entry("8,12", 0), Map.entry("9,13", 0), Map.entry("8,14", 0),
            Map.entry("14,11", 0), Map.entry("15,12", 0), Map.entry("14,13", 0), Map.entry("15,14", 0));

    @Test
    void theVeinsOnSteveAreTheOldPlaceholderPixels() {
        Map<String, Integer> lit = lit(FaceMask.paint("ghoul_veins", steve(), false));
        assertEquals(OLD_VEINS.keySet(), lit.keySet());
        assertTrue(lit.values().stream().allMatch(v -> v == 0xAA280610), lit.toString());
    }

    @Test
    void carrionsStripesTaperOverTheCheeksAndLeaveTheMouthClear() {
        Map<String, Integer> lit = lit(FaceMask.paint("carrion_stripes", steve(), false));
        java.util.Set<String> want = new java.util.TreeSet<>();
        want.addAll(java.util.List.of("8,11", "9,11", "14,11", "15,11",
                "8,13", "9,13", "14,13", "15,13", "10,14", "13,14", "8,15", "9,15", "14,15", "15,15"));
        assertEquals(want, lit.keySet());
        assertTrue(lit.values().stream().allMatch(v -> v == 0xff140c08), lit.toString());
        assertEquals(4, lit(FaceMask.paint("carrion_stripes_thin", steve(), false)).size());
    }

    @Test
    void theVeinsFollowTheEyesAndSkipHair() {
        FaceMap m = FaceMap.of(Faces.of("HHHHHHHH", "HHHHHHHH", "HHHHHHHH", "HHHHHHHH", ".wb..bw.", "........", "...mm...", "........"), NO_OVERLAY);
        Map<String, Integer> lit = lit(FaceMask.paint("ghoul_veins", m, false));
        assertTrue(!lit.containsKey("9,11") && !lit.containsKey("14,11"), "no vein on the fringe: " + lit.keySet());
        assertTrue(lit.containsKey("8,12") && lit.containsKey("9,13") && lit.containsKey("8,14"), lit.keySet().toString());
    }

    @Test
    void eyesTwoRowsTallArePaintedTwoRowsTall() {
        FaceMap m = FaceMap.of(Faces.of("HHHHHHHH", "HHHHHHHH", "H......H", "........", ".wb..bw.", ".wb..bw.", "........", "...mm..."), NO_OVERLAY);
        int[] mask = FaceMask.paint("kakugan", m, false);
        assertEquals(8, lit(mask).size(), lit(mask).toString());
        assertEquals(IRIS, at(mask, 10, 12));
        assertEquals(IRIS, at(mask, 10, 13));
        assertEquals(BLACK, at(mask, 14, 13));
        assertEquals(0, at(mask, 10, 14));
        int[] wolf = FaceMask.paint("wolf_eyes", m, false);
        assertEquals(0xFF303030, at(wolf, 9, 14), "the faint glow is under the pair, not between its rows");
        assertEquals(0xFFFFFFFF, at(wolf, 10, 13));
        Map<String, Integer> veins = lit(FaceMask.paint("ghoul_veins", m, false));
        assertTrue(veins.containsKey("9,14") && veins.containsKey("8,15"), veins.keySet().toString());
    }

    @Test
    void aFitCanMakeOneRowEyesTwoRowsAndBack() {
        FaceMap tall = steve().fitted(new net.ofatech.supernaturalbloodlines.core.appearance.FaceFit(0, 0, 0, 0, 0, 0, 0, 0, 2));
        assertEquals(8, lit(FaceMask.paint("kakugan", tall, false)).size());
        FaceMap low = FaceMap.of(Faces.of("HHHHHHHH", "HHHHHHHH", "H......H", "........", ".wb..bw.", ".wb..bw.", "........", "...mm..."), NO_OVERLAY)
                .fitted(new net.ofatech.supernaturalbloodlines.core.appearance.FaceFit(0, 0, 0, 0, 0, 0, 0, 0, 1));
        assertEquals(4, lit(FaceMask.paint("kakugan", low, false)).size());
    }

    @Test
    void anUnknownPieceIsAnEmptyMask() {
        assertEquals(0, lit(FaceMask.paint("tusks", steve(), false)).size());
    }

    @Test
    void steveNeedsNoOffsetAnywhere() {
        FaceOffsets o = FaceOffsets.of(steve());
        assertEquals(0f, o.eyeDy());
        assertEquals(0f, o.mouthDy());
        assertEquals(0f, o.mouthHalfDx());
        assertEquals(0f, o.lift());
    }

    @Test
    void lowEyesAndAWideMouthAndHatHairMoveWhatSitsOnThem() {
        FaceMap lowEyes = FaceMap.of(Faces.FRINGE_LOW_EYES, NO_OVERLAY);
        assertEquals(1f, FaceOffsets.of(lowEyes).eyeDy());
        assertEquals(1f, FaceOffsets.of(lowEyes).mouthDy());
        FaceMap wide = FaceMap.of(Faces.of("HHHHHHHH", "HHHHHHHH", "........", "........", ".wb..bw.", "........", "..mmmm..", "........"), NO_OVERLAY);
        assertEquals(1f, FaceOffsets.of(wide).mouthHalfDx(), "a mouth two pixels wider puts the tusks one pixel further out each");
        int[] cap = Faces.of("HHHHHHHH", "HHHHHHHH", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx");
        assertEquals(0.6f, FaceOffsets.of(FaceMap.of(Faces.STEVE, cap)).lift());
    }

    @Test
    void aFallbackMapMovesNothing() {
        FaceOffsets o = FaceOffsets.of(FaceMap.STEVE);
        assertEquals(0f, o.eyeDy() + o.mouthDy() + o.mouthHalfDx() + o.lift());
    }

    @Test
    void slimArmsAreThreeWideAndWideArmsChangeNothing() {
        assertEquals(new ArmFit(1f, 0f), ArmFit.of(false, "right_arm"));
        assertEquals(new ArmFit(0.75f, 0.25f), ArmFit.of(true, "right_arm"));
        assertEquals(new ArmFit(0.75f, -0.25f), ArmFit.of(true, "left_arm"));
        assertEquals(new ArmFit(1f, 0f), ArmFit.of(true, "body"));
        assertEquals(new ArmFit(1f, 0f), ArmFit.of(true, "head"));
        assertEquals(3, ArmFit.armWidth(true));
        assertEquals(4, ArmFit.armWidth(false));
    }

    @Test
    void aSlimArmPieceLandsOnTheSlimArmsEdges() {
        // the wide right arm spans x -3..1 about its pivot and the slim one -2..1: scale then shift must map one onto the other
        ArmFit fit = ArmFit.of(true, "right_arm");
        assertEquals(-2f, -3f * fit.scaleX() + fit.shiftX(), 0.0001f);
        assertEquals(1f, 1f * fit.scaleX() + fit.shiftX(), 0.0001f);
        ArmFit left = ArmFit.of(true, "left_arm");
        assertEquals(-1f, -1f * left.scaleX() + left.shiftX(), 0.0001f);
        assertEquals(2f, 3f * left.scaleX() + left.shiftX(), 0.0001f);
    }
}
