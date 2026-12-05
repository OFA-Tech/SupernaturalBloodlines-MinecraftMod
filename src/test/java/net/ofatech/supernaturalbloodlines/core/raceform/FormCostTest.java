package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FormCostTest {
    @Test
    void tiersDoubleAndSlowDoubles() {
        assertEquals(1000, FormCost.ep(1000, 1, false));
        assertEquals(2000, FormCost.ep(1000, 2, false));
        assertEquals(4000, FormCost.ep(1000, 3, false));
        assertEquals(2000, FormCost.ep(1000, 1, true));
        assertEquals(8000, FormCost.ep(1000, 3, true));
    }

    @Test
    void anUnknownTierCountsAsOne() {
        assertEquals(1000, FormCost.ep(1000, 0, false));
        assertEquals(1000, FormCost.ep(1000, 9, false));
    }
}
