package net.ofatech.supernaturalbloodlines.core.mimicry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.mimicry.BodyChoice.Choice;
import net.ofatech.supernaturalbloodlines.core.raceform.Dims;
import org.junit.jupiter.api.Test;

class BodyChoiceTest {
    private static final MimicView HELD = new MimicView(MimicKey.parse("minecraft:zombie"), Optional.of(new Dims(0.6f, 1.95f, 1.74f)), false);

    @Test
    void aHeldFormWinsOverTheRaceForm() {
        assertEquals(Choice.MIMIC, BodyChoice.decide(HELD, false, false, false));
    }

    @Test
    void noFormLeavesTheRaceFormToDecide() {
        assertEquals(Choice.RACE, BodyChoice.decide(MimicView.NONE, false, false, false));
    }

    @Test
    void anInvisiblePlayerOrAnotherModsFormIsNotDrawnOver() {
        assertEquals(Choice.NONE, BodyChoice.decide(HELD, false, true, false));
        assertEquals(Choice.NONE, BodyChoice.decide(HELD, false, false, true));
        assertEquals(Choice.NONE, BodyChoice.decide(MimicView.NONE, false, true, false), "an invisible player has no body of ours either");
    }

    @Test
    void aPossessedBodyWinsOverTheRaceForm() {
        assertEquals(Choice.POSSESSED, BodyChoice.decide(MimicView.NONE, true, false, false));
    }

    @Test
    void aMimicryFormTakenInThePossessedBodyWins() {
        assertEquals(Choice.MIMIC, BodyChoice.decide(HELD, true, false, false));
    }

    @Test
    void aPossessedBodyIsNotDrawnOverAGhostOrAnotherModsForm() {
        // Infinity Stones' SoulNet ghost is invisible and its mob draws itself
        assertEquals(Choice.NONE, BodyChoice.decide(MimicView.NONE, true, true, false));
        assertEquals(Choice.NONE, BodyChoice.decide(MimicView.NONE, true, false, true), "a Werewolves form or Vampirism's Disguise shows instead");
    }

    @Test
    void theDefaultHeldSpotFollowsTheFormsBox() {
        float[] small = HeldSpotDefault.of(new Dims(0.5f, 0.9f, 0.45f));
        float[] tall = HeldSpotDefault.of(new Dims(1.4f, 2.7f, 2.3f));
        assertTrue(small[1] < tall[1], "a taller body holds the item higher");
        assertTrue(small[2] < tall[2], "a wider body holds the item farther out");
        assertEquals(4, small.length);
    }
}
