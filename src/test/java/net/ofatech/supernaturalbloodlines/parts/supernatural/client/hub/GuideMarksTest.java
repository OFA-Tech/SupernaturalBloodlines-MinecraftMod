package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class GuideMarksTest {
    @Test
    void toggleAddsAndRemoves() {
        List<String> marks = GuideMarks.toggle(List.of("hub"), "moon");
        assertEquals(List.of("hub", "moon"), marks);
        assertEquals(List.of("moon"), GuideMarks.toggle(marks, "hub"));
        assertEquals(List.of("hub", "moon"), marks, "the list given is not changed");
    }

    @Test
    void refusesPast32() {
        List<String> marks = new ArrayList<>();
        for (int i = 0; i < GuideMarks.MAX; i++) {
            marks = GuideMarks.toggle(marks, "e" + i);
        }
        assertEquals(32, marks.size());
        assertTrue(GuideMarks.full(marks));
        assertEquals(marks, GuideMarks.toggle(marks, "one_more"));
        List<String> less = GuideMarks.toggle(marks, "e0");
        assertFalse(GuideMarks.full(less), "a full list can still drop a mark");
        assertEquals(31, less.size());
    }
}
