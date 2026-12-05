package net.ofatech.supernaturalbloodlines.core.group;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** What changes when the types derived from the leader differ from the stored ones (spec 3.4). */
public final class GroupSwitch {
    private GroupSwitch() {
    }

    public record Switch(GroupType from, GroupType to) {
    }

    /** A change of set: what was lost goes dormant, what was gained starts, what stays is untouched. */
    public record SetSwitch(GroupTypeSet before, GroupTypeSet after, List<GroupType> lost, List<GroupType> gained, boolean mainChanged) {
    }

    public static Optional<Switch> plan(GroupType stored, GroupType derived) {
        return stored == derived ? Optional.empty() : Optional.of(new Switch(stored, derived));
    }

    public static Optional<SetSwitch> plan(GroupTypeSet stored, GroupTypeSet derived) {
        if (stored.equals(derived)) {
            return Optional.empty();
        }
        List<GroupType> lost = new ArrayList<>();
        List<GroupType> gained = new ArrayList<>();
        for (GroupType t : GroupType.values()) {
            if (stored.has(t) && !derived.has(t)) {
                lost.add(t);
            } else if (!stored.has(t) && derived.has(t)) {
                gained.add(t);
            }
        }
        return Optional.of(new SetSwitch(stored, derived, List.copyOf(lost), List.copyOf(gained), stored.main() != derived.main()));
    }

    /** A row is dormant unless its type is the active one; a row with no type (a plain rank) is never dormant. */
    public static boolean dormant(GroupType active, GroupType rowType) {
        return rowType != null && rowType != active;
    }

    /** A row is dormant unless its type is in the active set. */
    public static boolean dormant(GroupTypeSet active, GroupType rowType) {
        return rowType != null && !active.has(rowType);
    }
}
