package net.ofatech.supernaturalbloodlines.core.moon;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

/** Every rite named as a big rite (R877) has its rite file: a rename in the data breaks the discount silently, so it breaks here. */
class CelestialPowerDataTest {
    @Test
    void everyBigRiteHasARiteFile() {
        for (String id : CelestialPower.BIG_RITES) {
            String path = "/data/supernaturalbloodlines/enchanted/circle_magic/rite/" + id.substring("supernaturalbloodlines:".length()) + ".json";
            assertNotNull(CelestialPowerDataTest.class.getResource(path), id + " has no rite file at " + path);
        }
    }
}
