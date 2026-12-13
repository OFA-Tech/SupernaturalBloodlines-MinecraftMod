package net.ofatech.supernaturalbloodlines.shared.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The client's flare set holds entity ids, which a new world or a returning player reuses: none may outlive the player or the world it was sent for. */
class FlareStateTest {
    @AfterEach
    void reset() {
        FlareState.clear();
    }

    @Test
    void aPlayerWhoLeavesIsForgottenAndTheOthersKeepTheirFlare() {
        FlareState.set(7, true);
        FlareState.set(9, true);
        FlareState.left(7);
        assertFalse(FlareState.on(7), "a player out of range kept a flare its id could pass to the next entity");
        assertTrue(FlareState.on(9));
        FlareState.left(42);
        assertEquals(1, FlareState.size());
    }

    @Test
    void aLogoutOrAWorldChangeStartsEmpty() {
        FlareState.set(7, true);
        FlareState.set(9, true);
        FlareState.clear();
        assertEquals(0, FlareState.size(), "flares outlived the world they were sent for");
        assertFalse(FlareState.on(9));
        // the server sends a flare still on again; it shows as before
        FlareState.set(9, true);
        assertTrue(FlareState.on(9));
        FlareState.set(9, false);
        assertFalse(FlareState.on(9));
    }
}
