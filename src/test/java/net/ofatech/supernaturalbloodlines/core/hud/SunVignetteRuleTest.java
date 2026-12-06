package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import org.junit.jupiter.api.Test;

class SunVignetteRuleTest {
    private static final EnumSet<Species> MIXED = EnumSet.of(Species.HYBRID, Species.TRIBRID, Species.ORIGINAL_HYBRID);

    @Test
    void aSunRingHidesItForEverySpecies() {
        for (Species s : Species.values()) {
            assertTrue(SunVignetteRule.hidden(s, true), s + " wearing a Sun Ring still sees the vignette");
        }
    }

    @Test
    void hybridsAndTribridsNeverSeeItRingOrNot() {
        for (Species s : MIXED) {
            assertTrue(SunVignetteRule.hidden(s, false), s + " sees the vignette");
        }
    }

    @Test
    void everyoneElseWithoutARingKeepsIt() {
        for (Species s : Species.values()) {
            if (!MIXED.contains(s)) {
                assertFalse(SunVignetteRule.hidden(s, false), s + " lost the vignette without a ring");
            }
        }
    }
}
