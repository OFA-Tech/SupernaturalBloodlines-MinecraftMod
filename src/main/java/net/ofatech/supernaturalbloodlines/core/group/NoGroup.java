package net.ofatech.supernaturalbloodlines.core.group;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypes.Leader;

/**
 * What a player in no group is shown (R476): the kinds they would lead, which give the tab, its icon and the page; a player who would lead none keeps the
 * general Groups page. The kinds are the ones the leader's own facts give (as for a group), less those the server has switched off and a pack where
 * Werewolves is absent or the player is no wolf. Pure; says nothing about anybody else.
 */
public final class NoGroup {
    private NoGroup() {
    }

    /**
     * @param founder whether the server lets this player found a group now (the founding gate)
     * @return a view with the led kinds as its types and fit mask, or the general view whose types are the kinds the player could join and whose fit mask is empty
     */
    public static GroupView view(Leader facts, boolean founder, int enabledMask, boolean werewolves, boolean multi) {
        GroupTypeSet derived = multi ? GroupTypes.setOf(facts) : GroupTypeSet.single(GroupTypes.of(facts));
        int led = derived.mask() & enabledMask & GroupTypeSet.ALL;
        if (!werewolves || !GroupKinds.packLike(facts)) {
            led &= ~GroupTypeSet.bit(GroupType.PACK);
        }
        if (led == 0) {
            return GroupView.general(GroupKinds.fitsOf(facts));
        }
        GroupType main = (led & GroupTypeSet.bit(derived.main())) != 0 ? derived.main() : first(led);
        return new GroupView(GroupTypeSet.ofMask(led, main), false, founder ? GroupView.LEADER : GroupView.NOT_IN, "", 0, List.of(), (byte) led, (byte) 0);
    }

    /** The viewer is in no group and would lead no kind: the page, tab and icon say "Groups". */
    public static boolean general(GroupView v) {
        return !v.hasGroup() && v.viewerRank() != GroupView.LEADER && v.fitMask() == 0;
    }

    private static GroupType first(int mask) {
        for (GroupType t : GroupType.values()) {
            if ((mask & GroupTypeSet.bit(t)) != 0) {
                return t;
            }
        }
        throw new IllegalArgumentException("empty mask");
    }
}
