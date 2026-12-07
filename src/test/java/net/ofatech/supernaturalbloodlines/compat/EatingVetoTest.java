package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertFalse;

import net.ofatech.supernaturalbloodlines.shared.supernatural.EatingVeto;
import org.junit.jupiter.api.Test;

/** The registry of "this player is not fed this food" (R662). What a player is denied is in the GameTests (they need a player); the unit side is who is never asked. */
class EatingVetoTest {
    @Test
    void aVetoThatDeniesEverythingNeverReachesACreatureThatIsNotAPlayer() {
        EatingVeto.register((p, food) -> true);
        assertFalse(EatingVeto.denied(null, null), "nothing is a player here, so nothing is denied");
    }
}
