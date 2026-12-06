package net.ofatech.supernaturalbloodlines.core.wheel;

/**
 * The client setting {@code wheel}: which wheel the player's wheel key opens and whether Infinity Stones' stones are entries on ours. Pure: the config is
 * {@code HudClientConfig}, the opening is {@code InfinityWheel}.
 */
public enum WheelChoice {
    /** Our wheel, the stones as entries on it (the default, and what the old switch did when on). */
    OURS_WITH_STONES,
    /** Our wheel without the stones: they are plain Tensura skills and Infinity's own keys work (what the old switch did when off). */
    OURS_ONLY,
    /** The wheel key opens Infinity's own wheel; our powers are reached through the six HUD slots. */
    INFINITY;

    public boolean stonesOnOurWheel() {
        return this == OURS_WITH_STONES;
    }

    /** What an old {@code infinity_compat_enabled} gives: an old false is {@code OURS_ONLY}, unless the new setting already holds a choice of its own. */
    public static WheelChoice migrated(boolean legacyOn, WheelChoice current) {
        return !legacyOn && current == OURS_WITH_STONES ? OURS_ONLY : current;
    }

    /** Whether the wheel key opens Infinity's wheel: chosen, his mod is there, and his screen could be read (else ours opens). */
    public static boolean opensInfinity(WheelChoice choice, boolean infinityLoaded, boolean screenUsable) {
        return choice == INFINITY && infinityLoaded && screenUsable;
    }
}
