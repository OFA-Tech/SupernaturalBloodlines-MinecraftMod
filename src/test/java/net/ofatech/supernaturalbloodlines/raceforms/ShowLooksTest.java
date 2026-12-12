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
    void independentChannelsAndUnpaintedIvory() {
        assertEquals(0xff123456, ShowLooks.paint(0xff19243b, 0x123456, 0, 0));
        assertEquals(0xff987654, ShowLooks.paint(0xff86a8c7, 0, 0x987654, 0));
        assertEquals(0xff000001, ShowLooks.paint(0xff467bb2, 0, 0, 1));
        assertEquals(0xffeaddbd, ShowLooks.paint(0xffeaddbd, 0, 0, 0));
    }
}
