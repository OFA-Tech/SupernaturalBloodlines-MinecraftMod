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

    @Test
    void aFullListGivesUpMarksThatAreNotShownHere() {
        List<String> marks = new ArrayList<>();
        for (int i = 0; i < GuideMarks.MAX; i++) {
            marks.add("e" + i);
        }
        List<String> room = GuideMarks.makeRoom(marks, id -> !id.equals("e5"));
        assertEquals(31, room.size());
        assertFalse(room.contains("e5"));
        assertEquals(32, GuideMarks.toggle(room, "new").size());
        List<String> notFull = marks.subList(0, 10);
        assertEquals(notFull, GuideMarks.makeRoom(notFull, id -> false), "a list with room keeps what it does not show");
    }

    @Test
    void onlyTheOldestHiddenMarkGivesUpItsSlot() {
        List<String> marks = new ArrayList<>();
        for (int i = 0; i < GuideMarks.MAX; i++) {
            marks.add("e" + i);
        }
        List<String> room = GuideMarks.makeRoom(marks, id -> !id.equals("e3") && !id.equals("e7"));
        assertEquals(31, room.size());
        assertFalse(room.contains("e3"), "the oldest hidden one goes");
        assertTrue(room.contains("e7"), "a newer hidden one stays");
        assertEquals(marks, GuideMarks.makeRoom(marks, id -> true), "nothing hidden: unchanged, still full");
        List<String> over = new ArrayList<>(marks);
        over.add("e32");
        over.add("e33");
        List<String> trimmed = GuideMarks.makeRoom(over, id -> !id.endsWith("3") && !id.endsWith("7") && !id.endsWith("9"));
        assertEquals(31, trimmed.size(), "a hand-edited list over the cap gives up as many of the oldest hidden as it takes");
        assertFalse(trimmed.contains("e3") || trimmed.contains("e7") || trimmed.contains("e9"));
        assertTrue(trimmed.contains("e13"));
    }

    @Test
    void aTwinIsRemovedWithItsMark() {
        assertEquals(List.of("moon"), GuideMarks.toggle(List.of("hub", "moon", "hub"), "hub"), "a hand-edited twin must not leave the star stuck on");
    }
}
