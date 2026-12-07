package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * Where a GeckoLib creature's arm is put in the first person, in px. The pose stack of the arm event, after the player's arm part is applied, is the player
 * model's frame at the shoulder (y down, the arm hangs along +y); a GeckoLib model's baked frame is the world one (y up), turned into it the way a vanilla
 * entity render does it: {@code scale(-1, -1, 1)}. The pivot of the arm's root bone goes on the shoulder and the arm is scaled about it, so a swing about the
 * pivot keeps the shoulder still. The renderer applies exactly: {@code scale(-s, -s, s)} then {@code translate(-pivot)}.
 */
public record ShoulderPose(float px, float py, float pz, float scale) {
    /** The arm of the player is 12 px long: a creature arm within these keeps its own size, any other is brought to 12 px, within the clamp. */
    public static final float PLAYER_ARM = 12f;
    public static final float KEEP_MIN = 9f;
    public static final float KEEP_MAX = 16f;
    public static final float MIN_SCALE = 0.35f;
    public static final float MAX_SCALE = 2f;

    /** The scale that makes an arm of {@code lengthPx} (the height of its cubes in the baked frame) as long as the player's, 1 if it is near or unknown. */
    public static float scaleFor(float lengthPx) {
        if (!(lengthPx > 0f) || Float.isInfinite(lengthPx) || (lengthPx >= KEEP_MIN && lengthPx <= KEEP_MAX)) {
            return 1f;
        }
        return Math.max(MIN_SCALE, Math.min(MAX_SCALE, PLAYER_ARM / lengthPx));
    }

    /** The pose of an arm whose root bone pivots at (px, py, pz) of the baked frame and whose cubes are {@code lengthPx} high. */
    public static ShoulderPose of(float px, float py, float pz, float lengthPx) {
        return new ShoulderPose(px, py, pz, scaleFor(lengthPx));
    }

    /** A point of the baked frame (px) in the shoulder frame (px). */
    public float[] map(float x, float y, float z) {
        return new float[] {-scale * (x - px), -scale * (y - py), scale * (z - pz)};
    }
}
