package net.ofatech.supernaturalbloodlines.parts.artifacts.touch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.parts.artifacts.touch.TouchRules.Carried;
import net.ofatech.supernaturalbloodlines.parts.artifacts.touch.TouchRules.Kind;
import net.ofatech.supernaturalbloodlines.parts.artifacts.touch.TouchRules.Outcome;
import org.junit.jupiter.api.Test;

class TouchRulesTest {
    private static final Kind HUMAN = new Kind(false, false, false);
    private static final Kind VAMPIRE = new Kind(true, true, false);
    private static final Kind WEREWOLF = new Kind(true, false, true);
    private static final Kind HYBRID = new Kind(true, true, true);

    private static Carried carrying(String... what) {
        boolean[] f = new boolean[8];
        String[] names = {"ash", "jar", "jarHand", "vervain", "wolfsbane", "vervainPouch", "wolfsbanePouch", "garlic"};
        for (String w : what) {
            for (int i = 0; i < names.length; i++) {
                if (names[i].equals(w)) {
                    f[i] = true;
                }
            }
        }
        return new Carried(f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7]);
    }

    @Test
    void nothingCarriedNothingHappens() {
        for (Kind k : new Kind[] {HUMAN, VAMPIRE, WEREWOLF, HYBRID}) {
            assertEquals(new Outcome(false, false, false, false, false), TouchRules.decide(k, carrying()));
        }
    }

    @Test
    void looseAshIsDroppedByAnAshBoundKindOnly() {
        assertTrue(TouchRules.decide(VAMPIRE, carrying("ash")).dropAsh());
        assertTrue(TouchRules.decide(WEREWOLF, carrying("ash")).dropAsh());
        assertFalse(TouchRules.decide(HUMAN, carrying("ash")).dropAsh());
    }

    @Test
    void theJarWeakensAnAshBoundCarrierAndSlowsOnlyInHand() {
        Outcome pocket = TouchRules.decide(VAMPIRE, carrying("jar"));
        assertTrue(pocket.weakness());
        assertFalse(pocket.slowness());
        assertFalse(pocket.dropAsh(), "the jar is not loose ash");
        Outcome hand = TouchRules.decide(WEREWOLF, carrying("jar", "jarHand"));
        assertTrue(hand.weakness() && hand.slowness());
        assertEquals(new Outcome(false, false, false, false, false), TouchRules.decide(HUMAN, carrying("jar", "jarHand")));
    }

    @Test
    void vervainInHandBurnsAVampireKindNotAWerewolfOrAHuman() {
        Outcome v = TouchRules.decide(VAMPIRE, carrying("vervain"));
        assertTrue(v.burn() && v.weakness());
        assertEquals(new Outcome(false, false, false, false, false), TouchRules.decide(WEREWOLF, carrying("vervain")));
        assertEquals(new Outcome(false, false, false, false, false), TouchRules.decide(HUMAN, carrying("vervain")));
    }

    @Test
    void wolfsbaneInHandBurnsAWerewolfKindNotAVampire() {
        assertTrue(TouchRules.decide(WEREWOLF, carrying("wolfsbane")).burn());
        assertEquals(new Outcome(false, false, false, false, false), TouchRules.decide(VAMPIRE, carrying("wolfsbane")));
    }

    @Test
    void aHybridFeelsBothHerbs() {
        assertTrue(TouchRules.decide(HYBRID, carrying("vervain")).burn());
        assertTrue(TouchRules.decide(HYBRID, carrying("wolfsbane")).burn());
    }

    @Test
    void aPouchWeakensItsKindAndNeverBurns() {
        Outcome v = TouchRules.decide(VAMPIRE, carrying("vervainPouch"));
        assertTrue(v.weakness());
        assertFalse(v.burn());
        Outcome w = TouchRules.decide(WEREWOLF, carrying("wolfsbanePouch"));
        assertTrue(w.weakness());
        assertFalse(w.burn());
        assertFalse(TouchRules.decide(WEREWOLF, carrying("vervainPouch")).weakness(), "a vervain pouch does nothing to a plain werewolf");
        assertFalse(TouchRules.decide(HUMAN, carrying("vervainPouch", "wolfsbanePouch")).weakness());
    }

    @Test
    void garlicInHandAffectsAVampireKindOnly() {
        assertTrue(TouchRules.decide(VAMPIRE, carrying("garlic")).garlic());
        assertTrue(TouchRules.decide(HYBRID, carrying("garlic")).garlic());
        assertFalse(TouchRules.decide(WEREWOLF, carrying("garlic")).garlic());
        assertFalse(TouchRules.decide(HUMAN, carrying("garlic")).garlic());
    }
}
