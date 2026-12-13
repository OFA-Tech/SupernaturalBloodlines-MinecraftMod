package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank;
import org.junit.jupiter.api.Test;

/** The Home rank chip is a symbol only: alpha, beta, omega, a ringed alpha for a True Alpha, each in its Teen Wolf eye colour. */
class RankChipTest {
    private static final int GOLD = 0xFFFFC21A;
    private static final int RED = 0xFFFF1E1E;
    private static final int BLUE = 0xFF1EA8FF;

    @Test
    void eachRankHasItsGreekSymbol() {
        assertEquals("\u03B1", BookPackPage.rankGlyph(Rank.ALPHA));
        assertEquals("\u03B2", BookPackPage.rankGlyph(Rank.BETA));
        assertEquals("\u03A9", BookPackPage.rankGlyph(Rank.OMEGA));
        assertEquals("\u03B1", BookPackPage.rankGlyph(Rank.TRUE_ALPHA), "a True Alpha's alpha, ringed");
        assertEquals("", BookPackPage.rankGlyph(Rank.NONE));
    }

    @Test
    void theColourIsTheRanksTeenWolfEyeColour() {
        assertEquals(GOLD, BookPackPage.rankInk(Rank.OMEGA, false));
        assertEquals(GOLD, BookPackPage.rankInk(Rank.BETA, false));
        assertEquals(BLUE, BookPackPage.rankInk(Rank.BETA, true), "a wolf that killed an innocent");
        assertEquals(RED, BookPackPage.rankInk(Rank.ALPHA, false));
        assertEquals(RED, BookPackPage.rankInk(Rank.ALPHA, true), "an Alpha stays red");
        assertEquals(RED, BookPackPage.rankInk(Rank.TRUE_ALPHA, false));
    }

    @Test
    void onlyATrueAlphaIsRingedAndTheRingIsGold() {
        assertEquals(GOLD, BookPackPage.rankRing(Rank.TRUE_ALPHA));
        for (Rank r : new Rank[] {Rank.NONE, Rank.OMEGA, Rank.BETA, Rank.ALPHA}) {
            assertEquals(0, BookPackPage.rankRing(r), r.name());
        }
    }
}
