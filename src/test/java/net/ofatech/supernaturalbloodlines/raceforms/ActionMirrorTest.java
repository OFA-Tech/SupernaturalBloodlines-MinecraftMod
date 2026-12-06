package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import net.ofatech.supernaturalbloodlines.core.raceform.ActionMirror;
import org.junit.jupiter.api.Test;

/** The rules for what a hidden creature copy is told about its player's clicks, swimming and flying; the copy and the draw need a client. */
class ActionMirrorTest {
    @Test
    void aFirstSwingFires() {
        ActionMirror.SwingEdge e = new ActionMirror.SwingEdge();
        assertFalse(e.next(false, 0));
        assertTrue(e.next(true, 0));
    }

    @Test
    void framesOfTheSameSwingDoNotFireAgain() {
        ActionMirror.SwingEdge e = new ActionMirror.SwingEdge();
        assertTrue(e.next(true, 0));
        assertFalse(e.next(true, 0), "a second frame in the same tick");
        assertFalse(e.next(true, 1));
        assertFalse(e.next(true, 3));
    }

    @Test
    void holdingTheButtonRestartsTheSwingAndFiresAgain() {
        ActionMirror.SwingEdge e = new ActionMirror.SwingEdge();
        assertTrue(e.next(true, 0));
        assertFalse(e.next(true, 3));
        assertTrue(e.next(true, 0), "swing time went back to the start while still swinging (breaking a block)");
    }

    @Test
    void aSwingThatEndedAndStartedAgainFires() {
        ActionMirror.SwingEdge e = new ActionMirror.SwingEdge();
        assertTrue(e.next(true, 0));
        assertFalse(e.next(false, 0));
        assertTrue(e.next(true, 0));
    }

    @Test
    void aSwingAlreadyUnderWayWhenFirstSeenFires() {
        assertTrue(new ActionMirror.SwingEdge().next(true, 2), "a player who comes into range mid swing");
    }

    @Test
    void aCreatureLooksAggressiveWhileSwingingOrUsingAnItem() {
        assertTrue(ActionMirror.aggressive(true, false));
        assertTrue(ActionMirror.aggressive(false, true));
        assertFalse(ActionMirror.aggressive(false, false));
    }

    @Test
    void aPlayerFliesWhenGlidingOrFlyingAndOffTheGround() {
        assertTrue(ActionMirror.flying(true, false, false));
        assertTrue(ActionMirror.flying(false, true, false));
        assertFalse(ActionMirror.flying(true, false, true), "a creative flier standing on the ground walks");
        assertFalse(ActionMirror.flying(false, false, false), "a jump or a fall is not flight");
    }

    @Test
    void theAddedFieldsAreListedOnceEach() {
        assertEquals(ActionMirror.FIELDS.size(), new HashSet<>(ActionMirror.FIELDS).size());
        assertTrue(ActionMirror.FIELDS.containsAll(java.util.List.of("swing", "swimAmount", "aggressive", "flying")));
    }
}
