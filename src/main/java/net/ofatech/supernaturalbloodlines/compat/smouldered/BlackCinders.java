package net.ofatech.supernaturalbloodlines.compat.smouldered;

/**
 * Set by SmoulderedTrackerMixin while Smouldered makes the cinders of a black-burning entity (client thread only), read by SmoulderedCinderMixin. Kept out
 * of the mixin package: Mixin refuses a direct reference to a class there.
 */
public final class BlackCinders {
    public static boolean black;

    private BlackCinders() {
    }
}
