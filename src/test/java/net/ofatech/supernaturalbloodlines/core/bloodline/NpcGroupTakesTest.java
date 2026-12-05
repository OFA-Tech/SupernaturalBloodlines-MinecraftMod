package net.ofatech.supernaturalbloodlines.core.bloodline;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypeSet;
import org.junit.jupiter.api.Test;

class NpcGroupTakesTest {
    @Test
    void groupTakesTable() {
        int taken = 0;
        for (int mask = 1; mask <= 15; mask++) {
            for (GroupType main : GroupType.values()) {
                if ((mask & GroupTypeSet.bit(main)) == 0) {
                    continue;
                }
                GroupTypeSet set = GroupTypeSet.ofMask(mask, main);
                for (boolean witchLike : new boolean[] {false, true}) {
                    for (boolean on : new boolean[] {false, true}) {
                        boolean expected = set.has(GroupType.PACK) || (set.has(GroupType.COVEN) && witchLike && on);
                        assertEquals(expected, NpcRules.groupTakes(set, witchLike, on), set.ids() + " " + witchLike + " " + on);
                        taken += expected ? 1 : 0;
                    }
                }
            }
        }
        assertEquals(true, taken > 0);
    }

    @Test
    void aClanAndABrotherhoodTakeNone() {
        assertEquals(false, NpcRules.groupTakes(GroupTypeSet.single(GroupType.CLAN), true, true));
        assertEquals(false, NpcRules.groupTakes(GroupTypeSet.single(GroupType.BROTHERHOOD), true, true));
        assertEquals(true, NpcRules.groupTakes(GroupTypeSet.single(GroupType.PACK), false, false));
        assertEquals(true, NpcRules.groupTakes(GroupTypeSet.of(GroupType.COVEN, GroupType.CLAN), true, true));
    }
}
