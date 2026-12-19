package net.ofatech.supernaturalbloodlines.mixin.blackfire.client;

/** Set by SmoulderedTrackerMixin while Smouldered makes the cinders of a black-burning entity (client thread only), read by SmoulderedCinderMixin. */
public final class BlackCinders {
    static boolean black;

    private BlackCinders() {
    }
}
