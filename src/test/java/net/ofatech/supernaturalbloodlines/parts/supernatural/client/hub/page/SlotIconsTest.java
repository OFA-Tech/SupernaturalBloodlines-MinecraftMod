package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import org.junit.jupiter.api.Test;

/** The compact gallery's slot icons: one of ours for every slot, 12 x 12, in the three greys, no two alike. */
class SlotIconsTest {
    @Test
    void everySlotHasItsOwnTwelveByTwelveIcon() {
        Set<List<String>> seen = new HashSet<>();
        for (Slot s : Slot.values()) {
            List<String> rows = SlotIcons.rows(s);
            assertEquals(SlotIcons.SIZE, rows.size(), s + " rows");
            for (String row : rows) {
                assertEquals(SlotIcons.SIZE, row.length(), s + " row " + row);
                assertTrue(row.chars().allMatch(ch -> ".#o+".indexOf(ch) >= 0), s + " has a pixel that is no grey: " + row);
            }
            assertTrue(String.join("", rows).contains("#"), s + " has no outline");
            assertTrue(seen.add(rows), s + " looks like another slot's icon");
        }
    }

    @Test
    void theGreysAreShadesOfTheTint() {
        assertEquals(0x000000, SlotIcons.shade(0xFF8040, 0));
        assertEquals(0xFF8040, SlotIcons.shade(0xFF8040, 100));
        assertNotEquals(SlotIcons.shade(0xFF8040, 40), SlotIcons.shade(0xFF8040, 78));
    }
}
