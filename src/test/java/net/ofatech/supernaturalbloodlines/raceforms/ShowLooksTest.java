package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.appearance.*;
import net.ofatech.supernaturalbloodlines.core.raceform.*;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.GeometryModels;
import org.junit.jupiter.api.Test;

class ShowLooksTest {
    @Test
    void mergedOniShareAllShapesButDefaultToASingleHorn() {
        for (String race : List.of("tensura:wicked_oni", "tensura_kumodesu:wrath_oni")) {
            var line = SlotOffer.treePieces(List.of(race + "|ogre"), (id, family) -> List.of(), List.of());
            assertTrue(line.containsAll(ShowLooks.show("ogre", Slot.HORNS)));
            assertFalse(SlotOffer.open(Slot.WINGS, line, List.of()));
            assertTrue(ShowLooks.defaults(race, race.startsWith("tensura:") ? Form.HUMAN : Form.TRUE).contains("oni_single"));
        }
    }
    @Test
    void onlyResetFormGetsNewChoices() {
        var old = LookChoices.EMPTY.with(Form.TRUE, Slot.HORNS, ShowLooks.choice("horn_single"));
        var next = ShowLooks.reset(old, "tensurahorizons:storm_dragon", Form.HUMAN);
        assertEquals(old.of(Form.TRUE), next.of(Form.TRUE));
        assertEquals(List.of("gold_eyes"), SlotOffer.chosenIn(next.of(Form.HUMAN), Slot.EYES));
        assertEquals(List.of("storm_lines"), SlotOffer.chosenIn(next.of(Form.HUMAN), Slot.MARKS));
        assertTrue(ShowLooks.reset(old, "tensura:divine_dragon", Form.TRUE).isEmpty());
    }

    @Test
    void oneOfEachSilhouetteAndTwoWings() {
        Geometry body = GeometryModels.load("models", "storm_drake");
        assertTrue(body.boneNames().size() <= 30 && body.heightBlocks() <= 2);
        for (Slot slot : List.of(Slot.HORNS, Slot.WINGS, Slot.SPINES, Slot.EYES, Slot.TAIL)) {
            var group = ShowLooks.DRAKE.get(slot);
            assertTrue(group.size() >= 3);
            for (String piece : group) {
                var choices = FormChoices.EMPTY.with(slot, ShowLooks.choice(piece));
                var visible = body.boneNames().stream().filter(b -> ShowLooks.visible(b, choices)).filter(b -> group.stream().anyMatch(b::startsWith)).toList();
                assertEquals(slot == Slot.WINGS ? 2 : 1, visible.size(), piece);
                assertTrue(visible.stream().allMatch(b -> b.startsWith(piece)));
            }
        }
        assertTrue(BoneMotion.of("strike", new BoneMotion.Inputs(0, 0, 0, 0, 0, true), .5f).rx() > .5f);
    }

    /** The tree the server reads for a Lizardman with the race merge on: Dragonoid is merged into the Dragonewt and True Dragonoid is added as its evolution. */
    private static final List<String> MERGED_LIZARDMAN_TREE = List.of("tensura:lizardman|lizardman", "tensura:dragonewt|evolved", "tensura:true_dragonewt|evolved", "mysticism:true_dragonoid|dragonkin");
    private static final List<String> UNMERGED_LIZARDMAN_TREE = List.of("tensura:lizardman|lizardman", "tensura:dragonewt|evolved", "tensura:true_dragonewt|evolved");

    @Test
    void milimsPiecesComeFromTheDragonoidRacesAndReachTheLizardmanLineOnlyThroughTheMerge() {
        for (String race : List.of("mysticism:dragonoid", "mysticism:true_dragonoid")) {
            assertEquals(ShowLooks.show("milim"), ShowLooks.pieces(race), race);
        }
        assertEquals(ShowLooks.show("gabiru"), ShowLooks.pieces("tensura:dragonewt"), "the Dragonewt has Gabiru's pieces, none of Milim's");
        var merged = SlotOffer.treePieces(MERGED_LIZARDMAN_TREE, (id, family) -> List.of(), List.of());
        assertTrue(merged.containsAll(ShowLooks.show("milim")), "the merge puts True Dragonoid in a Lizardman's tree");
        assertEquals(List.of("milim_horn_facet", "milim_horn_spire", "milim_horn_blade", "gabiru_horns", "gabiru_horns_long", "gabiru_horns_curved"), SlotOffer.variants(Slot.HORNS, merged, List.of()));
        assertEquals(List.of("milim_wing_violet_bat", "milim_wing_violet_arch", "milim_wing_violet_fold", "gabiru_wings", "gabiru_wings_small", "gabiru_wings_swept"), SlotOffer.variants(Slot.WINGS, merged, List.of()));
        assertTrue(SlotOffer.variants(Slot.EYES, merged, List.of()).containsAll(List.of("milim_eyes_slit", "milim_eyes_blue", "milim_eyes_pale")));
        var unmerged = SlotOffer.treePieces(UNMERGED_LIZARDMAN_TREE, (id, family) -> List.of(), List.of());
        assertTrue(unmerged.stream().noneMatch(ShowLooks.show("milim")::contains), "with the race merge off, or Mysticism absent, Gabiru's line is not offered Milim's pieces");
        assertEquals(List.of("milim_horn_facet", "milim_wing_violet_bat", "milim_eyes_slit"), ShowLooks.defaults("mysticism:true_dragonoid", Form.TRUE));
        assertEquals(List.of("milim_eyes_blue"), ShowLooks.defaults("mysticism:dragonoid", Form.HUMAN), "the concealed form is blue eyes only");
        assertEquals(List.of("gabiru_horns_long", "gabiru_wings"), ShowLooks.defaults("tensura:dragonewt", Form.HUMAN), "Gabiru's canon look on the Dragonewt's one form, for new Dragonewts and a Reset only");
        assertEquals(List.of(), ShowLooks.defaults("tensura:lizardman", Form.TRUE), "nobody else's look changes");
    }

    @Test
    void theDrakeIsOfferedToAnyRaceWhoseTreeReachesATrueDragon() {
        assertTrue(ShowLooks.dragonTree("tensurahorizons:storm_dragon", List.of()));
        var lower = SlotOffer.treePieces(List.of("tensurahorizons:elder_dragon|dragon", "tensurahorizons:storm_dragon|dragon"), (id, family) -> List.of(), List.of());
        assertTrue(lower.contains("storm_drake"));
        assertTrue(ShowLooks.dragonTree("tensurahorizons:elder_dragon", lower), "a lesser race with a true dragon ahead of it");
        assertFalse(ShowLooks.dragonTree("tensura:lizardman", SlotOffer.treePieces(UNMERGED_LIZARDMAN_TREE, (id, family) -> List.of(), List.of())));
        assertFalse(ShowLooks.dragonTree("tensura:divine_dragon", List.of()), "Divine Dragon is not counted as a True Dragon until the owner says so");
    }

    @Test
    void theDrakeIsDrawnOnlyForTheDragonFamily() {
        assertTrue(ShowLooks.drakeFamily("dragon"));
        for (String other : List.of("ogre", "slime", "lizardman", "dragonkin", "")) {
            assertFalse(ShowLooks.drakeFamily(other), other + " keeps its own look even with a drake choice saved");
        }
    }

    @Test
    void theDragonEyeStylesAreOnlyTheOnesThatLookDifferent() {
        var styles = ShowLooks.DRAKE.get(Slot.EYES);
        assertEquals(List.of("ember_full", "ember_slit", "ember_iris_dark", "ember_white_iris"), styles);
        Geometry body = GeometryModels.load("models", "storm_drake");
        assertTrue(body.boneNames().stream().filter(b -> b.startsWith("ember_")).allMatch(styles::contains), "no unreachable eye bone is left in the model");
        assertTrue(body.boneNames().contains("held"), "the sword is held in the right forelimb's claw");
    }

    @Test
    void veldorasMarksAreTwoThinZigzagsUnderEachEyeAndStayOffTheMouth() {
        int[] lines = FaceMask.paint("storm_lines", FaceMap.STEVE, false);
        int[] short1 = FaceMask.paint("storm_short", FaceMap.STEVE, false);
        int[] wide = FaceMask.paint("storm_wide", FaceMap.STEVE, false);
        java.util.function.Function<int[], java.util.Set<String>> lit = m -> {
            var out = new java.util.TreeSet<String>();
            for (int y = 8; y < 16; y++) {
                for (int x = 8; x < 16; x++) {
                    if (m[y * 64 + x] != 0) {
                        out.add((x - 8) + "," + (y - 8));
                    }
                }
            }
            return out;
        };
        assertEquals(java.util.Set.of("0,5", "2,5", "5,5", "7,5", "1,6", "6,6"), lit.apply(lines), "two lines a pixel apart under each eye, stepping in on the second row, off the mouth's columns");
        assertEquals(java.util.Set.of("2,5", "5,5", "1,6", "6,6"), lit.apply(short1), "one line each, two rows");
        assertEquals(java.util.Set.of("0,5", "2,5", "5,5", "7,5", "1,6", "6,6", "0,7", "7,7"), lit.apply(wide), "the outer line goes on down to the chin, the inner one stops at the mouth row: no checker");
        assertTrue(lit.apply(wide).containsAll(lit.apply(lines)) && lit.apply(wide).size() > lit.apply(lines).size(), "wide runs on down to the chin");
        for (int[] m : List.of(lines, short1, wide)) {
            for (int x = 3; x <= 4; x++) {
                assertEquals(0, m[(8 + 6) * 64 + 8 + x], "the mouth's pixels stay clear");
            }
            for (int x = 0; x < 8; x++) {
                assertEquals(0, m[(8 + 4) * 64 + 8 + x], "nothing on the eyes' own row");
            }
        }
    }

    @Test
    void milimsSlitPupilShowsOnAOnePixelIrisSkinToo() {
        int row = (8 + 4) * 64;
        int[] steve = FaceMask.paint("milim_eyes_slit", FaceMap.STEVE, false);
        assertEquals(0xffa6d4f8, steve[row + 9], "the sclera pixel is pale blue");
        assertEquals(0xff1c2a44, steve[row + 10], "the iris pixel is the dark slit");
        var filled = FaceMap.STEVE.fitted(net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.AUTO.with(net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.IRIS_WIDTH, 2));
        int[] wide = FaceMask.paint("milim_eyes_slit", filled, false);
        assertEquals(0xff1c2a44, wide[row + 10], "an iris that fills the eye keeps the slit in the inner pixel");
        assertEquals(0xffa6d4f8, wide[row + 9]);
    }
    @Test
    void milimsTrueFormDropsTheUnconfirmedTailAndScalesAndKeepsAnythingChosenInTheOtherForm() {
        var old = LookChoices.EMPTY.with(Form.HUMAN, Slot.HORNS, ShowLooks.choice("horns_small"));
        var next = ShowLooks.reset(old, "mysticism:dragonoid", Form.TRUE);
        assertEquals(old.of(Form.HUMAN), next.of(Form.HUMAN));
        assertEquals(List.of("milim_wing_violet_bat"), SlotOffer.chosenIn(next.of(Form.TRUE), Slot.WINGS));
        assertEquals(List.of(), SlotOffer.chosenIn(next.of(Form.TRUE), Slot.TAIL));
        assertEquals(List.of(), SlotOffer.chosenIn(next.of(Form.TRUE), Slot.SKIN));
        assertEquals(List.of("milim_eyes_blue"), SlotOffer.chosenIn(ShowLooks.reset(old, "mysticism:dragonoid", Form.HUMAN).of(Form.HUMAN), Slot.EYES));
    }

    @Test
    void milimsEyesAndTheOgreEyesFollowTheirConfirmedColours() {
        int row = (8 + 4) * 64;
        int[] blue = FaceMask.paint("milim_eyes_blue", FaceMap.STEVE, false);
        assertEquals(0xff3c78d8, blue[row + 10]);
        assertEquals(0xfff7f4f0, blue[row + 9], "white sclera");
        assertEquals(0xffcfe9ff, FaceMask.paint("milim_eyes_pale", FaceMap.STEVE, false)[row + 10], "pale eyes");
        for (String piece : List.of("violet_eyes", "rose_eyes", "crimson_eyes")) {
            assertEquals(0xfff7f0ed, FaceMask.paint(piece, FaceMap.STEVE, false)[row + 9], piece + " has a white sclera: only the iris is coloured");
        }
        assertEquals(0xffa36bde, FaceMask.paint("violet_eyes", FaceMap.STEVE, false)[row + 10]);
    }

    @Test
    void independentChannelsAndUnpaintedIvory() {
        assertEquals(0xff123456, ShowLooks.paint(0xff19243b, 0x123456, 0, 0));
        assertEquals(0xff987654, ShowLooks.paint(0xff86a8c7, 0, 0x987654, 0));
        assertEquals(0xff000001, ShowLooks.paint(0xff467bb2, 0, 0, 1));
        assertEquals(0xffeaddbd, ShowLooks.paint(0xffeaddbd, 0, 0, 0));
    }

    @Test
    void luminousEyesAreCrimsonOnHerRightAndSkyBlueOnHerLeftAndTheTreeOfAVampireIsOfferedThem() {
        int row = (8 + 4) * 64;
        int[] eyes = FaceMask.paint("luminous_eyes", FaceMap.STEVE, false);
        assertEquals(0xffb01230, eyes[row + 10], "the image-left eye (her right) is crimson");
        assertEquals(0xff8ccbf0, eyes[row + 13], "the image-right eye (her left) is sky blue");
        assertEquals(0xfff7f0ed, eyes[row + 9], "white sclera");
        assertEquals(0xff8ccbf0, FaceMask.paint("luminous_eyes_swapped", FaceMap.STEVE, false)[row + 10]);
        assertEquals(0xffb01230, FaceMask.paint("luminous_eyes_crimson", FaceMap.STEVE, false)[row + 13]);
        for (String race : List.of("tensura:vampire", "tensura:vampire_lord", "tensura:vampire_overcomer", "tensura:divine_vampire")) {
            assertEquals(List.of("luminous_eyes", "luminous_eyes_swapped", "luminous_eyes_crimson"), ShowLooks.pieces(race), race);
            assertEquals(List.of("luminous_eyes"), ShowLooks.defaults(race, Form.HUMAN), race);
            assertEquals(List.of(), ShowLooks.defaults(race, Form.TRUE), race);
        }
        assertEquals(List.of(), ShowLooks.pieces("tensura:human"), "nobody else is offered her eyes");
        var tree = SlotOffer.treePieces(List.of("tensura:vampire|vampire", "tensura:vampire_lord|vampire"), (id, family) -> List.of(), List.of());
        assertEquals(List.of("luminous_eyes", "luminous_eyes_swapped", "luminous_eyes_crimson"), SlotOffer.variants(Slot.EYES, tree, List.of()));
        assertTrue(FaceMask.oddEyes("luminous_eyes") != null && FaceMask.oddEyes("crimson_eyes") == null);
    }
}
