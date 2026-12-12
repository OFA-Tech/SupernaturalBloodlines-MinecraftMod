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
            assertTrue(line.containsAll(ShowLooks.OGRE_HORNS));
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

    @Test
    void milimsPiecesAreOfferedAcrossTheWholeDragonoidTreeAndOnlyTheStartersGetThemByDefault() {
        for (String race : List.of("mysticism:dragonoid", "mysticism:true_dragonoid", "tensura:dragonewt", "tensura:true_dragonewt")) {
            assertEquals(ShowLooks.MILIM_TRUE, ShowLooks.pieces(race), race);
        }
        var lizardTree = SlotOffer.treePieces(List.of("tensura:lizardman|lizardman", "tensura:dragonewt|evolved"), (id, family) -> List.of(), List.of());
        assertTrue(lizardTree.containsAll(ShowLooks.MILIM_TRUE), "a Lizardman's tree reaches the Dragonewt");
        assertEquals(List.of("milim_horn_facet", "milim_horn_spire", "milim_horn_blade"), SlotOffer.variants(Slot.HORNS, lizardTree, List.of()));
        assertEquals(List.of("milim_wing_violet_bat", "milim_wing_violet_arch", "milim_wing_violet_fold"), SlotOffer.variants(Slot.WINGS, lizardTree, List.of()));
        assertTrue(SlotOffer.variants(Slot.EYES, lizardTree, List.of()).containsAll(List.of("milim_eyes_slit", "milim_eyes_blue", "milim_eyes_pale")));
        assertEquals(List.of("milim_horn_facet", "milim_wing_violet_bat", "milim_eyes_slit"), ShowLooks.defaults("mysticism:true_dragonoid", Form.TRUE));
        assertEquals(List.of("milim_eyes_blue"), ShowLooks.defaults("mysticism:dragonoid", Form.HUMAN), "the concealed form is blue eyes only");
        assertEquals(List.of(), ShowLooks.defaults("tensura:dragonewt", Form.TRUE), "nobody else's look changes");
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
        assertEquals(0xffa6d4f8, FaceMask.paint("milim_eyes_slit", FaceMap.STEVE, false)[row + 10], "pale blue iris");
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
}
