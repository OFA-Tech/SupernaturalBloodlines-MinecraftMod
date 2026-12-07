package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.ofatech.supernaturalbloodlines.shared.teleport.TeleportGuard;
import net.ofatech.supernaturalbloodlines.shared.teleport.TeleportGuard.Facts;
import net.ofatech.supernaturalbloodlines.shared.teleport.TeleportGuard.Why;
import org.junit.jupiter.api.Test;

/** R624: when a teleport of another mod is refused. */
class TeleportGuardTest {
    @Test
    void nothingInTheWayLetsItThrough() {
        assertEquals(Optional.empty(), TeleportGuard.decide(new Facts(false, false, false, false)));
    }

    @Test
    void eachReasonRefuses() {
        assertEquals(Optional.of(Why.BOSS_FIGHT), TeleportGuard.decide(new Facts(false, true, false, false)));
        assertEquals(Optional.of(Why.RITE), TeleportGuard.decide(new Facts(false, false, true, false)));
        assertEquals(Optional.of(Why.ASH_RING), TeleportGuard.decide(new Facts(false, false, false, true)));
    }

    @Test
    void theBossFightIsToldBeforeTheRiteAndTheRiteBeforeTheRing() {
        assertEquals(Optional.of(Why.BOSS_FIGHT), TeleportGuard.decide(new Facts(false, true, true, true)));
        assertEquals(Optional.of(Why.RITE), TeleportGuard.decide(new Facts(false, false, true, true)));
    }

    @Test
    void anExemptPlayerIsNeverRefused() {
        assertEquals(Optional.empty(), TeleportGuard.decide(new Facts(true, true, true, true)));
    }

    @Test
    void everyReasonHasALine() {
        for (Why why : Why.values()) {
            assertTrue(why.line().startsWith("supernaturalbloodlines.teleport.refused."), why.line());
        }
    }
}
