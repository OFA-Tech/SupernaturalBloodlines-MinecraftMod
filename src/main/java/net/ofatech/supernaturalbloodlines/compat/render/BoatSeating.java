package net.ofatech.supernaturalbloodlines.compat.render;

/**
 * What a body of ours or a creature copy does while its player is in a boat, read off the boat rather than guessed: whether it is seated, how hard each paddle
 * is being pulled, which paddle that is, and how much of a pull the frame shows. Pure, so the seating is a rule a unit test can read. The player's own pose is
 * vanilla's (a passenger keeps STANDING and is placed by the boat), so what is read here is the arms and the lean, never the seat itself.
 */
public final class BoatSeating {
    /** A paddle's pull is read as 0 (idle) to 1 (a full stroke); the arm and lean scale over that whole range. */
    public static final float FULL_PULL = 1.0F;

    private BoatSeating() {
    }

    /**
     * Which arm pulls which paddle. Vanilla poses both arms the same and never says which paddle a rider holds, so the two are told apart by which hand is
     * main: the main hand is on the near paddle, the other on the far one. Reading the paddles out of the boat rather than from a key keeps a mod that rows
     * without keys (and a track paddle, which is not a key) working.
     */
    public static boolean mainHandIsLeftPaddle(boolean playerLeftHanded) {
        return !playerLeftHanded;
    }

    /** One paddle's pull, clamped to a full stroke: 0 is idle, 1 is a full pull. */
    public static float clamp(float raw) {
        return raw <= 0.0F ? 0.0F : Math.min(raw, FULL_PULL);
    }

    /**
     * How much of {@code pull} the frame shows. A paddle returns to rest on its own, so the pull of the tick before is kept and the two are blended: without
     * this the arm snaps back the moment the key is up, which reads as a twitch rather than a stroke.
     */
    public static float blend(float previous, float pull, float partialTick) {
        return previous + (pull - previous) * partialTick;
    }

    /**
     * The lean of the arms while seated, in degrees: the paddles are held forward of the body, and the harder the pull the further forward they reach. Idle
     * holds them at the resting grip, which is what keeps a seated body from standing to attention.
     */
    public static float armDegrees(float pull) {
        return GRIP_DEGREES + (REACH_DEGREES - GRIP_DEGREES) * clamp(pull);
    }

    /** The resting grip of the paddles, in degrees forward of the body. */
    public static final float GRIP_DEGREES = 25.0F;

    /** How much further forward a full pull reaches, in degrees. */
    public static final float REACH_DEGREES = 62.0F;

    /**
     * The lean of the whole body while seated, in degrees: a rider leans back as the pull lands, and sits up again when it is spent. Small on purpose: the
     * body's own feet stay where the boat put them, and a body of ours has no legs to move.
     */
    public static float bodyDegrees(float pull) {
        return -LEAN_DEGREES * clamp(pull);
    }

    /** How far a seated body leans back on a full pull, in degrees. */
    public static final float LEAN_DEGREES = 7.0F;
}