package net.ofatech.supernaturalbloodlines.shared.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OtherModsGridTest {
    @Test
    void aNarrowPageStillShowsOneBadgePerRow() {
        assertEquals(1, OtherModsGrid.columns(10));
        assertEquals(1, OtherModsGrid.columns(0));
        assertEquals(2, OtherModsGrid.columns(2 * OtherModsGrid.CELL_W));
        assertEquals(2, OtherModsGrid.columns(2 * OtherModsGrid.CELL_W + OtherModsGrid.CELL_W - 1));
    }

    @Test
    void theBadgesFillARowThenWrapAndNeverOverlap() {
        int w = 3 * OtherModsGrid.CELL_W;
        for (int count = 1; count <= 8; count++) {
            for (int i = 0; i < count; i++) {
                Rect a = OtherModsGrid.cell(10, 20, w, i);
                assertTrue(a.x() >= 10 && a.right() <= 10 + w, "badge " + i + " leaves the row: " + a);
                assertTrue(a.w() >= OtherModsGrid.BADGE + 30, "no room for a name beside the badge");
                assertTrue(a.h() >= OtherModsGrid.BADGE, "the cell is lower than its badge");
                for (int j = i + 1; j < count; j++) {
                    assertFalse(a.overlaps(OtherModsGrid.cell(10, 20, w, j)), "badges " + i + " and " + j + " overlap");
                }
            }
            assertTrue(OtherModsGrid.cell(10, 20, w, count - 1).bottom() <= 20 + OtherModsGrid.height(w, count), "the group's height ends above its last badge");
        }
        assertEquals(0, OtherModsGrid.height(w, 0));
        assertEquals(OtherModsGrid.CELL_H, OtherModsGrid.height(w, 3));
        assertEquals(2 * OtherModsGrid.CELL_H, OtherModsGrid.height(w, 4));
    }
}
