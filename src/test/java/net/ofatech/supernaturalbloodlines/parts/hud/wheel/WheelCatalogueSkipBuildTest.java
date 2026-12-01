package net.ofatech.supernaturalbloodlines.parts.hud.wheel;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression test for Plan 24 Phase 3 Task 3.4: WheelCatalogue revision-based dirty tracking.
 * Asserts that builds() doesn't increment when revision is unchanged.
 */
class WheelCatalogueSkipBuildTest {

    @Test
    void revisionCounterExists() {
        // Verify the revision counter is accessible
        int rev = WheelCatalogue.getRevision();
        assertTrue(rev >= 0, "Revision should be non-negative");
    }

    @Test
    void buildIfChangedReturnsNullWhenUnchanged() {
        // the revision matches, so no player is read (null is safe) and nothing is built
        int before = WheelCatalogue.builds();
        assertNull(WheelCatalogue.buildIfChanged(null, WheelCatalogue.getRevision()));
        assertEquals(before, WheelCatalogue.builds(), "a build ran although the revision was unchanged");

    }
}