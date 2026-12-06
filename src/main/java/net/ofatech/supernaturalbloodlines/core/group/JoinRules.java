package net.ofatech.supernaturalbloodlines.core.group;

import java.util.List;
import java.util.function.Predicate;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypes.Leader;

/** Who may join a group: any kind a type of its effective set takes; a pack takes everyone. Pure. */
public final class JoinRules {
    private JoinRules() {
    }

    /** The set the rules read: only the main when multi-type is off, minus the types whose switch is off (the main stays when all are off). */
    public static GroupTypeSet effective(GroupTypeSet set, Predicate<GroupType> enabled, boolean multiOn) {
        if (!multiOn) {
            return GroupTypeSet.single(set.main());
        }
        int mask = 0;
        for (GroupType t : GroupType.values()) {
            if (set.has(t) && enabled.test(t)) {
                mask |= GroupTypeSet.bit(t);
            }
        }
        if (mask == 0) {
            return GroupTypeSet.single(set.main());
        }
        for (GroupType t : set.ordered()) {
            if ((mask & GroupTypeSet.bit(t)) != 0) {
                return GroupTypeSet.ofMask(mask, t);
            }
        }
        return GroupTypeSet.single(set.main());
    }

    /** No type of the set is switched on: {@link #effective} falls back to the main when every type is off, so a group in that state is off, not open. */
    public static boolean allOff(GroupTypeSet effective, Predicate<GroupType> enabled) {
        return effective.ordered().stream().noneMatch(enabled);
    }

    public static boolean accepts(GroupTypeSet effective, Leader member) {
        return effective.has(GroupType.PACK) || effective.intersects(GroupKinds.fitsOf(member));
    }

    /** The joiner and every member they bring must each fit. */
    public static boolean allFit(GroupTypeSet effective, List<Leader> joinerAndTheirMembers) {
        for (Leader l : joinerAndTheirMembers) {
            if (!accepts(effective, l)) {
                return false;
            }
        }
        return true;
    }
}
