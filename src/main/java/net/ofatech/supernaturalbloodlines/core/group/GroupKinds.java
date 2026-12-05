package net.ofatech.supernaturalbloodlines.core.group;

import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypes.Leader;
import net.ofatech.supernaturalbloodlines.core.group.brotherhood.BrotherhoodFit;

/** What kinds a person is, for groups: the same facts for a leader and for a member. Pure. */
public final class GroupKinds {
    private GroupKinds() {
    }

    public static boolean packLike(Leader l) {
        return l.werewolf() || l.species().hybridType();
    }

    public static boolean clanLike(Leader l) {
        return l.vampire() || switch (l.species()) {
            case ORIGINAL, ORIGINAL_HYBRID, HYBRID, TRIBRID, HERETIC, AUGUSTINE -> true;
            default -> false;
        };
    }

    public static boolean covenLike(Leader l) {
        return l.species().witchType();
    }

    public static boolean hunterLike(Leader l) {
        return l.hunter() || l.species() == Species.HUNTER_OF_THE_FIVE || l.species() == Species.POTENTIAL;
    }

    public static boolean plainHuman(Leader l) {
        return BrotherhoodFit.fits(new BrotherhoodFit.Facts(false, l.species(), l.vampire(), l.werewolf(), l.humanLike()));
    }

    public static boolean brotherLike(Leader l) {
        return hunterLike(l) || plainHuman(l);
    }

    /** A race that is none of the four: not human-like, no species, no faction. */
    public static boolean noKind(Leader l) {
        return !packLike(l) && !clanLike(l) && !covenLike(l) && !brotherLike(l);
    }

    /** The types this person personally fits: a pack always, the others by kind. The main is only the first by the fixed order. */
    public static GroupTypeSet fitsOf(Leader l) {
        int mask = GroupTypeSet.bit(GroupType.PACK);
        if (clanLike(l)) {
            mask |= GroupTypeSet.bit(GroupType.CLAN);
        }
        if (covenLike(l)) {
            mask |= GroupTypeSet.bit(GroupType.COVEN);
        }
        if (brotherLike(l)) {
            mask |= GroupTypeSet.bit(GroupType.BROTHERHOOD);
        }
        for (GroupType t : GroupType.values()) {
            if ((mask & GroupTypeSet.bit(t)) != 0) {
                return GroupTypeSet.ofMask(mask, t);
            }
        }
        throw new IllegalStateException();
    }
}
