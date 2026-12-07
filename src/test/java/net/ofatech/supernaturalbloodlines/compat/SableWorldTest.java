package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.world.phys.Vec3;
import net.ofatech.supernaturalbloodlines.compat.sable.SableWorld;
import org.junit.jupiter.api.Test;

/** Compat wave 3, I9 (R720): a rite circle on an airship sits in Sable's plot, far from the world position of whoever stands on it. */
class SableWorldTest {
    @Test
    void aPlotPointIsMeasuredThroughSablesOwnDistance() {
        SableWorld.Metric metric = SableWorld.resolve(getClass().getClassLoader());
        assertNotNull(metric, "the companion's method was not found by name");
        Vec3 onDeck = new Vec3(10, 64, 0);
        Vec3 circleInPlot = new Vec3(1010, 64, 0);
        assertEquals(0.0, SableWorld.distSqr(metric, null, onDeck, circleInPlot), 1e-9);
        assertEquals(1000.0 * 1000.0, onDeck.distanceToSqr(circleInPlot), 1e-3, "control: the plain distance is the bug");
    }

    @Test
    void withoutSableTheDistanceIsTheVanillaOne() {
        assertNull(SableWorld.resolve(new ClassLoader(null) {
        }));
        assertEquals(25.0, SableWorld.distSqr(null, null, new Vec3(0, 0, 0), new Vec3(3, 4, 0)), 1e-9);
    }

    @Test
    void aMetricThatThrowsFallsBackToTheVanillaOne() {
        SableWorld.Metric broken = (level, x1, y1, z1, x2, y2, z2) -> {
            throw new IllegalStateException("sable changed");
        };
        assertEquals(25.0, SableWorld.distSqr(broken, null, new Vec3(0, 0, 0), new Vec3(3, 4, 0)), 1e-9);
    }
}
