package net.ofatech.supernaturalbloodlines.parts.artifacts;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MetalPropertyTest {
    private enum Metal { SILVER, IRON, GOLD, NETHERITE }

    @Test void legacyRingsUseTheSameModelAsMigratedRings() {
        assertEquals(0.2f, MetalProperty.index(null, false));
        assertEquals(0.8f, MetalProperty.index(null, true));
        assertEquals(0.2f, MetalProperty.index(Metal.SILVER, true));
        assertEquals(0.8f, MetalProperty.index(Metal.NETHERITE, false));
    }
}
