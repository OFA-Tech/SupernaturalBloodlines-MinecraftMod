package net.ofatech.supernaturalbloodlines.parts.artifacts;

import java.util.List;

/** Where a worn ring sits on the arm and which baked model draws it (art/items/RING_RENDER.md). No game classes, so a test can read every row. */
public final class RingPose {
    /** The three rings that have worn models; the Moon Ring's exists only when Werewolves is loaded, its models ship anyway. */
    public static final List<String> RINGS = List.of("sun_ring", "moon_ring", "resurrection_ring");
    /** Arm-local y of the ring centre in 1/16 blocks: 1.25 px up from the end of the hand (the arm cube ends at y = 10), the last finger joint. */
    public static final float Y = 8.75f;
    /** The shipped models (curio.py), in model pixels: front-to-back span of the band, its inner span (the hole), its height, the stone's height over the arm axis minus the arm half width. */
    public static final float MODEL_SPAN = 5.4f;
    public static final float MODEL_HOLE = 4.6f;
    public static final float MODEL_HEIGHT = 1.2f;
    public static final float MODEL_STONE_OUT = 1.2f;
    /** How far the ring's stone stands off the skin, and the thickness of the chest armor shell (the arm cube grown by 1 px). */
    public static final float STONE_REACH = 0.6f;
    public static final float ARMOR_SHELL = 1.0f;
    /** The size the model is drawn at: its hole is then about one finger (1.8 px) and its footprint on the hand about 2 px. */
    public static final float SCALE = 0.4f;
    /** A creature's ring grows with its arm up to this size and is never wider than this share of the arm face. */
    public static final float MAX_SCALE = 0.8f;
    public static final float MAX_FOOTPRINT = MODEL_SPAN * MAX_SCALE;
    public static final float MAX_FACE_SHARE = 0.75f;
    /** The classic player arm's thickness, which {@link #SCALE} is made for. */
    private static final float PLAYER_SIZE = 4f;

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

    /**
     * Where and how big a ring is drawn on a hand, in pixels of the arm frame: {@code scale} is the uniform size of the model, {@code out} how far its centre is
     * moved from the arm axis towards the outer face (the back of the hand), {@code z} how far from the middle front to back (negative is the front finger).
     */
    public record Placement(float scale, float out, float z) {
    }

    /** The ring of a player arm: the same small size on a classic or slim arm, the stone {@link #STONE_REACH} off the skin, or off the armor shell when chest armor is on. */
    public static Placement onPlayer(boolean slim, boolean armored) {
        float half = slim ? 1.5f : 2f;
        return place(half, half, SCALE, PLAYER_SIZE, armored);
    }

    /**
     * The ring of a creature's hand whose arm is {@code width} wide and {@code depth} deep (the classic model, so the player's ring). It grows with the thinner side
     * of the arm, never past {@link #MAX_SCALE} and never over {@link #MAX_FACE_SHARE} of the face, so it stays one small ring on one finger. No size known
     * (0, NaN, negative, infinite) is the player's ring.
     */
    public static Placement onCreature(float width, float depth, boolean armored) {
        float size = Math.min(width, depth);
        if (!(size > 0f) || !Float.isFinite(size) || !Float.isFinite(width) || !Float.isFinite(depth)) {
            return onPlayer(false, armored);
        }
        float scale = Math.min(Math.min(SCALE * size / PLAYER_SIZE, MAX_SCALE), MAX_FACE_SHARE * size / MODEL_SPAN);
        return place(width / 2f, 2f, scale, depth, armored);
    }

    private static Placement place(float halfArm, float halfModel, float scale, float depth, boolean armored) {
        float reach = STONE_REACH + (armored ? ARMOR_SHELL : 0f);
        return new Placement(scale, halfArm + reach - (halfModel + MODEL_STONE_OUT) * scale, -depth / 8f);
    }
}
