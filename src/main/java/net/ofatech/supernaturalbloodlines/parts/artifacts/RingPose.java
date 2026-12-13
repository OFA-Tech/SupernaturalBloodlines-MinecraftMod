package net.ofatech.supernaturalbloodlines.parts.artifacts;

import java.util.List;

/** Where a worn ring sits on the arm and which baked model draws it (art/items/RING_RENDER.md). No game classes, so a test can read every row. */
public final class RingPose {
    /** The rings that have worn models; the Moon pieces exist only when Werewolves is loaded, their models ship anyway. */
    public static final List<String> RINGS = List.of("sun_ring", "moon_ring", "vervain_ring", "resurrection_ring");
    /** Worn on the wrist, one pixel up the arm from the ring (art/items/curio.py {@code build_bracelet}). */
    public static final List<String> BRACELETS = List.of("sun_bracelet", "moon_bracelet", "vervain_bracelet");
    /** Worn on the chest, from the body part (curio.py {@code build_necklace}); one model, no arm variants. */
    public static final List<String> NECKLACES = List.of("sun_necklace", "moon_necklace", "vervain_necklace");
    /** The metal suffixes of the worn models' children, in the order of the {@code metal} item property (item_ramps.json palette {@code metal}). */
    public static final List<String> METALS = List.of("silver", "iron", "gold", "netherite");
    /** The bracelet band's height and the width of its stone on the outer face, in pixels (curio.py: Y0..Y1 and the stone's z span). */
    public static final float BRACELET_HEIGHT = 1f;
    public static final float BRACELET_STONE = 1.2f;
    /** Arm-local y of the end (fist) face of the arm cube in 1/16 blocks, in the frame of a vanilla arm part (y down the arm): the cube runs from y -2 to y 10. */
    public static final float END_Y = 10f;
    /** Arm-local y of the bracelet band's centre: its pixel row is the one above the arm's last row, so the band sits one pixel up the arm from the ring. */
    public static final float BRACELET_Y = END_Y - 1.5f;
    /** The shipped models (curio.py), in model pixels: front-to-back span of the band, its inner span (the hole), its height, the stone's height over the arm axis minus the arm half width. */
    public static final float MODEL_SPAN = 5.4f;
    public static final float MODEL_HOLE = 4.6f;
    public static final float MODEL_HEIGHT = 1.2f;
    public static final float MODEL_STONE_OUT = 1.2f;
    /** How far the ring's stone stands off the end face. Vanilla chest armor sleeves are open there (the end-face pixels, u 48-51 v 16-19, of all seven vanilla layer_1 textures are fully transparent), so armor changes nothing. */
    public static final float STONE_REACH = 0.6f;
    /** The size the model is drawn at: its hole is then about one finger (1.8 px) and its footprint on the end face about 2 px. */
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

    /** Arm-local x of the ring centre in 1/16 blocks: the middle of the end face, which is 4 px wide (classic) or 3 px (slim). */
    public static float offsetX(boolean slim, boolean left) {
        float mid = slim ? 0.5f : 1.0f;
        return left ? mid : -mid;
    }

    /** Model path under {@code models/}, without {@code .json}. */
    public static String modelFile(String ring, boolean slim, boolean left) {
        return "curio/" + ring + (slim ? "_slim" : "") + (left ? "_left" : "");
    }

    /** The child of {@link #modelFile} whose palette is one metal's ({@code curio/<piece>[_slim][_left]_<metal>}); a necklace has no arm variants. */
    public static String modelFile(String piece, boolean slim, boolean left, String metal) {
        return (NECKLACES.contains(piece) ? "curio/" + piece : modelFile(piece, slim, left)) + "_" + metal;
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

    /** Degrees about the arm's front-to-back axis that turn the model's stone (on its -x side for the right hand, +x for the left) to point down the arm, away from the end face. */
    public static float turnDegrees(boolean left) {
        return left ? 90f : -90f;
    }

    /**
     * Where and how big a ring is drawn on the end face of a hand, in pixels of the arm frame, from the middle of that face: {@code scale} is the uniform size of
     * the model, {@code out} how far its centre is beyond the end plane (down the arm; negative is inside the hand), {@code z} how far from the middle front to
     * back (negative is the front, the fingers' side).
     */
    public record Placement(float scale, float out, float z) {
    }

    /** The ring of a player arm: the same small size on a classic or slim arm, lying on the end face with the stone {@link #STONE_REACH} off it. */
    public static Placement onPlayer(boolean slim) {
        return place(slim ? 1.5f : 2f, SCALE, PLAYER_SIZE);
    }

    /**
     * The ring of a creature's hand whose arm is {@code width} wide and {@code depth} deep (the classic model, so the player's ring). It grows with the thinner side
     * of the arm, never past {@link #MAX_SCALE} and never over {@link #MAX_FACE_SHARE} of the face, so it stays one small ring on one finger. No size known
     * (0, NaN, negative, infinite) is the player's ring.
     */
    public static Placement onCreature(float width, float depth) {
        float size = Math.min(width, depth);
        if (!(size > 0f) || !Float.isFinite(size) || !Float.isFinite(width) || !Float.isFinite(depth)) {
            return onPlayer(false);
        }
        float scale = Math.min(Math.min(SCALE * size / PLAYER_SIZE, MAX_SCALE), MAX_FACE_SHARE * size / MODEL_SPAN);
        return place(2f, scale, depth);
    }

    private static Placement place(float halfModel, float scale, float depth) {
        return new Placement(scale, STONE_REACH - (halfModel + MODEL_STONE_OUT) * scale, -depth / 8f);
    }
}
