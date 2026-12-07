package dev.ryanhcode.sable.companion;

import net.minecraft.world.level.Level;

/** Test stand-in with the one method of Sable's companion API that SableWorld reflects on (signature read from sable-companion-common 1.6.0 with javap). */
public interface SableCompanion {
    /** Plot positions are 1000 blocks away from the world; the stand-in moves a plot point (x above 1000) back by 1000 like a sub-level at the origin would. */
    SableCompanion INSTANCE = new SableCompanion() {
        @Override
        public double distanceSquaredWithSubLevels(Level level, double x1, double y1, double z1, double x2, double y2, double z2) {
            double a = x1 >= 1000 ? x1 - 1000 : x1;
            double b = x2 >= 1000 ? x2 - 1000 : x2;
            return (a - b) * (a - b) + (y1 - y2) * (y1 - y2) + (z1 - z2) * (z1 - z2);
        }
    };

    double distanceSquaredWithSubLevels(Level level, double x1, double y1, double z1, double x2, double y2, double z2);
}
