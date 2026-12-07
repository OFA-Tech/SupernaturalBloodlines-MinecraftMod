package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CreditsLayoutTest {
    private static final List<Integer> NAMED = List.of(60, 70, 80);
    private static final List<Integer> COMPACT = List.of(20, 20, 20);

    @Test
    void namesWhenTheWholeStripFits() {
        // 60 + 70 + 80 + 2 gaps of 10 = 230
        CreditsLayout.Result r = CreditsLayout.choose(230, 10, NAMED, COMPACT);
        assertEquals(CreditsLayout.Mode.NAMES, r.mode());
        assertEquals(NAMED, r.widths());
    }

    @Test
    void compactWhenOnePixelShort() {
        CreditsLayout.Result r = CreditsLayout.choose(229, 10, NAMED, COMPACT);
        assertEquals(CreditsLayout.Mode.COMPACT, r.mode());
        assertEquals(COMPACT, r.widths());
    }

    @Test
    void neverDropsAKindEvenWhenNothingFits() {
        for (int maxW : new int[] {0, 1, 10, 50, 229, 230, 1000}) {
            assertEquals(3, CreditsLayout.choose(maxW, 10, NAMED, COMPACT).widths().size());
        }
    }

    @Test
    void emptyStripIsNames() {
        assertEquals(CreditsLayout.Mode.NAMES, CreditsLayout.choose(0, 10, List.of(), List.of()).mode());
    }
}
