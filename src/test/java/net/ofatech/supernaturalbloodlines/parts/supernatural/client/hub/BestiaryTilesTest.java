package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BestiaryTilesTest {
    @Test
    void tilesToARow() {
        assertEquals(4, BestiaryTiles.perRow(180, 40, 4));
        assertEquals(1, BestiaryTiles.perRow(10, 40, 4), "a narrow region still has one");
        assertEquals(BestiaryTiles.MAX_SHOWN, BestiaryTiles.perRow(5000, 40, 4));
    }

    @Test
    void neverMoreThanTwelveWholeTiles() {
        for (int w = 40; w <= 800; w += 7) {
            for (int h = 20; h <= 900; h += 11) {
                int per = BestiaryTiles.perRow(w, 44, 4);
                int pitch = BestiaryTiles.pitch(h, per, 58, 4);
                assertTrue(pitch >= 58);
                assertTrue(BestiaryTiles.wholeRows(h, pitch, 4) * per <= BestiaryTiles.MAX_SHOWN, "w " + w + " h " + h);
            }
        }
    }

    @Test
    void fewerWiderTilesInATallRegion() {
        // the Blood Moon's side region: 8 in a row would be one row 223 tall; 4 in 3 rows are 100 wide, 112 apart
        assertEquals(4, BestiaryTiles.fit(412, 440, 48, 58, 4, 12));
        assertEquals(100, BestiaryTiles.width(412, 4, 4));
        // the Grimoire's page keeps its 4 tiles
        assertEquals(4, BestiaryTiles.fit(230, 255, 44, 56, 4, 12));
    }

    @Test
    void baseTileKeptWhenItFits() {
        assertEquals(54, BestiaryTiles.pitch(150, 4, 54, 4));
    }
}
