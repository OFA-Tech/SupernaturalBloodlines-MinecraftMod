package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import org.junit.jupiter.api.Test;

class ThumbFramingTest {
    @Test
    void insectTilesShowTheThoraxAndTheFullReachOfTheFeelers() {
        var seams = ThumbFraming.of(Slot.MARKS, "insect_marks");
        var feelers = ThumbFraming.of(Slot.EARS, "antennae_mantis");
        assertTrue(seams.focus() - seams.span() / 2 <= .4 && seams.focus() + seams.span() / 2 >= .8);
        assertTrue(feelers.focus() + feelers.span() / 2 >= 42 / 29f);
        assertEquals(ThumbFraming.MARKS_FRAME, ThumbFraming.of(Slot.MARKS, "tear_lines"));
    }

    @Test
    void everySlotHasAFraming() {
        for (Slot slot : Slot.values()) {
            assertTrue(ThumbFraming.of(slot) != null, slot.name());
        }
    }

    @Test
    void headSlotsShowTheHeadBackSlotsTheBackAndSkinAndAuraTheBody() {
        for (Slot s : new Slot[] {Slot.HAIR, Slot.HORNS, Slot.HEAD, Slot.EARS}) {
            assertEquals(ThumbFraming.HEAD, ThumbFraming.of(s), s.name());
        }
        for (Slot s : new Slot[] {Slot.EYES, Slot.MOUTH}) {
            assertEquals(ThumbFraming.FACE, ThumbFraming.of(s), s.name() + ": a mark a pixel high needs the face alone");
        }
        assertTrue(ThumbFraming.FACE.scale(48, 1.8f) > ThumbFraming.HEAD.scale(48, 1.8f));
        for (Slot s : new Slot[] {Slot.WINGS, Slot.TAIL, Slot.LOWER}) {
            assertEquals(ThumbFraming.BACK, ThumbFraming.of(s), s.name());
        }
        assertEquals(ThumbFraming.BODY, ThumbFraming.of(Slot.SKIN));
        assertEquals(ThumbFraming.BODY, ThumbFraming.of(Slot.AURA));
    }

    @Test
    void theHeadIsLargerThanTheBodyInTheSameTile() {
        assertTrue(ThumbFraming.HEAD.scale(48, 1.8f) > ThumbFraming.BODY.scale(48, 1.8f));
    }

    @Test
    void theFocusLandsOnTheTileCentre() {
        int scale = ThumbFraming.BODY.scale(60, 2f);
        assertEquals(100 + Math.round(0.5f * 2f * scale), ThumbFraming.BODY.footY(100, scale, 2f));
    }
}
