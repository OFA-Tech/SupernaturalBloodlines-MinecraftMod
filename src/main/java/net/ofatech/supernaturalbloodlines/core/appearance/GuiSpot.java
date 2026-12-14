package net.ofatech.supernaturalbloodlines.core.appearance;

/**
 * Where a client-only model drawn in a screen (a race preview, a gallery tile) stands in the world: a block in front of the player looking at it. Such a model is never
 * placed, so it sits at 0,0,0, and a pack's entity culling that also runs on screen models (Astran Optimisation hides any entity 32 blocks away or not in front of the
 * player, from {@code EntityRenderDispatcher.render}) hides it once the player is far from the world's origin. Pure.
 */
public final class GuiSpot {
    private GuiSpot() {
    }

    /** One block ahead of a viewer at (x, y, z) turned {@code yRot} degrees (Minecraft's yaw: 0 faces +z, 90 faces -x). */
    public static double[] inFront(double x, double y, double z, float yRot) {
        double r = Math.toRadians(yRot);
        return new double[] {x - Math.sin(r), y, z + Math.cos(r)};
    }
}
