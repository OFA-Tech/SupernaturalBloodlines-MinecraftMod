package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.ofatech.supernaturalbloodlines.core.hud.SlotCast.Step;
import net.ofatech.supernaturalbloodlines.core.wheel.PowerKind;
import org.junit.jupiter.api.Test;

class SlotCastTest {
    /** One slot key through a whole press: what each event does, with the held mark kept the way the server keeps it. */
    private static Step[] run(PowerKind kind) {
        Step down = SlotCast.press(kind, false);
        boolean held = down == Step.HOLD;
        Step up = SlotCast.release(held);
        return new Step[] {down, up};
    }

    @Test
    void aHeldCastStartsOnKeyDownAndEndsOnKeyUp() {
        assertEquals(Step.HOLD, run(PowerKind.HELD)[0]);
        assertEquals(Step.END, run(PowerKind.HELD)[1]);
    }

    @Test
    void aToggleIsOneTapAndKeyUpDoesNothing() {
        assertEquals(Step.TAP, run(PowerKind.TOGGLE)[0]);
        assertEquals(Step.NOTHING, run(PowerKind.TOGGLE)[1]);
    }

    @Test
    void anInstantCastIsOneTapAndKeyUpDoesNothing() {
        assertEquals(Step.TAP, run(PowerKind.INSTANT)[0]);
        assertEquals(Step.NOTHING, run(PowerKind.INSTANT)[1]);
    }

    @Test
    void anAimedCastIsATapToo() {
        assertEquals(Step.TAP, SlotCast.press(PowerKind.AIMED, false));
    }

    @Test
    void aSecondDownOfAHeldCastIsIgnored() {
        assertEquals(Step.NOTHING, SlotCast.press(PowerKind.HELD, true));
        assertEquals(Step.NOTHING, SlotCast.press(PowerKind.TOGGLE, true));
    }

    @Test
    void aKeyUpWithNothingHeldDoesNothing() {
        assertEquals(Step.NOTHING, SlotCast.release(false));
    }

    @Test
    void theKindOfAHeldCastIsKeptEvenIfItChangesBeforeKeyUp() {
        Step down = SlotCast.press(PowerKind.HELD, false);
        assertEquals(Step.HOLD, down);
        // the key-up looks at what was started, not at what the cast is now
        assertEquals(Step.END, SlotCast.release(true));
    }
}
