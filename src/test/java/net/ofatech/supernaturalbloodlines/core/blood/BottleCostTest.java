package net.ofatech.supernaturalbloodlines.core.blood;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** R830: an Original bottles their blood for more than half of a full bar. */
class BottleCostTest {
    @Test
    void theCostIsMoreThanHalfOfTheBar() {
        assertEquals(11, BottleCost.of(20));
        assertEquals(10, BottleCost.of(18));
        assertEquals(9, BottleCost.of(15));
        assertEquals(2, BottleCost.of(1));
        for (int max = 1; max <= 40; max++) {
            assertTrue(BottleCost.of(max) * 2 > max, "not more than half of " + max);
        }
    }

    @Test
    void youNeedTheCostAndNothingLess() {
        assertTrue(BottleCost.enough(11, 20));
        assertFalse(BottleCost.enough(10, 20));
        assertTrue(BottleCost.enough(20, 20));
        assertFalse(BottleCost.enough(0, 20));
    }
}
