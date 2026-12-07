package net.ofatech.supernaturalbloodlines.core.hunter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MagicResistTest {
    @Test
    void aQuarterOfTheMagicGetsThrough() {
        assertEquals(0.75, MagicResist.REDUCTION, 1e-9);
        assertEquals(2.0f, MagicResist.cut(8.0f), 1e-6);
        assertEquals(0f, MagicResist.cut(0f), 1e-6);
    }

    @Test
    void aNegativeAmountIsLeftAlone() {
        assertEquals(-3f, MagicResist.cut(-3f), 1e-6);
    }
}
