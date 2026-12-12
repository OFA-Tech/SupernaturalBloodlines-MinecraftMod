package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * The renderer dispatcher moves a crouching player down by the player renderer's render offset (0.125 blocks at scale 1) before {@code RenderPlayerEvent.Pre}
 * fires, so a body drawn in the player's place from that event's pose stack starts that far under the floor. This is the move that puts it back. Pure.
 */
public final class CrouchOffset {
    private CrouchOffset() {
    }

    /** The translation that cancels a render offset ({@code x}, {@code y}, {@code z} in blocks): its negative; no offset (a standing player) gives zeros. */
    public static double[] undo(double x, double y, double z) {
        return new double[] {x == 0.0 ? 0.0 : -x, y == 0.0 ? 0.0 : -y, z == 0.0 ? 0.0 : -z};
    }
}
