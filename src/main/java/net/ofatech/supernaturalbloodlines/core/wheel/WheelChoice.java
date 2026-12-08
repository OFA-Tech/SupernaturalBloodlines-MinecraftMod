package net.ofatech.supernaturalbloodlines.core.wheel;

/**
 * The client setting {@code wheel}: which wheel the player's wheel key opens and whether ours has an Infinity Stones button that opens Infinity's. Pure: the config is
 * {@code HudClientConfig}, the opening is {@code InfinityWheel}.
 */
public enum WheelChoice {
    /** Our wheel with an Infinity Stones category that opens Infinity's own wheel, shown only to a player who carries something of it (the default). */
    OURS_WITH_STONES,
    /** Our wheel without that category: the stones are plain Tensura skills and Infinity's own keys work (what the old switch did when off). */
    OURS_ONLY,
    /** The wheel key opens Infinity's own wheel; our powers are reached through the six HUD slots. */
    INFINITY;

    public boolean stonesOnOurWheel() {
        return this == OURS_WITH_STONES;
    }

    /**
     * Whether our wheel has an Infinity Stones category (selecting it opens Infinity's own wheel): for the default choice only, and only for a player who carries a stone, a
     * Mini Gem or the gauntlet, so a player without any of them never sees a button that leads to an empty wheel.
     */
    public static boolean stoneCategoryShown(WheelChoice choice, boolean carries) {
        return choice == OURS_WITH_STONES && carries;
    }

    /** What an old {@code infinity_compat_enabled} gives: an old false is {@code OURS_ONLY}, unless the new setting already holds a choice of its own. */
    public static WheelChoice migrated(boolean legacyOn, WheelChoice current) {
        return !legacyOn && current == OURS_WITH_STONES ? OURS_ONLY : current;
    }

    /**
     * Whether Infinity's own wheel key is hidden: when our key opens his wheel, or our Infinity button does ({@code buttonWorks}: the default choice with his mod readable). With
     * neither (the choice without the button, or his classes not what we read) his key is the only way to his wheel and to Pray, so it stays.
     */
    public static boolean coversInfinityWheelKey(WheelChoice choice, boolean infinityOwnsWheel, boolean buttonWorks) {
        return infinityOwnsWheel || choice == OURS_WITH_STONES && buttonWorks;
    }

    /** Whether the Fear Dimension panel has an entry in the Infinity Stones section of our wheel: the default choice, and Infinity's own rule says the player can use it. */
    public static boolean fearPanelShown(WheelChoice choice, boolean infinityAllowsIt) {
        return choice == OURS_WITH_STONES && infinityAllowsIt;
    }

    /** Whether the wheel key opens Infinity's wheel: chosen, his mod is there, and his screen could be read (else ours opens). */
    public static boolean opensInfinity(WheelChoice choice, boolean infinityLoaded, boolean screenUsable) {
        return choice == INFINITY && infinityLoaded && screenUsable;
    }
}
