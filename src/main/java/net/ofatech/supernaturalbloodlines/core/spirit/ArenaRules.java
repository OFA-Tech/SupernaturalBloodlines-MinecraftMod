package net.ofatech.supernaturalbloodlines.core.spirit;

/** The arena of a summoned spirit (R373): a disc around the circle's centre and a deadline. Pure. */
public final class ArenaRules {
    private ArenaRules() {
    }

    /** Whether (x, z) is beyond {@code radius} blocks of the centre. */
    public static boolean outside(double cx, double cz, double x, double z, double radius) {
        double dx = x - cx;
        double dz = z - cz;
        return dx * dx + dz * dz > radius * radius;
    }

    /** Where a spirit beyond the edge is put back: on the line to the centre, one block inside the edge. A spirit inside stays where it is. */
    public static double[] clamp(double cx, double cz, double x, double z, double radius) {
        if (!outside(cx, cz, x, z, radius)) {
            return new double[] {x, z};
        }
        double dx = x - cx;
        double dz = z - cz;
        double len = Math.sqrt(dx * dx + dz * dz);
        double k = (radius - 1) / len;
        return new double[] {cx + dx * k, cz + dz * k};
    }

    public static boolean expired(long gameTime, long deadline) {
        return gameTime >= deadline;
    }
}
