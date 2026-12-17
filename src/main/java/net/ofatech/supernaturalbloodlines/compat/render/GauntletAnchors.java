package net.ofatech.supernaturalbloodlines.compat.render;

import net.minecraft.world.entity.HumanoidArm;

/**
 * Where Infinity's gauntlet goes on a body of ours that is drawn in a player's place, and which arm it goes on. Pure: only the types of the arguments, so the
 * placement is a rule a unit test can read rather than something only a running client shows. Infinity is reached by name only; without it nothing here is
 * called, and a body whose copy has no arm part is left to Infinity's own first-person hand.
 */
public final class GauntletAnchors {
    /**
     * Infinity's placement on the player's arm part, in that part's frame (x across, y down the arm, z along it), read off {@code GauntletLayer.render}. The
     * side is {@code (left ? 1 : -1) / 16}: outward on either arm.
     */
    public static final float SIDE = 0.0625F;
    public static final float DOWN = 0.8625F;
    public static final float FORWARD = 0.0F;
    /** The turn that squares the gauntlet to the hand: the left hand a quarter, the right a half. */
    public static final float LEFT_DEGREES = 90.0F;
    public static final float RIGHT_DEGREES = 180.0F;
    /** The gauntlet is drawn small, and its origin sits above the wrist, so it is put back after the turn. */
    public static final float SCALE_X = 0.55F;
    public static final float SCALE_Y = 0.44F;
    public static final float SCALE_Z = 1.05F;
    public static final float SETTLE_X = -0.5F;
    public static final float SETTLE_Y = -1.08125F;
    public static final float SETTLE_Z = -0.5078125F;

    private GauntletAnchors() {
    }

    /** Infinity's placement of a worn gauntlet on the player's own arm part: what {@link #place} applies to a copy's arm frame. */
    public static Placement worn(boolean left) {
        return new Placement(left ? SIDE : -SIDE, DOWN, FORWARD, left ? LEFT_DEGREES : RIGHT_DEGREES, SCALE_X, SCALE_Y, SCALE_Z, SETTLE_X, SETTLE_Y, SETTLE_Z);
    }

    /**
     * The arm a worn gauntlet is on, as Infinity's {@code WornGauntlet.arm} reads it: the arm of the hand the gauntlet is in. A copy has no hands of its own, so
     * its player answers for it.
     */
    public static HumanoidArm armOf(HumanoidArm mainArm, boolean gauntletInMainHand) {
        return gauntletInMainHand ? mainArm : mainArm.getOpposite();
    }

    /** The player's arm is 4 px wide and its hand end is 10 px below the shoulder pivot, 1 px off centre outward: the arm part frame the placement is for. */
    static final float PLAYER_ARM_WIDTH = 4.0F;
    static final float PLAYER_HAND_Y = 10.0F;
    /** A creature's arm sizes the gauntlet between these, so a tiny claw and a giant's fist still show it. */
    static final float MIN_SCALE = 0.5F;
    static final float MAX_SCALE = 4.0F;

    /**
     * The player's arm part frame fitted onto a GeckoLib arm, whose box is in px of the baked frame (y up, the hand at {@code minY}). Applied in order: translate
     * by ({@code x}, {@code y}, {@code z}) blocks to the centre of the hand end, scale by ({@code -scale}, {@code -scale}, {@code scale}) (a half turn about z
     * into the arm part's y-down frame, sized to the arm's width), then translate by ({@code shoulderX}, {@code shoulderY}, 0) blocks back to where the player's
     * shoulder pivot would be. {@link #worn} then applies as on the player.
     */
    public static GeoFrame geoHand(float cx, float handY, float cz, float width, boolean left) {
        float scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, width / PLAYER_ARM_WIDTH));
        return new GeoFrame(cx / 16F, handY / 16F, cz / 16F, scale, (left ? -1F : 1F) / 16F, -PLAYER_HAND_Y / 16F);
    }

    public record GeoFrame(float x, float y, float z, float scale, float shoulderX, float shoulderY) {
    }

    /** One placement of the gauntlet in an arm part's own frame: the offset to the wrist, the turn, then the scale and the put-back. */
    public record Placement(float side, float down, float forward, float turnDegrees, float scaleX, float scaleY, float scaleZ, float settleX, float settleY,
            float settleZ) {
    }
}