package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.appearance.Flare;
import net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.Kind;
import org.junit.jupiter.api.Test;

/**
 * Owner rules 2026-12-13 (replacing "a werewolf-like always shows its rank's colour", #1821): calm, everyone wears their picks (the Rank swatch, -1, is a werewolf-like's
 * default); angry, transformed or flaring, a werewolf-like's iris takes the rank's colour and glows, a hybrid kind's sclera goes dark too, a pure vampire only glows.
 */
class EyeMoodTest {
    private static final int TEAL = 0x2FA8A0;
    private static final int PINK = 0xF0A0C0;

    @Test
    void calmEveryoneWearsTheirPicks() {
        for (Kind k : Kind.values()) {
            EyeLight.Eyes e = EyeLight.now(k, TEAL, PINK, false, false, false, false);
            assertEquals(TEAL, e.iris(), k + " custom iris");
            assertEquals(PINK, e.sclera(), k + " custom sclera");
            assertFalse(e.glow(), k + " the Glow box is off");
        }
    }

    @Test
    void theDefaultIsTheRankForAWerewolfLikeAndTheSkinsOwnForAVampire() {
        assertTrue(EyeLight.now(Kind.WOLF, -1, -1, false, false, false, false).rankIris(Kind.WOLF), "a plain werewolf's default iris is the Rank swatch");
        assertTrue(EyeLight.now(Kind.HYBRID, -1, -1, false, false, false, false).rankIris(Kind.HYBRID));
        assertFalse(EyeLight.now(Kind.VAMPIRE, -1, -1, false, false, false, false).rankIris(Kind.VAMPIRE), "a pure vampire has no rank");
        // the hybrid default sclera stays the dark one (-1 is the kind's default, drawn as IRIS_DARK by EyeLight.style)
        assertEquals(EyeStyle.IRIS_DARK, EyeStyle.of(EyeLight.style(0, true, true)));
    }

    @Test
    void aHybridAngryTransformedOrFlaringHasTheDarkScleraAndTheRankIrisAndGlows() {
        boolean[][] states = {{true, false, false}, {false, true, false}, {false, false, true}};
        for (boolean[] s : states) {
            EyeLight.Eyes e = EyeLight.now(Kind.HYBRID, TEAL, PINK, false, s[0], s[1], s[2]);
            assertEquals(-1, e.iris(), "rank iris");
            assertEquals(-1, e.sclera(), "dark sclera, not the picked one");
            assertTrue(e.glow());
        }
        EyeLight.Eyes calm = EyeLight.now(Kind.HYBRID, TEAL, PINK, false, false, false, false);
        assertEquals(PINK, calm.sclera(), "calm again: the custom sclera comes back");
        assertEquals(TEAL, calm.iris());
    }

    @Test
    void aHungryHybridFlaresWithTheDarkScleraAndTheRankIris() {
        boolean hungry = Flare.on(1000, Flare.NEVER, Flare.HUNGRY_AT);
        assertTrue(hungry);
        EyeLight.Eyes e = EyeLight.now(Kind.HYBRID, TEAL, PINK, false, false, false, hungry);
        assertEquals(-1, e.iris());
        assertEquals(-1, e.sclera());
        assertTrue(e.glow());
    }

    @Test
    void aPureWerewolfFlaresWithTheRankIrisButKeepsItsScleraThenReverts() {
        long used = 500;
        EyeLight.Eyes flaring = EyeLight.now(Kind.WOLF, TEAL, PINK, false, false, false, Flare.on(used + 20, used, -1));
        assertEquals(-1, flaring.iris(), "rank iris on an action, even in calm human form");
        assertEquals(PINK, flaring.sclera(), "a pure werewolf keeps its own sclera");
        assertTrue(flaring.glow());
        EyeLight.Eyes after = EyeLight.now(Kind.WOLF, TEAL, PINK, false, false, false, Flare.on(used + Flare.HOLD_TICKS + 1, used, -1));
        assertEquals(TEAL, after.iris(), "after the short timeout the pick comes back");
        assertFalse(after.glow());
    }

    @Test
    void aWerewolfAngryOrTransformedTakesTheRankIris() {
        assertEquals(-1, EyeLight.now(Kind.WOLF, TEAL, -1, false, true, false, false).iris());
        assertEquals(-1, EyeLight.now(Kind.WOLF, TEAL, -1, false, false, true, false).iris());
    }

    @Test
    void aPureVampireVampingOutKeepsItsIrisAndGlows() {
        EyeLight.Eyes calm = EyeLight.now(Kind.VAMPIRE, TEAL, -1, false, false, false, false);
        assertFalse(calm.glow(), "calm with the Glow box off: no glow");
        EyeLight.Eyes feeding = EyeLight.now(Kind.VAMPIRE, TEAL, -1, false, false, false, Flare.on(10, 5, 20));
        assertTrue(feeding.glow(), "feeding forces the glow");
        assertEquals(TEAL, feeding.iris(), "its own iris");
        assertTrue(EyeLight.now(Kind.VAMPIRE, -1, -1, false, false, false, Flare.on(10, Flare.NEVER, 4)).glow(), "low blood forces the glow");
        assertFalse(EyeLight.now(Kind.VAMPIRE, -1, -1, false, false, false, Flare.on(5 + Flare.HOLD_TICKS + 1, 5, 20)).glow(), "it ends: back to the box");
        assertTrue(EyeLight.now(Kind.VAMPIRE, -1, -1, true, false, false, false).glow(), "the box on still glows calm");
    }

    @Test
    void someoneWithNoSupernaturalEyesNeverFlares() {
        EyeLight.Eyes e = EyeLight.now(Kind.NONE, TEAL, -1, false, true, true, true);
        assertEquals(TEAL, e.iris());
        assertFalse(e.glow());
    }

    /** Owner 2026-12-16: a pure werewolf's calm eyes follow the Rank swatch (EyeMood passes it for its own eyes, no tile): the rank iris glows calm; off, nothing changes. */
    @Test
    void aRankSwatchIsTheRankIrisGlowingForAPureWerewolfOnly() {
        EyeLight.Eyes on = EyeLight.now(Kind.WOLF, -1, -1, true, false, false, false, true);
        assertTrue(EyeLight.rankGlow(Kind.WOLF, on), "calm, Glow on, the Rank swatch: the rank iris glows");
        EyeLight.Eyes off = EyeLight.now(Kind.WOLF, -1, -1, false, false, false, false, true);
        assertEquals(new EyeLight.Eyes(-1, -1, false), off, "Glow off: the calm rank colour, no glow");
        // a hybrid kind does not go through this: EyeMood passes rank now only for a pure werewolf's own eyes
        assertFalse(EyeLight.rankGlow(Kind.HYBRID, EyeLight.now(Kind.HYBRID, -1, -1, false, false, false, false, true)), "calm, Glow off: a hybrid kind's eyes stay its own picks");
        assertFalse(EyeLight.rankGlow(Kind.WITCH, EyeLight.now(Kind.WITCH, -1, -1, true, false, false, false, true)), "a witch's glow is her flare's");
        assertEquals(PINK, EyeLight.now(Kind.WOLF, TEAL, PINK, false, false, false, false, true).sclera(), "a chosen sclera stays");
        assertEquals(new EyeLight.Eyes(-1, -1, true), EyeLight.now(Kind.WOLF, -1, -1, false, false, false, true, false), "a flare is as before");
    }

    @Test
    void theFlareHoldsFiveSecondsAndHungerHoldsWhileTheBarIsLow() {
        assertFalse(Flare.on(100, Flare.NEVER, -1));
        assertTrue(Flare.on(100 + Flare.HOLD_TICKS, 100, -1));
        assertFalse(Flare.on(101 + Flare.HOLD_TICKS, 100, Flare.HUNGRY_AT + 1));
        assertTrue(Flare.on(101 + Flare.HOLD_TICKS, 100, Flare.HUNGRY_AT));
        assertFalse(Flare.on(0, Flare.NEVER, -1), "no blood bar: never hungry");
    }
}
