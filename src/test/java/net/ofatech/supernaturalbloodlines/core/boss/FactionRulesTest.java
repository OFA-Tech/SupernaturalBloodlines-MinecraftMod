package net.ofatech.supernaturalbloodlines.core.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.boss.FactionRules.Side;
import org.junit.jupiter.api.Test;

class FactionRulesTest {
    @Test
    void everyBossHasASideAndTheWolvesAreOnTheWolfSide() {
        for (BossId b : BossId.values()) {
            assertTrue(FactionRules.of(b) != null, b + " has no side");
        }
        assertEquals(Side.WEREWOLF, FactionRules.of(BossId.DEUCALION));
        assertEquals(Side.WEREWOLF, FactionRules.of(BossId.PETER_HALE));
        assertEquals(Side.WEREWOLF, FactionRules.of(BossId.BEAST_OF_GEVAUDAN));
        assertEquals(Side.HYBRID, FactionRules.of(BossId.KLAUS));
        assertEquals(Side.ORIGINAL, FactionRules.of(BossId.MIKAEL));
    }

    @Test
    void wolvesAndVampiresAreFoesBothWays() {
        for (Side v : new Side[] {Side.VAMPIRE, Side.ORIGINAL, Side.HYBRID}) {
            assertTrue(FactionRules.foes(Side.WEREWOLF, v) && FactionRules.foes(v, Side.WEREWOLF), v + " is no foe of the wolves");
        }
    }

    @Test
    void theSameSideNeverFightsAndTheOriginalsAreOneFamily() {
        for (Side s : Side.values()) {
            assertFalse(FactionRules.foes(s, s), s + " fights itself");
        }
        assertFalse(FactionRules.foes(Side.ORIGINAL, Side.HYBRID) || FactionRules.foes(Side.HYBRID, Side.ORIGINAL), "Klaus fights the Originals");
        assertFalse(FactionRules.foes(Side.ORIGINAL, Side.VAMPIRE) || FactionRules.foes(Side.VAMPIRE, Side.ORIGINAL), "an Original fights a lesser vampire");
    }

    @Test
    void aHybridFightsALesserVampireAndNobodyHasNoSide() {
        assertTrue(FactionRules.foes(Side.HYBRID, Side.VAMPIRE) && FactionRules.foes(Side.VAMPIRE, Side.HYBRID));
        assertFalse(FactionRules.foes(null, Side.WEREWOLF) || FactionRules.foes(Side.WEREWOLF, null));
    }

    @Test
    void aBlowFromAnotherSideLeavesHalfTheHealth() {
        assertEquals(10.0F, FactionRules.capBlow(50.0F, 60.0F, 100.0F), 1e-4F);
        assertEquals(5.0F, FactionRules.capBlow(5.0F, 60.0F, 100.0F), 1e-4F);
        assertEquals(0.0F, FactionRules.capBlow(5.0F, 40.0F, 100.0F), 1e-4F, "already under half: no more damage");
    }
}
