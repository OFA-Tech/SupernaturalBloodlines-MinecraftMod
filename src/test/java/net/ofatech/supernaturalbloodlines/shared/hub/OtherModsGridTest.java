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
                assertTrue(a.w() >= OtherModsGrid.PLATE, "the tile is narrower than its ring");
                assertTrue(a.h() >= OtherModsGrid.PLATE + 2 * 9, "no room for two lines of text under the ring");
                for (int j = i + 1; j < count; j++) {
                    assertFalse(a.overlaps(OtherModsGrid.cell(10, 20, w, j)), "badges " + i + " and " + j + " overlap");
                }
            }
            assertTrue(OtherModsGrid.cell(10, 20, w, count - 1).bottom() <= 20 + OtherModsGrid.height(w, count), "the height ends above the last badge");
        }
        assertEquals(0, OtherModsGrid.height(w, 0));
        assertEquals(OtherModsGrid.CELL_H, OtherModsGrid.height(w, 3));
        assertEquals(2 * OtherModsGrid.CELL_H, OtherModsGrid.height(w, 4));
    }

    @Test
    void theArtSitsCentredInsideItsRingAndItsTile() {
        for (int i = 0; i < 4; i++) {
            Rect cell = OtherModsGrid.cell(5, 7, 2 * OtherModsGrid.CELL_W, i);
            Rect icon = OtherModsGrid.icon(cell);
            assertEquals(OtherModsGrid.ICON, icon.w());
            assertEquals(OtherModsGrid.ICON, icon.h());
            assertTrue(icon.inside(cell), "the art leaves its tile");
            Rect ring = new Rect(icon.x() - 2, icon.y() - 2, OtherModsGrid.PLATE, OtherModsGrid.PLATE);
            assertTrue(ring.inside(cell), "the ring leaves its tile");
            assertEquals(cell.x() + (cell.w() - ring.w()) / 2, ring.x(), 1, "the ring is not centred");
        }
    }

    @Test
    void theUsualSetOfSixMenusFitsTwoRowsOnAPageOfThreeTiles() {
        // six menus (Enchanted, Tensura, Vampirism twice, Ascension, Horizons) on a page 200 px wide: two rows, no scrolling for 110 px of height
        assertEquals(3, OtherModsGrid.columns(200));
        assertTrue(OtherModsGrid.height(200, 6) <= 110, "the usual six badges need more than two rows: " + OtherModsGrid.height(200, 6));
    }
}
