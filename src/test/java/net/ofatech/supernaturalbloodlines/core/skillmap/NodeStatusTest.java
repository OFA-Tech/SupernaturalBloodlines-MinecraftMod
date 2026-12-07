package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class NodeStatusTest {
    @Test
    void everyVampirismResultMapsToAStateAndReason() {
        assertEquals(NodeStatus.AVAILABLE, NodeStatus.ofResult("OK"));
        assertEquals(NodeStatus.OWNED, NodeStatus.ofResult("ALREADY_ENABLED"));
        assertEquals(LockReason.POINTS, NodeStatus.ofResult("NO_POINTS").reason());
        assertEquals(LockReason.PARENT, NodeStatus.ofResult("PARENT_NOT_ENABLED").reason());
        assertEquals(LockReason.OTHER_IN_NODE, NodeStatus.ofResult("OTHER_NODE_SKILL").reason());
        assertEquals(LockReason.EXCLUSIVE, NodeStatus.ofResult("LOCKED_BY_OTHER_NODE").reason());
        assertEquals(LockReason.OBLIVION, NodeStatus.ofResult("LOCKED_BY_PLAYER_STATE").reason());
        assertEquals(LockReason.LORD_LEVEL, NodeStatus.ofResult("NOT_FOUND").reason());
        assertEquals(NodeState.LOCKED, NodeStatus.ofResult("SOMETHING_NEW").state());
        assertNull(NodeStatus.ofResult("OK").reason());
        for (String r : List.of("OK", "ALREADY_ENABLED", "NO_POINTS", "PARENT_NOT_ENABLED", "NOT_FOUND", "OTHER_NODE_SKILL", "LOCKED_BY_OTHER_NODE", "LOCKED_BY_PLAYER_STATE")) {
            assertEquals(r.equals("OK") || r.equals("ALREADY_ENABLED") ? null : "locked", r.equals("OK") || r.equals("ALREADY_ENABLED") ? null : NodeStatus.ofResult(r).state().name().toLowerCase());
        }
    }
}
