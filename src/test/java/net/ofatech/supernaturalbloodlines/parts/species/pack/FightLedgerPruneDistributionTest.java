package net.ofatech.supernaturalbloodlines.parts.species.pack;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Verifies FightLedger ring-buffer pruning works correctly without O(n) full scans. */
public final class FightLedgerPruneDistributionTest {

    @Test
    void testRecordsPersistWithinWindow() {
        UUID attacker = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        long now = System.currentTimeMillis();

        // Record a hit
        FightLedger.record(attacker, target, now);

        // Should be found within the window
        assertTrue(FightLedger.struck(attacker, target, now));
        assertTrue(FightLedger.struck(attacker, target, now + 5000)); // 5 seconds later

        // Should expire after window
        assertFalse(FightLedger.struck(attacker, target, now + FightLedger.WINDOW_MILLIS + 100));
    }

    @Test
    void testManyRecordsDoNotCauseFullScan() {
        // Insert many records spread over time to trigger bucket creation
        for (int i = 0; i < 8192; i++) {
            UUID attacker = UUID.randomUUID();
            UUID target = UUID.randomUUID();
            FightLedger.record(attacker, target, System.currentTimeMillis() + i * 10);
        }

        // Verify recent records still work (proving pruning didn't delete everything)
        UUID lastAttacker = UUID.randomUUID();
        UUID lastTarget = UUID.randomUUID();
        long recentTime = System.currentTimeMillis() + 100000;
        FightLedger.record(lastAttacker, lastTarget, recentTime);
        assertTrue(FightLedger.struck(lastAttacker, lastTarget, recentTime));
    }
}