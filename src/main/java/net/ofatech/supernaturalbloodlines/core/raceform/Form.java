package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.Locale;

/** Which body a player shows: the race's own, or the human-like one. */
public enum Form {
    TRUE, HUMAN;

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** A saved or sent name; anything unknown is the true form. */
    public static Form fromKey(String key) {
        return key != null && key.equalsIgnoreCase("human") ? HUMAN : TRUE;
    }
}
