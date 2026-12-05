package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PassAsHumanTest {
    @Test
    void humanFormPasses() {
        assertTrue(PassAsHuman.looksHuman(false, Form.HUMAN));
    }

    @Test
    void aHumanLikeRacePassesInTrueForm() {
        assertTrue(PassAsHuman.looksHuman(true, Form.TRUE));
    }

    @Test
    void aMonsterInTrueFormDoesNot() {
        assertFalse(PassAsHuman.looksHuman(false, Form.TRUE));
    }
}
