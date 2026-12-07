package net.ofatech.supernaturalbloodlines.core.skillmap;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class NodeIdsTest {
    @Test
    void foreignIdsRoundTripAndOursStayPlain() {
        String id = NodeIds.foreign("vampirism:lord_speed", Region.WEREWOLF);
        assertEquals("vampirism:lord_speed#werewolf", id);
        assertEquals("vampirism:lord_speed", NodeIds.skillOf(id));
        assertEquals(Region.WEREWOLF, NodeIds.regionOf(id));
        assertEquals("S-VAM-4", NodeIds.skillOf("S-VAM-4"));
        assertNull(NodeIds.regionOf("S-VAM-4"));
        assertNull(NodeIds.regionOf("x#nowhere"));
    }

    @Test
    void qualifyRenamesEverySkillOfAShape() {
        ShapeNode s = NodeIds.qualify(new ShapeNode("n", java.util.List.of("a:b"), java.util.List.of(new ShapeNode("m", java.util.List.of("c:d", "e:f"), java.util.List.of()))), Region.HUNTER);
        assertEquals(java.util.List.of("a:b#hunter"), s.skills());
        assertEquals(java.util.List.of("c:d#hunter", "e:f#hunter"), s.children().get(0).skills());
    }
}
