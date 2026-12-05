package net.ofatech.supernaturalbloodlines.core.group;

import java.util.function.Predicate;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;

/** Which type a leader's kind leads, and who may found one. */
public final class GroupTypes {
    private GroupTypes() {
    }

    /** The facts about a leader the type reads. */
    public record Leader(Species species, boolean vampire, boolean werewolf, boolean hunter, boolean humanLike) {
    }

    /** What a would-be founder is, for the founding gate. */
    public record Fit(boolean activeAlpha, boolean vampire, boolean magicUser, boolean hunter) {
    }

    /** First match wins: werewolf or hybrid type, hunter, vampire, a plain human (no species, human-like), everything else. */
    public static GroupType of(Leader l) {
        if (l.werewolf() || l.species().hybridType()) {
            return GroupType.PACK;
        }
        if (l.hunter()) {
            return GroupType.BROTHERHOOD;
        }
        if (l.vampire() && switch (l.species()) {
            case NONE, ORIGINAL, AUGUSTINE, SIPHONER -> true;
            default -> false;
        }) {
            return GroupType.CLAN;
        }
        if (l.species() == Species.NONE && l.humanLike()) {
            return GroupType.BROTHERHOOD;
        }
        if (l.species().witchType()) {
            return GroupType.COVEN;
        }
        return l.species() == Species.ORIGINAL || l.species() == Species.AUGUSTINE ? GroupType.CLAN : GroupType.PACK;
    }

    /** All the types the leader's kinds give; it always holds {@link #of}, the main. A race with no kind is a pack. */
    public static GroupTypeSet setOf(Leader l) {
        GroupType main = of(l);
        int mask = GroupTypeSet.bit(main);
        if (GroupKinds.packLike(l)) {
            mask |= GroupTypeSet.bit(GroupType.PACK);
        }
        if (GroupKinds.clanLike(l)) {
            mask |= GroupTypeSet.bit(GroupType.CLAN);
        }
        if (GroupKinds.covenLike(l)) {
            mask |= GroupTypeSet.bit(GroupType.COVEN);
        }
        if (GroupKinds.brotherLike(l)) {
            mask |= GroupTypeSet.bit(GroupType.BROTHERHOOD);
        }
        return GroupTypeSet.ofMask(mask, main);
    }

    /** Open founding, or some enabled type of the set that allows this founder. */
    public static boolean canFoundAny(GroupTypeSet set, Fit fit, boolean openFounding, Predicate<GroupType> enabled) {
        if (openFounding) {
            return true;
        }
        for (GroupType t : set.ordered()) {
            if (enabled.test(t) && canFound(t, fit, false)) {
                return true;
            }
        }
        return false;
    }

    public static boolean canFound(GroupType type, Fit fit, boolean openFounding) {
        if (openFounding) {
            return true;
        }
        return switch (type) {
            case PACK -> fit.activeAlpha();
            case CLAN -> fit.vampire();
            case COVEN -> fit.magicUser();
            case BROTHERHOOD -> fit.hunter();
        };
    }
}
