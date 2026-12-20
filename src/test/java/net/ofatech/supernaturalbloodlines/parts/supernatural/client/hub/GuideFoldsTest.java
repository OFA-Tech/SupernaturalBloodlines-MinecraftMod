package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class GuideFoldsTest {
    @Test
    void everyGroupStartsClosedAndStaysOpenOnceOpened() {
        List<String> none = List.of();
        assertFalse(GuideFolds.open(none, "bestiary", "vampirism"));
        List<String> one = GuideFolds.toggle(none, "bestiary", "vampirism");
        assertTrue(GuideFolds.open(one, "bestiary", "vampirism"));
        assertFalse(GuideFolds.open(one, "lore", "vampirism"), "a group is per section");
        assertFalse(GuideFolds.open(one, "bestiary", "minecraft"));
        assertEquals(none, GuideFolds.toggle(one, "bestiary", "vampirism"));
    }

    @Test
    void theOldestKeysGoPastTheCap() {
        List<String> many = new ArrayList<>();
        for (int i = 0; i < GuideFolds.MAX; i++) {
            many.add(GuideFolds.key("bestiary", "mod" + i));
        }
        List<String> out = GuideFolds.toggle(many, "lore", "rules");
        assertEquals(GuideFolds.MAX, out.size());
        assertFalse(out.contains(GuideFolds.key("bestiary", "mod0")));
        assertEquals(GuideFolds.key("lore", "rules"), out.get(out.size() - 1));
    }
}
