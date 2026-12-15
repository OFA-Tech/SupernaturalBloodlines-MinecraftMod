package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.List;

/**
 * The box of a body of ours as it is drawn (what you see is what you hit, #1815). Width: the body's side-to-side span (wings and arms count) or its length
 * without the head, neck and tail, whichever is more; a Minecraft box is a square that never turns, so the head and tail reach past it front and back, as the
 * drake's snout and tail do (#1831). Height: the top of the highest cube. Eyes: the middle of the {@code eyes} bone, else of the {@code head} bone, else the
 * vanilla share of the height. Pure.
 */
public final class DrawnDims {
    /** Bones that may reach past the box front and back: what sticks out of a body's length. */
    static final List<String> REACHING = List.of("neck", "head", "jaw", "tail", "horn", "snout", "stinger", "crest", "ant", "strike", "howl", "ear", "goat", "stalk");
    /** A player's eyes are at 0.9 of their height (1.62 of 1.8); a body with no head bone keeps that share. */
    static final float EYE_SHARE = 0.9f;

    private DrawnDims() {
    }

    static boolean reaching(String bone) {
        return REACHING.stream().anyMatch(bone::contains);
    }

    /** The box of {@code g} drawn at {@code lookScale} (the race's own size of the body), in blocks. */
    public static Dims of(Geometry g, float lookScale) {
        float k = g.scale() * lookScale / 16f;
        float[] all = g.bounds();
        float[] core = coreBounds(g);
        float width = Math.max(all[1] - all[0], core[5] - core[4]) * k;
        float height = (24f - all[2]) * k;
        float[] eyes = g.boneNames().contains("eyes") ? g.bounds(n -> true, "eyes"::equals) : g.bounds(n -> true, "head"::equals);
        float eye = eyes[2] <= eyes[3] ? (24f - (eyes[2] + eyes[3]) / 2f) * k : height * EYE_SHARE;
        return new Dims(width, height, Math.min(eye, height));
    }

    /** The bounds of the cubes of bones that are not under a reaching bone. */
    private static float[] coreBounds(Geometry g) {
        float[] core = g.bounds(n -> !reaching(n), n -> true);
        // a body made only of reaching bones (a wisp's tail) has no core: its span is its length
        return core[4] <= core[5] ? core : g.bounds();
    }
}
