package net.ofatech.supernaturalbloodlines.core.bloodline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class GhoulEvolvedRuleTest {
    private static final UUID SIRE = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

    private static BloodlineContext vampire() {
        return BloodlineContext.defaults().withFaction(BaseFaction.VAMPIRE);
    }

    @Test
    void aGhoulInTheVampiresEndsTheFlag() {
        BloodlineState ghoul = BloodlineState.NONE.toBuilder().ghoul(true).build();
        Outcome out = BloodlineRules.apply(ghoul, BloodlineEvent.GHOUL_EVOLVED, vampire());
        assertFalse(out.refused());
        assertFalse(out.state().ghoul());
        assertEquals(0, out.state().turningTicksLeft());
        assertTrue(out.actions().isEmpty(), "the evolution already put them in the faction: no second join");
    }

    @Test
    void aNonGhoulIsUnchanged() {
        BloodlineState plain = BloodlineState.NONE.toBuilder().species(Species.WITCH).build();
        assertEquals(plain, BloodlineRules.apply(plain, BloodlineEvent.GHOUL_EVOLVED, vampire()).state());
    }

    @Test
    void itKeepsTheSireTheWayTurningFedDoes() {
        BloodlineState ghoul = BloodlineState.NONE.toBuilder().ghoul(true).pendingSire(SIRE).build();
        BloodlineState done = BloodlineRules.apply(ghoul, BloodlineEvent.GHOUL_EVOLVED, vampire()).state();
        assertEquals(SIRE, done.sire());
        assertNull(done.pendingSire());
    }

    @Test
    void theEventIsAppendedLast() {
        BloodlineEvent[] all = BloodlineEvent.values();
        assertEquals(BloodlineEvent.GHOUL_EVOLVED, all[all.length - 2]);
        assertEquals(BloodlineEvent.DIED_WITH_VAMPIRE_LINEAGE, all[all.length - 1]);
    }
}
