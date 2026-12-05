package net.ofatech.supernaturalbloodlines.core.mimicry;

import net.ofatech.supernaturalbloodlines.core.raceform.Dims;

/** The box a form gives the player: the creature's own, a baby at half size, kept inside limits that never break movement. */
public final class FormBox {
    public static final float MIN = 0.25f;
    public static final float MAX_WIDTH = 3.0f;
    public static final float MAX_HEIGHT = 4.0f;

    private FormBox() {
    }

    public static Dims of(float width, float height, float eye, boolean baby) {
        float k = baby ? 0.5f : 1.0f;
        float w = Math.min(Math.max(width * k, MIN), MAX_WIDTH);
        float h = Math.min(Math.max(height * k, MIN), MAX_HEIGHT);
        float e = Math.min(Math.max(eye * k, 0.1f), Math.max(0.1f, h - 0.05f));
        return new Dims(w, h, e);
    }
}
