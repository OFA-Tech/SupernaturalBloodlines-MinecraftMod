package net.ofatech.supernaturalbloodlines.core.group;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypes.Leader;

/** Who is released: a member who fits no type of the group for the grace. Pure; the clocks live in memory. */
public final class ReleaseRules {
    private ReleaseRules() {
    }

    /** {@code readable} is false for a member who is offline: they are judged at login. */
    public record Member(UUID id, boolean readable, boolean leader, Leader facts) {
    }

    public record Result(List<UUID> release, Map<UUID, Long> unfitSince) {
    }

    public static Result plan(GroupTypeSet effective, List<Member> members, long now, Map<UUID, Long> unfitSince, long graceMillis) {
        Map<UUID, Long> clocks = new HashMap<>();
        List<UUID> release = new ArrayList<>();
        for (Member m : members) {
            Long since = unfitSince.get(m.id());
            if (m.leader() || !m.readable()) {
                if (since != null) {
                    clocks.put(m.id(), since);
                }
                continue;
            }
            if (JoinRules.accepts(effective, m.facts())) {
                continue;
            }
            long start = since == null ? now : since;
            if (start > now) {
                clocks.put(m.id(), start);
                continue;
            }
            if (now - start >= graceMillis) {
                release.add(m.id());
            } else {
                clocks.put(m.id(), start);
            }
        }
        return new Result(List.copyOf(release), Map.copyOf(clocks));
    }
}
