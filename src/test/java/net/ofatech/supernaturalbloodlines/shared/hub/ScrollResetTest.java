package net.ofatech.supernaturalbloodlines.shared.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ScrollResetTest {
    @Test
    void openingAnotherChapterOrBookScrollsTheRegionBackToTheTop() {
        ScrollKeys keys = new ScrollKeys();
        assertFalse(keys.opened("side", "bosses"), "the first chapter shown starts at the top anyway");
        assertFalse(keys.opened("side", "bosses"), "the same chapter frame after frame keeps its scroll");
        assertTrue(keys.opened("side", "quests"), "another chapter goes back to the top");
        assertTrue(keys.opened("side", "diaries|vampirism:book"), "a book opened inside Diaries too");
        assertTrue(keys.opened("side", "diaries|null"), "and back to the list");
        assertFalse(keys.opened("main", "list"), "regions are apart");
        keys.clear();
        assertFalse(keys.opened("side", "bosses"), "a page change forgets them: its scroll was cleared already");
    }

    @Test
    void theScrollNeverPassesTheEndOfTheContent() {
        // a viewport from 40 to 200 scrolled 500 down a long chapter; a short chapter (40 px of text) is drawn with that stale offset
        int clipTop = 40;
        int clipBottom = 200;
        int stale = 500;
        int shortEnd = clipTop - stale + 40;
        assertEquals(0, ScrollHint.maxScroll(shortEnd, stale, clipBottom), "a short chapter cannot scroll");
        assertEquals(300, ScrollHint.maxScroll(clipTop - stale + 460, stale, clipBottom), "a long one scrolls to its last line, no further");
        // the old Grimoire Guide gave the region's own bottom as the end: the stale offset became content and could never shrink
        int regionBottom = 210;
        assertTrue(ScrollHint.maxScroll(regionBottom, stale, clipBottom) >= stale, "the bug: the region's bottom keeps any offset");
        int pinned = Math.max(shortEnd, ScrollHint.floor(clipBottom, stale));
        assertEquals(0, ScrollHint.maxScroll(pinned, stale, clipBottom), "the fix: the floor in drawing coordinates keeps nothing");
    }

    @Test
    void aRowHalfAboveTheClipIsNotDrawn() {
        assertTrue(ScrollHint.rowWhole(40, 12, 40, 200));
        assertFalse(ScrollHint.rowWhole(34, 12, 40, 200), "half under the top edge");
        assertFalse(ScrollHint.rowWhole(190, 12, 40, 200), "half under the bottom edge");
    }
}
