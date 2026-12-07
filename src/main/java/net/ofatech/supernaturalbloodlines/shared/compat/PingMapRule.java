package net.ofatech.supernaturalbloodlines.shared.compat;

import java.util.Set;

/**
 * Ping to Map (All Rights Reserved) turns a Ping Wheel ping into a temporary Minimap waypoint named after the player who pinged (initials {@code P}). A ping by a
 * player the world does not show must stay anonymous on the map too (R643 does the same for the ping itself). Vanilla and java types only.
 */
public final class PingMapRule {
    /** What Ping to Map puts in the waypoint's initials. */
    public static final String PING_INITIALS = "P";
    public static final String ANON_NAME = "Ping";

    private PingMapRule() {
    }

    /** Whether this waypoint is such a ping waypoint named after a hidden player. The viewer's own saved waypoints and other add-ons' are never touched. */
    public static boolean anonymise(String initials, boolean temporary, String name, Set<String> hiddenNames) {
        return temporary && PING_INITIALS.equals(initials) && name != null && hiddenNames.contains(name);
    }
}
