package net.ofatech.supernaturalbloodlines.core.racemerge;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Which union skills to give and which to take back when a player's stage changes (R574). Pure. */
public final class UnionRules {
    private UnionRules() {}

    /** The skills of {@code union} the player does not hold: those are the ones to grant (a skill held from elsewhere is never marked as ours). */
    public static List<String> toGrant(MergeTable.Union union, Predicate<String> holds) {
        List<String> out = new ArrayList<>();
        for (String id : union.allSkills()) {
            if (!holds.test(id)) {
                out.add(id);
            }
        }
        return out;
    }

    /** The skills this mod put on the player that no longer belong to their stage: ours ({@code grantedByUs}) and not in {@code wanted}. */
    public static List<String> toRelease(Set<String> wanted, List<String> candidates, Predicate<String> grantedByUs) {
        List<String> out = new ArrayList<>();
        for (String id : candidates) {
            if (!wanted.contains(id) && grantedByUs.test(id)) {
                out.add(id);
            }
        }
        return out;
    }
}
