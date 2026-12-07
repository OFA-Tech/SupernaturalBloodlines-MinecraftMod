package net.ofatech.supernaturalbloodlines.parts.artifacts;

import java.util.List;

/** Where a worn ring sits on the arm and which baked model draws it (art/items/RING_RENDER.md). No game classes, so a test can read every row. */
public final class RingPose {
    /** The three rings that have worn models; the Moon Ring's exists only when Werewolves is loaded, its models ship anyway. */
    public static final List<String> RINGS = List.of("sun_ring", "moon_ring", "resurrection_ring");
    /** Arm-local y of the ring centre in 1/16 blocks: the band is the lowest pixel of the arm (the arm cube ends at y = 10). */
    public static final float Y = 9.5f;
    /** How far the inner face of the band is from the arm skin in the models (curio.py: T0), and the half depth of the arm cube. */
    private static final float BAND_GAP = 0.3f;
    private static final float HALF_DEPTH = 2f;
    /** Chest armor is the arm cube grown by 1 px on every side; with armor on, the band's inner face sits this far from the skin. */
    public static final float ARMOR_CLEARANCE = 1.15f;

    /** Which of the slot's stacks is drawn on a hand: none (hidden), the real one, or the cosmetic one. */
    public enum Show { NONE, REAL, COSMETIC }

    private RingPose() {
    }

    /** Arm-local x of the ring centre in 1/16 blocks: the middle of the arm cube, which is 4 px wide (classic) or 3 px (slim). */
    public static float offsetX(boolean slim, boolean left) {
        float mid = slim ? 0.5f : 1.0f;
        return left ? mid : -mid;
    }

    /** Model path under {@code models/}, without {@code .json}. */
    public static String modelFile(String ring, boolean slim, boolean left) {
        return "curio/" + ring + (slim ? "_slim" : "") + (left ? "_left" : "");
    }

    /** Ring slot index 0 is the right arm, 1 the left, 2 the right again and so on; a single ring goes on the right. */
    public static boolean left(int slotIndex) {
        return (slotIndex & 1) == 1;
    }

    /** The first ring slot of a hand. */
    public static int firstIndex(boolean left) {
        return left ? 1 : 0;
    }

    /** Of the ring slots that hold a drawable ring, the lowest one on that hand, or -1 when the hand has none (two rings on a hand are not stacked). */
    public static int drawnIndex(List<Integer> filled, boolean left) {
        int best = -1;
        for (int index : filled) {
            if (left(index) == left && (best < 0 || index < best)) {
                best = index;
            }
        }
        return best;
    }

    /**
     * The "show or hide accessory" toggle. Curios hides only the real ring and always draws a cosmetic one; Accessories' toggle hides both
     * ({@code toggleHidesCosmetic}). A cosmetic ring, when there is one, is what is drawn.
     */
    public static Show show(boolean cosmeticEmpty, boolean toggleOn, boolean toggleHidesCosmetic) {
        if (!cosmeticEmpty) {
            return toggleOn || !toggleHidesCosmetic ? Show.COSMETIC : Show.NONE;
        }
        return toggleOn ? Show.REAL : Show.NONE;
    }

    /** Stretch of the model across the arm (x) so the band clears the chest armor shell; 1 without armor. */
    public static float scaleX(boolean slim, boolean armored) {
        return armored ? (halfWidth(slim) + ARMOR_CLEARANCE) / (halfWidth(slim) + BAND_GAP) : 1f;
    }

    /** Stretch of the model front to back (z) for the same reason. */
    public static float scaleZ(boolean armored) {
        return armored ? (HALF_DEPTH + ARMOR_CLEARANCE) / (HALF_DEPTH + BAND_GAP) : 1f;
    }

    /** The limits of {@link #fit}: a bone with a silly size does not give a hair-thin or a hoop-sized ring. */
    public static final float MIN_FIT = 0.4f;
    public static final float MAX_FIT = 8f;

    /**
     * Stretch of the classic worn model across (or front to back of) a creature's arm that is {@code sizePx} thick there, so the band keeps the same gap from
     * its skin; {@code armored} lifts it clear of a chest armor shell as on the player. No size known (0, NaN, negative) is the model as it is.
     */
    public static float fit(float sizePx, boolean armored) {
        if (!(sizePx > 0f)) {
            return 1f;
        }
        float scale = (sizePx / 2f + (armored ? ARMOR_CLEARANCE : BAND_GAP)) / (HALF_DEPTH + BAND_GAP);
        return Math.max(MIN_FIT, Math.min(MAX_FIT, scale));
    }

    private static float halfWidth(boolean slim) {
        return slim ? 1.5f : 2f;
    }
}
