package net.ofatech.supernaturalbloodlines.parts.artifacts;

/** Where the worn Art of Witchcraft hangs: at the left hip, cover out, half size (R356). Pure, so a test can pin it. */
public final class BookPose {
    /** Body-part space, in blocks: to the wearer's left, down the torso, and a little out from it. */
    public static final float X = 0.3f;
    public static final float Y = 0.78f;
    public static final float Z = 0.0f;
    public static final float SCALE = 0.5f;
    /** A quarter turn about the vertical axis so the cover faces away from the body. */
    public static final float TURN_DEGREES = 90f;

    private BookPose() {
    }

    /** The book is drawn for a visible wearer whose torso is drawn, and for no other. */
    public static boolean drawn(boolean invisible, boolean spectator, boolean bodyVisible) {
        return !invisible && !spectator && bodyVisible;
    }
}
