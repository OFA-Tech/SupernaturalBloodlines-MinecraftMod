package net.ofatech.supernaturalbloodlines.core.skillmap;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapSearchTest {
    @Test
    void blankMatchesEverything() {
        assertTrue(MapSearch.matches("", "x"));
        assertTrue(MapSearch.matches("   ", "x"));
        assertTrue(MapSearch.matches(null, "x"));
    }

    @Test
    void matchesPartsCaseInsensitivelyInAnyText() {
        assertTrue(MapSearch.matches("REGEN", "Night Vision", "Vampire Regeneration"));
        assertTrue(MapSearch.matches("vampirism", "x", "Vampirism skill"));
    }

    @Test
    void noMatchAndNullTexts() {
        assertFalse(MapSearch.matches("fire", "ice", null));
    }
}
