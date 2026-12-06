package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.hud.ModeKeyRule.Bind;
import org.junit.jupiter.api.Test;

class ModeKeyRuleTest {
    @Test
    void theDefaultBindingIsAltAndEitherAltCounts() {
        assertTrue(ModeKeyRule.next(Bind.ALT, false, true), "right Alt is Alt too");
        assertFalse(ModeKeyRule.next(Bind.ALT, true, false), "the bound key state is not trusted for an Alt bind: Alt is");
        assertFalse(ModeKeyRule.next(Bind.ALT, false, false));
    }

    @Test
    void aRebindingMovesTheModifierAwayFromAlt() {
        assertTrue(ModeKeyRule.next(Bind.OTHER, true, false), "the player's own key");
        assertFalse(ModeKeyRule.next(Bind.OTHER, false, true), "Alt no longer changes the mode once the key is rebound");
    }

    @Test
    void anUnboundKeyFallsBackToAltSoTheModeCanStillBeChanged() {
        assertTrue(ModeKeyRule.next(Bind.UNBOUND, false, true));
        assertFalse(ModeKeyRule.next(Bind.UNBOUND, true, false));
    }

    @Test
    void thePreviousKeyIsOnlyHeldWhenTheyBoundIt() {
        assertFalse(ModeKeyRule.previous(Bind.UNBOUND, false, true), "Alt is never the previous key by itself");
        assertTrue(ModeKeyRule.previous(Bind.OTHER, true, false));
        assertFalse(ModeKeyRule.previous(Bind.OTHER, false, true));
    }

    @Test
    void shiftAndCtrlReachTheSlotKeysOnlyWhileTheModeKeyIsHeld() {
        assertTrue(ModeKeyRule.slotAllowed(false, false, false), "plain");
        assertFalse(ModeKeyRule.slotAllowed(true, false, false), "Ctrl + Z is undo, not slot 4");
        assertFalse(ModeKeyRule.slotAllowed(false, true, false), "Shift + R");
        assertTrue(ModeKeyRule.slotAllowed(false, true, true), "Alt + Shift + slot is the mode change back");
        assertTrue(ModeKeyRule.slotAllowed(true, false, true), "a player who bound the mode key to Ctrl still reaches the slot keys");
        assertFalse(ModeKeyRule.slotAllowed(true, true, false));
        assertEquals(true, ModeKeyRule.slotAllowed(false, false, true), "Alt + slot");
    }
}
