package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class SkinChangesTest {
    private final UUID alex = UUID.randomUUID();
    private final UUID steve = UUID.randomUUID();

    @Test
    void theFirstSightingIsNotAChangeAndANewSkinIs() {
        SkinChanges seen = new SkinChanges();
        assertFalse(seen.changed(alex, "skins/a"), "a first sighting cleared the caches");
        assertFalse(seen.changed(alex, "skins/a"), "the same skin cleared the caches");
        assertTrue(seen.changed(alex, "skins/b"), "a /skin change was missed");
        assertFalse(seen.changed(alex, "skins/b"));
        assertTrue(seen.changed(alex, "skins/a"), "changing back was missed");
    }

    @Test
    void eachPlayerIsTrackedOnItsOwnAndForgettingStartsAgain() {
        SkinChanges seen = new SkinChanges();
        seen.changed(alex, "skins/a");
        assertFalse(seen.changed(steve, "skins/b"), "another player's skin counted as alex's change");
        seen.forget(alex);
        assertFalse(seen.changed(alex, "skins/c"), "a player seen again after leaving counted as a change");
        seen.forget(null);
        assertEquals(0, seen.size());
    }
}
