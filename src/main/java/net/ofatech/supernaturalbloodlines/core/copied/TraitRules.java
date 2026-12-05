package net.ofatech.supernaturalbloodlines.core.copied;

/** The conditions of the one trait that depends on the world. */
public final class TraitRules {
    private TraitRules() {
    }

    /** Daylight on an open sky, no water, no helmet: what burns an undead creature. */
    public static boolean burnsInSun(boolean day, boolean openSky, boolean wet, boolean helmet) {
        return day && openSky && !wet && !helmet;
    }
}
