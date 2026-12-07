package net.ofatech.supernaturalbloodlines.shared.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class PingMapRuleTest {
    private static final Set<String> HIDDEN = Set.of("Pablo");

    @Test
    void aPingWaypointNamedAfterAHiddenAuthorIsMadeAnonymous() {
        assertTrue(PingMapRule.anonymise("P", true, "Pablo", HIDDEN));
    }

    @Test
    void aPingFromAShownAuthorKeepsItsName() {
        assertFalse(PingMapRule.anonymise("P", true, "Maria", HIDDEN));
    }

    @Test
    void theViewersOwnWaypointsAreNeverTouched() {
        assertFalse(PingMapRule.anonymise("P", false, "Pablo", HIDDEN), "a saved waypoint the viewer made named like a hidden player");
        assertFalse(PingMapRule.anonymise("X", true, "Pablo", HIDDEN), "a temporary waypoint of another add-on");
    }

    @Test
    void nobodyHiddenMeansNothingToDo() {
        assertFalse(PingMapRule.anonymise("P", true, "Pablo", Set.of()));
    }

    @Test
    void aNullNameOrInitialsIsSafe() {
        assertFalse(PingMapRule.anonymise(null, true, "Pablo", HIDDEN));
        assertFalse(PingMapRule.anonymise("P", true, null, HIDDEN));
    }

    @Test
    void theAnonymousNameIsNotAPlayersName() {
        assertEquals("Ping", PingMapRule.ANON_NAME);
    }
}
