package net.ofatech.supernaturalbloodlines.core.group;

/** Which sprite (`icons/16/<name>`, `icons/32/<name>`) stands for the viewer's group: its type's own, the paw of a pack for someone in no group. Pure. */
public final class GroupIcons {
    private GroupIcons() {
    }

    /** The neutral picture of the Group tab for a viewer who has no group and no pack by nature (three figures); a pack's paw is for the wolves. */
    public static final String GENERAL = "groups";

    /** Ticks each type's icon shows while a mixed group's tab cycles (2 seconds). */
    public static final int CYCLE_TICKS = 40;

    /** The icon at this tick: a viewer in no group sees the paw; Reduce motion or a single type shows the main; else the types take turns, the main first. */
    public static String frame(GroupTypeSet types, boolean inGroup, long tick, boolean reduceMotion) {
        if (!inGroup || reduceMotion || !types.multi()) {
            return name(types.main(), inGroup);
        }
        java.util.List<GroupType> order = types.ordered();
        return name(order.get((int) Math.floorMod(tick / CYCLE_TICKS, (long) order.size())), true);
    }

    /**
     * The one rule for "the icon of the viewer's group", read by the hub's Groups tab and the wheel's Supernatural category: the general Groups sprite when the
     * viewer is in no group and would lead no kind, else the frame of their types (cycling when there are several, the main under Reduce motion).
     */
    public static String forView(GroupView v, long tick, boolean reduceMotion) {
        return NoGroup.general(v) ? GENERAL : frame(v.types(), true, tick, reduceMotion);
    }

    public static String name(GroupType type, boolean inGroup) {
        if (!inGroup) {
            return "pack";
        }
        return switch (type) {
            case PACK -> "pack";
            case COVEN -> "coven";
            case CLAN -> "clan";
            case BROTHERHOOD -> "brotherhood";
        };
    }
}