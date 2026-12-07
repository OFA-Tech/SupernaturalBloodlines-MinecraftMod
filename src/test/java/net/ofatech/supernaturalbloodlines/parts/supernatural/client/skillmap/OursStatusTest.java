package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.ofatech.supernaturalbloodlines.core.skillmap.LockReason;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeState;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeStatus;
import net.ofatech.supernaturalbloodlines.core.supernatural.SkillRules.Refusal;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubSkills.State;
import org.junit.jupiter.api.Test;

/** What the map draws for one of our skills (this replaces the old book page's NodeKindTest: the states now map to the map's own). */
class OursStatusTest {
    @Test
    void aSkillThePlayerHasIsOwnedAnUnreachableOneIsLockedAndABuyableOneIsAvailable() {
        assertEquals(NodeStatus.OWNED, OursSource.status(State.OWNED, null));
        assertEquals(NodeState.OWNED, OursSource.status(State.COVERED, Refusal.COVERED).state());
        assertEquals(LockReason.COVERED, OursSource.status(State.COVERED, Refusal.COVERED).reason());
        assertEquals(NodeState.LOCKED, OursSource.status(State.DORMANT, null).state());
        assertEquals(LockReason.NOT_YOUR_KIND, OursSource.status(State.DORMANT, null).reason());
        assertEquals(NodeStatus.AVAILABLE, OursSource.status(State.BUYABLE, null));
        assertNull(OursSource.status(State.BUYABLE, null).reason());
    }

    @Test
    void everyRefusalOfALockedSkillHasAReasonTheMapKnows() {
        assertEquals(LockReason.RUNG, OursSource.status(State.LOCKED, Refusal.RUNG).reason());
        assertEquals(LockReason.QUEST, OursSource.status(State.LOCKED, Refusal.QUEST).reason());
        assertEquals(LockReason.POINTS, OursSource.status(State.LOCKED, Refusal.SP).reason());
        assertEquals(LockReason.GHOUL_FROZEN, OursSource.status(State.LOCKED, Refusal.GHOUL_FROZEN).reason());
        assertEquals(LockReason.PARENT, OursSource.status(State.LOCKED, Refusal.PREREQUISITE).reason());
        for (Refusal r : Refusal.values()) {
            assertEquals(NodeState.LOCKED, OursSource.status(State.LOCKED, r).state(), r.name());
        }
    }
}
