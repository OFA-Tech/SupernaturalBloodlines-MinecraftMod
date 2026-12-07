package net.ofatech.supernaturalbloodlines.core.hud;

import net.ofatech.supernaturalbloodlines.core.wheel.PowerKind;

/**
 * What a slot key does to a cast, by its kind, the way Tensura's own key does: a held cast starts when the key goes down and ends when it comes up; a toggle or an
 * instant cast is one tap (started and ended at once, so a lost key-up can never leave it running). The key-up looks at what was started ({@code held}), not at the
 * kind, which may have changed meanwhile. Pure.
 */
public final class SlotCast {
    public enum Step {
        /** Nothing to do (a second key-down of a cast that is held, a key-up with nothing held). */
        NOTHING,
        /** Start it and keep it held until the key goes up. */
        HOLD,
        /** Start it and end it at once. */
        TAP,
        /** End what the key-down held. */
        END
    }

    private SlotCast() {
    }

    public static Step press(PowerKind kind, boolean alreadyHeld) {
        if (alreadyHeld) {
            return Step.NOTHING;
        }
        return kind == PowerKind.HELD ? Step.HOLD : Step.TAP;
    }

    public static Step release(boolean held) {
        return held ? Step.END : Step.NOTHING;
    }
}
