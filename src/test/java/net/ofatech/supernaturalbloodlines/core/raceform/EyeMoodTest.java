package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.appearance.Flare;
import net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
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

    @Test
    void calmRankSwatchUsesTheCheckboxOnNoneAndNatural() {
        for (var pieces : List.of(List.<String>of(), List.of(NaturalEyes.NATURAL))) {
            var rank = new SlotChoice(Optional.of(pieces), SlotChoice.RANK, 0, 0, 100, false, SlotChoice.custom(PINK));
            assertEquals(new EyeLight.Eyes(-1, PINK, true), EyeLight.wolfFace(rank, true, false, false).orElseThrow());
            assertEquals(new EyeLight.Eyes(-1, PINK, false), EyeLight.wolfFace(rank, false, false, false).orElseThrow());
        }
    }

    @Test
    void checkboxOffPreservesCalmPicksAndStillLetsTheRankFlare() {
        var bare = new SlotChoice(Optional.of(List.of()), SlotChoice.custom(TEAL), 0, 0, 100, false, SlotChoice.custom(PINK));
        assertEquals(new EyeLight.Eyes(TEAL, PINK, false), EyeLight.wolfFace(bare, false, false, false).orElseThrow());
        assertEquals(new EyeLight.Eyes(-1, PINK, true), EyeLight.wolfFace(bare, false, true, false).orElseThrow());
        assertEquals(new EyeLight.Eyes(-2, PINK, false), EyeLight.wolfFace(bare.withTint(SlotChoice.SKIN_COLOUR), false, false, false).orElseThrow());
        var natural = new SlotChoice(Optional.of(List.of(NaturalEyes.NATURAL)), bare.tint(), 0, 0, 100, false, bare.sclera());
        assertTrue(EyeLight.wolfFace(natural, false, false, false).isEmpty(), "the Natural piece keeps its own colours");
    }

    @Test
    void eyeShapeThumbnailDoesNotInheritLiveRankGlowOrFlare() {
        var shape = new SlotChoice(Optional.of(List.of("gold_rim")), -1, 0, 0, 100, false);
        assertTrue(EyeLight.wolfFace(shape, true, true, true).isEmpty());
        var naturalRank = new SlotChoice(Optional.of(List.of(NaturalEyes.NATURAL)), SlotChoice.RANK, 0, 0, 100, false);
        assertTrue(EyeLight.wolfFace(naturalRank, true, true, true).isEmpty(), "a Natural tile with the Rank swatch draws its own design");
        // #1930: no tile picture shows the Glow (flare) box, the gallery strips it before drawing
        assertTrue(EyeLight.wolfFace(new SlotChoice(Optional.of(List.of()), -1, 0, 0, 100, false), true, true, true).isEmpty());
    }

    /** Owner 2026-12-16: pure werewolf, Eyes None, Rank swatch, Rank glow box on, calm: the rank iris glows (EyeLight.rankGlow is what WolfEyes draws full bright). */
    @Test
    void ownersSetupNoneRankGlowGlowsTheRankIrisAndOffDoesNot() {
        var none = new SlotChoice(Optional.of(List.of()), SlotChoice.RANK, 0, 0, 100, false);
        assertTrue(EyeLight.rankGlow(Kind.WOLF, EyeLight.wolfFace(none, true, false, false).orElseThrow()), "None + Rank + glow on");
        assertFalse(EyeLight.rankGlow(Kind.WOLF, EyeLight.wolfFace(none, false, false, false).orElseThrow()), "None + Rank + glow off: calm rank colour only");
        var natural = new SlotChoice(Optional.of(List.of(NaturalEyes.NATURAL)), SlotChoice.RANK, 0, 0, 100, false);
        assertTrue(EyeLight.rankGlow(Kind.WOLF, EyeLight.wolfFace(natural, true, false, false).orElseThrow()), "Natural + Rank + glow on");
        assertFalse(EyeLight.rankGlow(Kind.WOLF, EyeLight.wolfFace(natural, false, false, false).orElseThrow()), "Natural + Rank + glow off");
        // a None thumbnail draws its own design, never the live glow
        assertTrue(EyeLight.wolfFace(none, true, true, true).isEmpty());
    }

    /** Owner 2026-12-18: the Glow (flare) box is the flare worn always, so a custom calm iris shows the rank iris glowing while it is on, and comes back when it is off. */
    @Test
    void glowBoxOnAWerewolfIsTheRankFlareOverACustomCalmIris() {
        var custom = new SlotChoice(Optional.of(List.of()), SlotChoice.custom(TEAL), 0, 0, 100, false, SlotChoice.custom(PINK));
        EyeLight.Eyes on = EyeLight.wolfFace(custom, true, false, false).orElseThrow();
        assertEquals(new EyeLight.Eyes(-1, PINK, true), on, "rank iris glowing, its own sclera");
        assertTrue(EyeLight.rankGlow(Kind.WOLF, on));
        assertEquals(new EyeLight.Eyes(TEAL, PINK, false), EyeLight.wolfFace(custom, false, false, false).orElseThrow(), "off: the calm pick");
        var shape = new SlotChoice(Optional.of(List.of("gold_rim")), SlotChoice.custom(TEAL), 0, 0, 100, false);
        assertEquals(new EyeLight.Eyes(-1, -1, true), EyeLight.wolfFace(shape, true, false, false).orElseThrow(), "on a shape tile too (the flare look replaces the shape)");
        assertTrue(EyeLight.wolfFace(shape, false, false, false).isEmpty(), "off: the shape draws itself");
    }

    /** The box per kind gives exactly the kind's flare (#1883), calm or not; off, the calm picks; no box effect for a plain human or a hunter. */
    @Test
    void glowBoxPerKindIsTheKindsFlare() {
        for (Kind k : Kind.values()) {
            assertEquals(EyeLight.now(k, TEAL, PINK, false, false, false, true), EyeLight.now(k, TEAL, PINK, true, false, false, false), k + ": box = flare");
            assertEquals(new EyeLight.Eyes(TEAL, PINK, false), EyeLight.now(k, TEAL, PINK, false, false, false, false), k + ": off = calm picks");
        }
        assertEquals(new EyeLight.Eyes(-1, -1, true), EyeLight.now(Kind.HYBRID, TEAL, PINK, true, false, false, false), "hybrid kinds: dark sclera, rank iris glowing");
        assertEquals(new EyeLight.Eyes(-1, PINK, true), EyeLight.now(Kind.WOLF, TEAL, PINK, true, false, false, false), "pure werewolf: rank iris glowing, own sclera");
        assertEquals(new EyeLight.Eyes(TEAL, PINK, true), EyeLight.now(Kind.VAMPIRE, TEAL, PINK, true, false, false, false), "pure vampire: own iris glowing");
        assertTrue(EyeLight.now(Kind.WITCH, -1, -1, true, false, false, false).glow(), "witch: her flare (WitchEyes draws its colours)");
        assertEquals(new EyeLight.Eyes(TEAL, PINK, false), EyeLight.now(Kind.NONE, TEAL, PINK, true, false, false, false), "a hunter or human: no glow box effect");
    }

    /** Hybrids are not drawn through wolfFace: their calm None + Rank stays bare skin with no glow, and their flare is unchanged. */
    @Test
    void hybridCalmRankPickIsUnchanged() {
        var none = new SlotChoice(Optional.of(List.of()), SlotChoice.RANK, 0, 0, 100, false);
        assertTrue(EyeLight.hybridUsesGalleryEyes(none, false), "a calm hybrid on None shows bare skin");
        assertFalse(EyeLight.hybridUsesGalleryEyes(none, true), "flaring: the hybrid's own eye draw");
        EyeLight.Eyes calm = EyeLight.now(Kind.HYBRID, NaturalEyes.calmIris(none), -1, false, false, false, false);
        assertFalse(EyeLight.rankGlow(Kind.HYBRID, calm), "calm, glow off: no rank glow");
        EyeLight.Eyes flare = EyeLight.now(Kind.HYBRID, TEAL, PINK, false, false, false, true);
        assertEquals(new EyeLight.Eyes(-1, -1, true), flare);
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
