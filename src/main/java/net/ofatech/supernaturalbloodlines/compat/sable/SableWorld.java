package net.ofatech.supernaturalbloodlines.compat.sable;

import java.lang.reflect.Method;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Sable (optional, PolyForm Shield: its API is only called, by name, never copied). A rite circle or altar built on an airship sits in Sable's plot, far from
 * the world position of the people standing on it, so a plain distance between an entity and the block reads thousands of blocks. Sable's companion API
 * ({@code SableCompanion.distanceSquaredWithSubLevels}) answers for both; without Sable, or when that method is gone, the vanilla distance is used.
 * Sky checks need nothing: Sable wraps {@code canSeeSky} itself (its {@code SubLevelsBlockSkyMixin}), so a roof on a ship shades.
 */
public final class SableWorld {
    /** Sable's distance in a level, plot positions included. */
    @FunctionalInterface
    public interface Metric {
        double distSqr(Level level, double x1, double y1, double z1, double x2, double y2, double z2);
    }

    private static final Metric METRIC = resolve(SableWorld.class.getClassLoader());

    private SableWorld() {
    }

    /** The companion's distance, or null when Sable (or that method) is not there. */
    @Nullable
    public static Metric resolve(ClassLoader loader) {
        try {
            Class<?> companion = Class.forName("dev.ryanhcode.sable.companion.SableCompanion", true, loader);
            Object instance = companion.getField("INSTANCE").get(null);
            Method m = companion.getMethod("distanceSquaredWithSubLevels", Level.class, double.class, double.class, double.class, double.class, double.class, double.class);
            return (level, x1, y1, z1, x2, y2, z2) -> {
                try {
                    return (double) m.invoke(instance, level, x1, y1, z1, x2, y2, z2);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            };
        } catch (ReflectiveOperationException | LinkageError absent) {
            return null;
        }
    }

    public static double distSqr(@Nullable Metric metric, Level level, Vec3 a, Vec3 b) {
        if (metric != null) {
            try {
                return metric.distSqr(level, a.x, a.y, a.z, b.x, b.y, b.z);
            } catch (RuntimeException | LinkageError broken) {
                return a.distanceToSqr(b);
            }
        }
        return a.distanceToSqr(b);
    }

    /** The squared distance from an entity to a point that may lie in a sub-level plot (a rite centre, an altar). */
    public static double distSqr(Entity e, Vec3 point) {
        return distSqr(METRIC, e.level(), e.position(), point);
    }

    public static double distSqr(Entity e, double x, double y, double z) {
        return distSqr(e, new Vec3(x, y, z));
    }
}
