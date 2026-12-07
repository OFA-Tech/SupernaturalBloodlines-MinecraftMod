package net.ofatech.supernaturalbloodlines.core.hunter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.boss.ElixirRules;
import org.junit.jupiter.api.Test;

class EightLivesTest {
    @Test
    void sevenDeathsReviveAndTheEighthIsFinal() {
        int left = EightLives.START;
        int revives = 0;
        while (EightLives.revives(left)) {
            left = EightLives.after(left);
            revives++;
        }
        assertEquals(7, revives);
        assertEquals(1, left);
        assertTrue(EightLives.isFinal(left));
    }

    @Test
    void someoneWithNoLivesIsNeitherRevivedNorFinal() {
        assertFalse(EightLives.revives(0));
        assertFalse(EightLives.isFinal(0));
        assertFalse(EightLives.holds(0));
        assertTrue(EightLives.holds(8));
    }

    @Test
    void theBonusGrowsWithEveryLifeUsed() {
        assertEquals(0, EightLives.used(8));
        assertEquals(7, EightLives.used(1));
        assertEquals(0.06 * 3, EightLives.attackBonus(3), 1e-9);
        assertEquals(0.02 * 3, EightLives.speedBonus(3), 1e-9);
        assertEquals(2.0 * 3, EightLives.healthBonus(3), 1e-9);
        assertEquals(0, EightLives.attackBonus(0), 1e-9);
    }

    @Test
    void onlyAnOrdinaryDeathIsSaved() {
        assertTrue(EightLives.saves(ElixirRules.Kind.OTHER));
        for (ElixirRules.Kind kind : ElixirRules.Kind.values()) {
            if (kind != ElixirRules.Kind.OTHER) {
                assertFalse(EightLives.saves(kind), kind.toString());
            }
        }
    }
}
