package net.ofatech.supernaturalbloodlines.core.group;

/** Which multi-type rules are on, from the config switches (pure, so the table is tested without a config). */
public final class MultiTypeSwitches {
    private MultiTypeSwitches() {
    }

    /** Off: a group has only its main type. */
    public static boolean multiOn(boolean groupsOn, boolean multiKey) {
        return groupsOn && multiKey;
    }

    public static boolean joinRulesOn(boolean groupsOn, boolean joinKey) {
        return groupsOn && joinKey;
    }

    /** Release needs the join rules and its own key. */
    public static boolean releaseOn(boolean groupsOn, boolean joinKey, boolean releaseKey) {
        return joinRulesOn(groupsOn, joinKey) && releaseKey;
    }

    public static boolean covenNpcsOn(boolean groupsOn, boolean covensOn, boolean npcKey) {
        return groupsOn && covensOn && npcKey;
    }

    public static boolean circleNpcsOn(boolean groupsOn, boolean covensOn, boolean linkOn, boolean covenNpcsKey, int perMember) {
        return covenNpcsOn(groupsOn, covensOn, covenNpcsKey) && linkOn && perMember > 0;
    }
}
