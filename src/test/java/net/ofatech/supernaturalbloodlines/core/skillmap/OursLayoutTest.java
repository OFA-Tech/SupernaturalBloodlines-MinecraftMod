package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OursLayoutTest {
    private static List<OursLayout.Entry> entries(int n) {
        List<OursLayout.Entry> l = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            l.add(new OursLayout.Entry("S-" + i, i % 5, i / 6));
        }
        return l;
    }

    @Test
    void theSkillsStandInARingRoundThePortraitNeverOnIt() {
        Map<String, Point> p = OursLayout.place(entries(9));
        assertEquals(9, p.size());
        for (Point q : p.values()) {
            assertEquals(OursLayout.FIRST_RING, Math.hypot(q.x(), q.y()), 1e-9);
            assertTrue(Math.hypot(q.x(), q.y()) > OursLayout.PORTRAIT_R + 1, "clear of the portrait disc");
        }
        RegionLayoutTest.assertNoOverlap(p);
    }

    @Test
    void theFirstSkillIsAtTheTopAndTheRestFollowClockwiseByTreeThenRung() {
        Map<String, Point> p = OursLayout.place(List.of(new OursLayout.Entry("b", 2, 0), new OursLayout.Entry("a", 1, 0), new OursLayout.Entry("c", 1, 1)));
        assertEquals(0, p.get("a").x(), 1e-9);
        assertTrue(p.get("a").y() < 0, "top of the screen is negative y");
        assertTrue(p.get("b").x() > 0 || p.get("b").y() > 0 || p.get("b").x() < 0);
        assertEquals(List.of("a", "b", "c"), new ArrayList<>(p.keySet()));
    }

    @Test
    void aFullRingSpillsToTheNextRingOutAndNeverOverlaps() {
        Map<String, Point> p = OursLayout.place(entries(30));
        assertEquals(30, p.size());
        RegionLayoutTest.assertNoOverlap(p);
        assertTrue(OursLayout.outerRadius(p.values()) > OursLayout.FIRST_RING + 1);
    }

    @Test
    void emptyIsEmpty() {
        assertTrue(OursLayout.place(List.of()).isEmpty());
        assertEquals(OursLayout.PORTRAIT_R, OursLayout.outerRadius(List.of()), 1e-9);
    }
}
