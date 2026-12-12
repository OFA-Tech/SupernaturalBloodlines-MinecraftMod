package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.appearance.LookChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMap;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMask;
import org.junit.jupiter.api.Test;

/** Batch 4D: the skeleton's, Dagruel's and Treyni's face marks land on the fitted features, and each race gets only its own canon pieces. */
class Batch4dFaceTest {
    private static int at(int[] mask, int x, int y) {
        return mask[(8 + y) * 64 + 8 + x];
    }

    private static boolean lit(int[] mask, int x, int y) {
        return at(mask, x, y) >>> 24 != 0;
    }

    @Test
    void theSocketsHollowTheEyesAndKeepABoneBridgeBetweenThem() {
        int[] m = FaceMask.paint("skeleton_sockets", FaceMap.STEVE, false);
        for (int x : new int[] {1, 2, 5, 6}) {
            assertTrue(lit(m, x, 3) && lit(m, x, 4), "socket column " + x);
        }
        assertTrue(!lit(m, 3, 3) && !lit(m, 4, 4), "the bridge between the sockets stays the skin's");
        int[] lights = FaceMask.paint("wight_lights", FaceMap.STEVE, false);
        assertEquals(0xFF7FE8FF, at(lights, 2, 4), "a cyan light in the socket");
    }

    @Test
    void theTeethSitOnTheFittedMouthAndMoveWithIt() {
        FaceMap low = FaceMap.STEVE.fitted(new FaceFit(0, 0, 0, 0, 0, 1, -2, 0, 0, 0, 0));
        int[] steve = FaceMask.paint("skeleton_teeth", FaceMap.STEVE, false);
        int[] moved = FaceMask.paint("skeleton_teeth", low, false);
        assertTrue(lit(steve, 3, 6) && lit(steve, 4, 6), "teeth over Steve's mouth");
        assertTrue(!lit(steve, 3, 5), "none above it");
        assertTrue(lit(moved, 1, 7) && lit(moved, 2, 7), "a mouth one row lower and two pixels left carries the teeth with it");
        assertEquals(0, at(moved, 5, 6) >>> 24, "nothing left on the old row");
    }

    @Test
    void theNoseSitsBetweenTheEyesAndDagruelsStrokesRunDownAndOutward() {
        int[] nose = FaceMask.paint("skeleton_nose", FaceMap.STEVE, false);
        assertTrue(lit(nose, 3, 5) && lit(nose, 4, 5), "the cavity under the eyes' row");
        int[] strokes = FaceMask.paint("dagruel_strokes", FaceMap.STEVE, false);
        assertTrue(lit(strokes, 3, 3) && lit(strokes, 3, 2), "a stroke down the forehead's middle");
        assertTrue(lit(strokes, 1, 6) && lit(strokes, 0, 7), "a stroke under the left eye, bending outward");
        assertTrue(lit(strokes, 6, 6) && lit(strokes, 7, 7), "and under the right");
        assertTrue(lit(strokes, 1, 5) && lit(strokes, 6, 5), "a dark lower eyelid");
        int[] leaf = FaceMask.paint("treyni_leaf", FaceMap.STEVE, false);
        assertTrue(lit(leaf, 1, 5) && lit(leaf, 0, 6) && lit(leaf, 6, 5) && lit(leaf, 7, 6), "one short tapered stroke under each outer corner");
        int[] eyes = FaceMask.paint("treyni_eyes", FaceMap.STEVE, false);
        assertEquals(0xFF8FCFE6, at(eyes, 2, 4));
        assertEquals(0xFFF1F4F2, at(eyes, 1, 4), "a white sclera");
    }

    @Test
    void eachRaceGetsOnlyItsCanonPiecesAndNothingForTheDwarf() {
        for (String race : List.of("tensura:elf", "tensura:divine_elf", "tensurahorizons:ascendant_elf")) {
            assertEquals(List.of("elf_ears", "elf_ears_swept", "elf_ears_long"), ShowLooks.pieces(race), race);
        }
        assertEquals(List.of("merfolk_fin", "merfolk_fin_swept", "merfolk_fin_low"), ShowLooks.pieces("tensura:merfolk"));
        assertTrue(ShowLooks.pieces("tensura:dwarf").isEmpty(), "the dwarf's confirmed rows are body proportions only");
        assertTrue(ShowLooks.pieces("tensura:giant").contains("dagruel_strokes") && ShowLooks.pieces("tensura:giant").contains("dagruel_bands"));
        for (String race : List.of("tensura:wight", "tensura:wight_king", "tensura:spirit_skeleton", "tensura:divine_skeleton")) {
            var pieces = ShowLooks.pieces(race);
            assertTrue(pieces.containsAll(List.of("skeleton_sockets", "wight_lights", "adalmann_flames", "skeleton_teeth", "skeleton_nose", "skeleton_ribs")), race);
            assertTrue(pieces.stream().noneMatch(p -> p.contains("horn") || p.contains("hair")), "no horns or hair on a skeleton");
        }
        assertTrue(ShowLooks.pieces("stextras:dryad").containsAll(List.of("treyni_eyes", "treyni_leaf", "treyni_vines", "treyni_motes")));
        var skeleton = ShowLooks.reset(LookChoices.EMPTY, "tensura:wight_king", Form.HUMAN).of(Form.HUMAN);
        assertEquals(List.of("skeleton_sockets"), skeleton.of(Slot.EYES).pieces().orElseThrow(), "the default is the dark sockets: the cyan lights are a combat option");
    }

    @Test
    void theGiantHasNoCharacterDefaultsAndTheDryadStartsWithItsVines() {
        var giant = ShowLooks.reset(LookChoices.EMPTY, "tensura:giant", Form.HUMAN).of(Form.HUMAN);
        assertTrue(giant.of(Slot.MARKS).pieces().isEmpty() && giant.of(Slot.SKIN).pieces().isEmpty(), "Dagruel's marks and bands are options, not every giant's default");
        var dryad = ShowLooks.reset(LookChoices.EMPTY, "tensurahorizons:dryad", Form.HUMAN).of(Form.HUMAN);
        assertEquals(java.util.Optional.of(List.of("treyni_vines")), dryad.of(Slot.AURA).pieces());
        assertTrue(dryad.of(Slot.EYES).pieces().isEmpty() && dryad.of(Slot.MARKS).pieces().isEmpty(), "Treyni's eyes and leaf are options");
    }

    @Test
    void dagruelsForeheadStrokeIsThreePixelsAndTheLidsAreLighterThanTheStrokes() {
        int[] m = FaceMask.paint("dagruel_strokes", FaceMap.STEVE, false);
        assertTrue(lit(m, 3, 3) && lit(m, 3, 2) && lit(m, 3, 1), "a forehead stroke of three pixels");
        assertTrue((at(m, 3, 3) & 0xFF) < (at(m, 3, 1) & 0xFF), "dark at the top of the stroke... lighter at its tip");
        assertTrue((at(m, 1, 5) & 0xFF) > (at(m, 1, 6) & 0xFF), "the lid outline is lighter than the cheek stroke under it");
    }

    @Test
    void theSocketLightsGlowAndTheOlderMarksStillDo() {
        assertTrue(net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.FACE_GLOW.containsAll(List.of("wight_lights", "adalmann_flames", "wolf_eyes", "kakugan")));
        assertTrue(!net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.FACE_GLOW.contains("skeleton_sockets"), "the hollow sockets do not glow");
        assertTrue(net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.FACE_GLOW_OWN_COLOUR.containsAll(List.of("wight_lights", "adalmann_flames")));
    }}
