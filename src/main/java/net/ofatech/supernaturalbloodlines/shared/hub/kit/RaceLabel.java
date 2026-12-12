package net.ofatech.supernaturalbloodlines.shared.hub.kit;

import java.util.Locale;

/** How "Kind · Race" reads: the name once when the race's display name is the kind's. Pure. */
public final class RaceLabel {
    private RaceLabel() {
    }

    /** Whether the Tensura race's name is the kind's name, ignoring case and the space round it ("Vampire" and "vampire "). */
    public static boolean same(String kind, String race) {
        return kind != null && race != null && kind.strip().toLowerCase(Locale.ROOT).equals(race.strip().toLowerCase(Locale.ROOT));
    }
}
