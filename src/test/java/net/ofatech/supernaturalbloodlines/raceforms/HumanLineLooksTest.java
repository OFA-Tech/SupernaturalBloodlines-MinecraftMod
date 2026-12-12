package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.appearance.*;
import net.ofatech.supernaturalbloodlines.core.raceform.*;
import org.junit.jupiter.api.Test;

/** Batch 4E row 19: the human line. A saint keeps an ordinary human silhouette (no overhead ring); Hinata's eyes are an option of the tree that reaches a saint. */
class HumanLineLooksTest {
    @Test
    void aResetSaintLosesTheOldLooksHaloAndNothingIsSet() {
        var saint = ShowLooks.reset(LookChoices.EMPTY, "tensura:human_saint", Form.HUMAN).of(Form.HUMAN);
        assertEquals(java.util.Optional.of(List.of()), saint.of(Slot.HEAD).pieces(), "canon: no ring over a saint");
        assertTrue(SlotOffer.chosenIn(saint, Slot.EYES).isEmpty(), "Hinata's eyes are hers, an option and not the race default");
        var saved = LookChoices.EMPTY.with(Form.HUMAN, Slot.HEAD, ShowLooks.choice("halo"));
        assertEquals(List.of("halo"), SlotOffer.chosenIn(saved.of(Form.HUMAN), Slot.HEAD), "a saved halo stays until the player resets");
    }

    @Test
    void theHumanTreeIsOfferedHinatasEyesTheDivineHumanNothingNew() {
        var tree = List.of("tensura:human|human_like", "tensura:enlightened_human|human_like", "tensura:human_saint|human_like", "tensura:divine_human|human_like");
        var line = SlotOffer.treePieces(tree, (id, family) -> List.of(), List.of());
        assertTrue(SlotOffer.variants(Slot.EYES, line, List.of()).containsAll(List.of("hinata_eyes", "hinata_eyes_sharp", "hinata_eyes_calm")));
        assertTrue(ShowLooks.pieces("tensura:divine_human").isEmpty(), "no confirmed feature of the divine stage");
        assertTrue(PieceNames.FACE.contains("hinata_eyes") && PieceNames.CATCH.contains("hinata_eyes"));
    }

    @Test
    void hinatasEyesPaintTheIrisPaleVioletBlueWithADarkerUpperRim() {
        var e = FaceMap.STEVE.eyes();
        int[] mask = FaceMask.paint("hinata_eyes", FaceMap.STEVE, false);
        int x = e.irisColumns()[0];
        int iris = mask[(8 + e.row() + e.height() - 1) * 64 + 8 + x];
        assertTrue((iris & 0xff) > (iris >> 16 & 0xff) && (iris >> 16 & 0xff) > 0x80, "violet-blue: more blue than red, and pale: " + Integer.toHexString(iris));
        int lid = mask[(8 + e.row() - 1) * 64 + 8 + x];
        assertTrue(lid != 0 && (lid & 0xff) < 0x60, "a dark lid line over the eye");
        int[] calm = FaceMask.paint("hinata_eyes_calm", FaceMap.STEVE, false);
        assertEquals(0, calm[(8 + e.row() - 1) * 64 + 8 + x], "the calm eyes have no lid line");
        int[] sharp = FaceMask.paint("hinata_eyes_sharp", FaceMap.STEVE, false);
        assertTrue(java.util.Arrays.stream(sharp).filter(p -> p != 0).count() > java.util.Arrays.stream(mask).filter(p -> p != 0).count(), "the sharp lid runs past the corner");
    }
}
