package net.ofatech.supernaturalbloodlines.core.raceform;

import org.joml.Matrix4f;

/**
 * What a dodge roll does to a whole body, taken from the torso of the player model: where another mod's animation put the player's body part (a position in model
 * pixels, y down, and a rotation in radians). {@link #fit} turns that into one rigid movement of a body of ours or a creature of any size, in the frame the
 * renderers use before they flip the model ({@code scale(-1,-1,1)} and the 1.501 lift): the body turns about its own middle by the same angles and its middle goes where
 * the player's torso middle goes. The legs and arms of the animation are not followed, only the body as a whole. Pure.
 */
public record RollPose(float x, float y, float z, float xRot, float yRot, float zRot) {
    /** The vanilla lift of the model above the feet, in blocks. */
    public static final float LIFT = 1.501F;
    /** The middle of the player's torso below its pivot (the torso is 12 pixels tall), in model pixels. */
    public static final float TORSO_MIDDLE = 6.0F;
    private static final float EPS = 1.0E-3F;

    /** The torso part's pose at rest: nothing to follow. */
    public boolean atRest() {
        return Math.abs(x) < EPS && Math.abs(y) < EPS && Math.abs(z) < EPS && Math.abs(xRot) < EPS && Math.abs(yRot) < EPS && Math.abs(zRot) < EPS;
    }

    private static Matrix4f toFrame() {
        return new Matrix4f().scaling(-1.0F, -1.0F, 1.0F).translate(0.0F, -LIFT, 0.0F);
    }

    /** The movement, to be multiplied onto a pose stack standing at the feet, turned to the body's yaw, before any flip or scale. {@code middle}: the height of the body's middle in blocks. */
    public Matrix4f fit(float middle) {
        Matrix4f torso = new Matrix4f().translation(x / 16.0F, y / 16.0F, z / 16.0F).rotateZYX(zRot, yRot, xRot);
        Matrix4f frame = toFrame();
        Matrix4f inFrame = new Matrix4f(frame).mul(torso).mul(new Matrix4f(frame).invert());
        org.joml.Vector3f c = new org.joml.Vector3f(0.0F, LIFT - TORSO_MIDDLE / 16.0F, 0.0F);
        org.joml.Vector3f moved = inFrame.transformPosition(new org.joml.Vector3f(c));
        org.joml.Vector3f d = moved.sub(c);
        Matrix4f rotation = new Matrix4f(inFrame).setTranslation(0.0F, 0.0F, 0.0F);
        return new Matrix4f().translate(0.0F, middle, 0.0F).translate(d).mul(rotation).translate(0.0F, -middle, 0.0F);
    }
}
