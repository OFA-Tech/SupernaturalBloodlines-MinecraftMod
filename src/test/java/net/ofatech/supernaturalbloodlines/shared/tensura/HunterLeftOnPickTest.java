package net.ofatech.supernaturalbloodlines.shared.tensura;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class HunterLeftOnPickTest {
    @Test
    void aMarkIsSeenOnceInTheSameTick() {
        UUID p = UUID.randomUUID();
        HunterLeftOnPick.mark(p, 100);
        assertTrue(HunterLeftOnPick.consume(p, 100));
        assertFalse(HunterLeftOnPick.consume(p, 100), "used up");
    }

    @Test
    void aMarkFromAnEarlierTickIsStale() {
        UUID p = UUID.randomUUID();
        HunterLeftOnPick.mark(p, 100);
        assertFalse(HunterLeftOnPick.consume(p, 101));
    }

    @Test
    void noMarkIsNoHunter() {
        assertFalse(HunterLeftOnPick.consume(UUID.randomUUID(), 5));
    }
}
