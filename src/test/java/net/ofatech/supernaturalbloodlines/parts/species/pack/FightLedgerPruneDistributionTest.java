package net.ofatech.supernaturalbloodlines.parts.species.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The ledger forgets a hit only once its 10 seconds are over, however sparse the hits are, and one prune never walks the whole ledger. */
public final class FightLedgerPruneDistributionTest {
    private static final long T0 = 1_000_000_000L;

    @BeforeEach
    @AfterEach
    void clean() {
        FightLedger.resetForTest();
    }

    @Test
    void aHitStaysInsideItsWindowWhenOtherHitsCameLongAfter() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        FightLedger.record(a, b, T0);
        // other hits, in later seconds with gaps: each one makes the ledger prune
        FightLedger.record(UUID.randomUUID(), UUID.randomUUID(), T0 + 3_000);
        FightLedger.record(UUID.randomUUID(), UUID.randomUUID(), T0 + 6_000);
        FightLedger.record(UUID.randomUUID(), UUID.randomUUID(), T0 + 9_000);
        assertTrue(FightLedger.struck(a, b, T0 + 9_500), "a 9.5 second old hit was forgotten");
        assertFalse(FightLedger.struck(a, b, T0 + FightLedger.WINDOW_MILLIS + 1), "a hit older than the window still counts");
    }

    @Test
    void aRefreshedHitSurvivesTheBucketOfItsFirstRecord() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        FightLedger.record(a, b, T0);
        FightLedger.record(a, b, T0 + 9_000);
        // the first record's second is long gone; the refresh keeps the row
        FightLedger.record(UUID.randomUUID(), UUID.randomUUID(), T0 + 12_000);
        assertTrue(FightLedger.struck(a, b, T0 + 12_000), "a row refreshed 3 seconds ago was dropped with its first bucket");
    }

    @Test
    void expiredRowsLeaveTheMapsAndAggroAndMeleeRowsAreAmongThem() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        FightLedger.record(a, b, T0);
        FightLedger.noteAggroForTest(a, b, T0);
        FightLedger.noteMeleeForTest(b, a, T0);
        assertEquals(3, FightLedger.sizeForTest(), "one row in each of the three maps");
        FightLedger.record(UUID.randomUUID(), UUID.randomUUID(), T0 + FightLedger.WINDOW_MILLIS + 5_000);
        assertEquals(1, FightLedger.sizeForTest(), "only the newest hit is left: " + FightLedger.sizeForTest());
        assertNull(FightLedger.lastMeleeStriker(b, T0 + 1_000));
    }

    @Test
    void aRowStillInsideItsWindowIsKeptInEveryMap() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        FightLedger.noteAggroForTest(a, b, T0);
        FightLedger.noteMeleeForTest(b, a, T0);
        FightLedger.record(UUID.randomUUID(), UUID.randomUUID(), T0 + 9_000);
        assertTrue(FightLedger.startedIt(a, b, T0 + 9_000), "an aggro row inside the window was dropped");
        assertEquals(a, FightLedger.lastMeleeStriker(b, T0 + 9_000), "a melee row inside the window was dropped");
    }

    @Test
    void onePruneWalksOneSecondOfRecordsNotTheWholeLedger() {
        long max = 0;
        for (int i = 0; i < 8192; i++) {
            FightLedger.record(UUID.randomUUID(), UUID.randomUUID(), T0 + i * 10L);
            max = Math.max(max, FightLedger.lastPruneScannedForTest());
        }
        // 8192 records over 82 s at 100 per second: a prune reads one bucket
        assertTrue(max <= 128, "a prune read " + max + " rows");
        assertTrue(FightLedger.sizeForTest() <= 2_200, "the ledger kept " + FightLedger.sizeForTest() + " rows of the last 10 seconds");
    }
}
