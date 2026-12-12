package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank;
import org.junit.jupiter.api.Test;

class WolfEyeColourTest {
    @Test
    void omegaAndBetaAreGold() {
        assertEquals(WolfEyeColour.GOLD, WolfEyeColour.of(Rank.OMEGA, false).core());
        assertEquals(WolfEyeColour.GOLD, WolfEyeColour.of(Rank.BETA, false).core());
        assertEquals(WolfEyeColour.GOLD, WolfEyeColour.of(Rank.NONE, false).core(), "a wolf with no pack is gold too");
    }

    @Test
    void anAlphaIsRed() {
        assertEquals(WolfEyeColour.RED, WolfEyeColour.of(Rank.ALPHA, false).core());
    }

    @Test
    void killingAnInnocentTurnsGoldBlue() {
        assertEquals(WolfEyeColour.BLUE, WolfEyeColour.of(Rank.BETA, true).core());
        assertEquals(WolfEyeColour.BLUE, WolfEyeColour.of(Rank.OMEGA, true).core());
        assertEquals(WolfEyeColour.BLUE, WolfEyeColour.of(Rank.NONE, true).core());
    }

    @Test
    void anAlphaStaysRedAfterAKill() {
        assertEquals(WolfEyeColour.RED, WolfEyeColour.of(Rank.ALPHA, true).core());
        assertEquals(WolfEyeColour.RED, WolfEyeColour.of(Rank.TRUE_ALPHA, true).core());
    }

    @Test
    void aTrueAlphaIsRedWithAGoldRing() {
        WolfEyeColour.Colour c = WolfEyeColour.of(Rank.TRUE_ALPHA, false);
        assertEquals(WolfEyeColour.RED, c.core());
        assertEquals(WolfEyeColour.GOLD, c.rim());
    }

    @Test
    void anOrdinaryRimIsTheSameHueDarker() {
        for (Rank r : new Rank[] {Rank.BETA, Rank.ALPHA}) {
            WolfEyeColour.Colour c = WolfEyeColour.of(r, false);
            assertNotEquals(c.core(), c.rim());
            for (int shift : new int[] {16, 8, 0}) {
                int core = c.core() >> shift & 0xFF;
                int rim = c.rim() >> shift & 0xFF;
                assertTrue(rim <= core && rim >= core * 7 / 10, r + " channel " + shift);
            }
        }
    }

    @Test
    void theRankIsReadOffTheWolfState() {
        WolfState alpha = WolfState.NONE.toBuilder().rank(Rank.ALPHA).build();
        assertEquals(WolfEyeColour.RED, WolfEyeColour.of(alpha).core());
        assertEquals(WolfEyeColour.GOLD, WolfEyeColour.of(WolfState.NONE).core());
    }

    @Test
    void theColoursAreTheTeenWolfOnes() {
        assertEquals(0xFFC21A, WolfEyeColour.GOLD);
        assertEquals(0xFF1E1E, WolfEyeColour.RED);
        assertEquals(0x1EA8FF, WolfEyeColour.BLUE);
    }

    @Test
    void everyEyeTypeBelongsToOneOfThreeShapes() {
        int[] seen = new int[WolfEyeShapes.COUNT];
        for (int type = 0; type < 9; type++) {
            seen[WolfEyeShapes.shape(type)]++;
        }
        assertEquals(3, seen[0]);
        assertEquals(3, seen[1]);
        assertEquals(3, seen[2]);
        for (int shape = 0; shape < WolfEyeShapes.COUNT; shape++) {
            assertEquals(shape, WolfEyeShapes.shape(WolfEyeShapes.typeOf(shape)), "a stored shape reads back as itself");
        }
        assertEquals(WolfEyeShapes.SMALL, WolfEyeShapes.shape(99));
    }
}
