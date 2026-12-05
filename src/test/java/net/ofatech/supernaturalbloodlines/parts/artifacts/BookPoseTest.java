package net.ofatech.supernaturalbloodlines.parts.artifacts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

class BookPoseTest {
    @Test
    void theBookHangsAtTheLeftHipAtHalfSize() {
        assertTrue(BookPose.X > 0, "the wearer's left is +x in the body part's space");
        assertEquals(0.5f, BookPose.SCALE);
    }

    @Test
    void nothingIsDrawnForAnInvisibleOrSpectatingWearerOrAHiddenTorso() {
        assertTrue(BookPose.drawn(false, false, true));
        assertFalse(BookPose.drawn(true, false, true));
        assertFalse(BookPose.drawn(false, true, true));
        assertFalse(BookPose.drawn(false, false, false));
    }

    @Test
    void theCharmSlotIsOnThePlayerAndTheTagsExistForBothApis() {
        String player = SourceTree.read("src/main/resources/data/supernaturalbloodlines/curios/entities/player.json");
        assertTrue(player.contains("\"charm\"") && player.contains("\"ring\""), player);
        for (String api : new String[] {"curios", "accessories"}) {
            String tag = SourceTree.read("src/main/resources/data/" + api + "/tags/item/charm.json");
            assertTrue(tag.contains("modopedia:book"), api + " has no charm tag for the book");
        }
    }
}
