package net.ofatech.supernaturalbloodlines.core.mimicry;

import net.ofatech.supernaturalbloodlines.core.raceform.Dims;

/** Where a held item is drawn on a copy that has no hand for it: in front of the body, at about half its height. {x, y, z, rot}, as a look's held spot. */
public final class HeldSpotDefault {
    private HeldSpotDefault() {
    }

    public static float[] of(Dims box) {
        return new float[] {0.0f, 0.45f * box.height(), 0.2f + 0.5f * box.width(), 0.0f};
    }
}
