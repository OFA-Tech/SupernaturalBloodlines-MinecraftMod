package net.ofatech.supernaturalbloodlines.core.appearance;

/** When a change of race wipes the gallery's choices. Pure. */
public final class RaceChange {
    private RaceChange() {
    }

    /** A player who had a race and now has another one starts from the new race's own look; a first race (nothing before it) has nothing to wipe. */
    public static boolean wipes(String before, String after) {
        return before != null && after != null && !before.equals(after);
    }
}
