package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A screen model must pass a pack's entity culling: Astran Optimisation 1.0.0's check on {@code EntityRenderDispatcher.render}, copied here as it reads. */
class GuiSpotTest {
    /** Astran's aggressive culling (entityRenderDistance 32, the owner's config): drawn only within 32 blocks and within 85 degrees of where the player looks. */
    private static boolean astranDraws(double px, double pz, float yRot, double ex, double ez) {
        double dx = ex - px;
        double dz = ez - pz;
        if (dx * dx + dz * dz > 32 * 32) {
            return false;
        }
        float angle = (float) (Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float diff = Math.abs((angle - yRot + 180.0F + 360.0F) % 360.0F - 180.0F);
        return diff < 85.0F;
    }

    @Test
    void aModelLeftAtTheOriginIsCulledOnceThePlayerIsFarFromIt() {
        // the owner's restart: the player stood at -779, 253; the preview's models stood at 0,0,0 and were hidden
        assertFalse(astranDraws(-779, 253, 30f, 0, 0));
    }

    /**
     * Its "in front" sum goes wrong once the player's yaw has turned past 360 (a client never wraps it), and then culls every entity: so screen models are also drawn
     * past the dispatcher's hooks (GuiEntities), and the spot only has to hold for a yaw it reads right.
     */
    @Test
    void aModelInFrontOfThePlayerIsDrawnWhereverTheyStand() {
        for (double[] at : new double[][] {{-779, 253}, {0, 0}, {120000, -45000}}) {
            for (float yaw = -180f; yaw <= 180f; yaw += 7.5f) {
                double[] spot = GuiSpot.inFront(at[0], 64, at[1], yaw);
                assertTrue(astranDraws(at[0], at[1], yaw, spot[0], spot[2]), "culled at " + at[0] + "," + at[1] + " looking " + yaw);
                assertTrue(Math.abs(spot[1] - 64) < 1e-9);
            }
        }
    }
}
