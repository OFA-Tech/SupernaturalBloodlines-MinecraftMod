package net.ofatech.supernaturalbloodlines.core.bloodline;

import net.ofatech.supernaturalbloodlines.core.bloodline.RipperRules.FeedKind;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperRules.FeedResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RipperRulesTest {
    private static final RipperState GENE = RipperState.NONE.withGene(true).withRolled(true);
    private static final RipperState AWAKE = GENE.withAwake(true).withKnown(true);

    @Test
    void originalsNeverCarry() {
        for (Species sp : new Species[]{Species.ORIGINAL, Species.ORIGINAL_HYBRID}) {
            for (int bits = 0; bits < 8; bits++) {
                assertFalse(RipperRules.canCarry(sp, (bits & 1) != 0, (bits & 2) != 0, (bits & 4) != 0), sp + " " + bits);
            }
        }
    }

    @Test
    void carrierKinds() {
        assertTrue(RipperRules.canCarry(Species.NONE, true, false, false));
        assertFalse(RipperRules.canCarry(Species.NONE, false, false, false), "a human is not a carrier");
        assertTrue(RipperRules.canCarry(Species.AUGUSTINE, true, false, false));
        assertFalse(RipperRules.canCarry(Species.AUGUSTINE, false, false, false));
        for (Species sp : new Species[]{Species.HERETIC, Species.HYBRID, Species.TRIBRID}) {
            assertTrue(RipperRules.canCarry(sp, false, false, false), sp.name());
        }
        for (Species sp : new Species[]{Species.WITCH, Species.SIPHONER, Species.POTENTIAL, Species.HUNTER_OF_THE_FIVE}) {
            assertFalse(RipperRules.canCarry(sp, true, false, false), sp.name());
        }
        for (Species sp : Species.values()) {
            assertFalse(RipperRules.canCarry(sp, true, true, false), sp + " as a Ghoul");
            assertFalse(RipperRules.canCarry(sp, true, false, true), sp + " in the turning");
        }
    }

    @Test
    void rollIsStrictlyBelowTheChance() {
        assertTrue(RipperRules.passesRoll(0.049, false, 0.05, 0.5));
        assertFalse(RipperRules.passesRoll(0.05, false, 0.05, 0.5));
        assertTrue(RipperRules.passesRoll(0.49, true, 0.05, 0.5));
        assertFalse(RipperRules.passesRoll(0.5, true, 0.05, 0.5));
        assertFalse(RipperRules.passesRoll(0.0, false, 0.0, 0.5));
    }

    /** Every species, so a new one fails here until somebody decides (#6): the carriers are exactly the vampire kinds that are not Originals. */
    @Test
    void everySpeciesIsDecided() {
        java.util.Set<Species> carriers = java.util.EnumSet.of(Species.NONE, Species.AUGUSTINE, Species.HERETIC, Species.HYBRID, Species.TRIBRID);
        for (Species sp : Species.values()) {
            assertEquals(carriers.contains(sp), RipperRules.canCarry(sp, true, false, false), sp.name() + " in the vampire faction");
            if (sp != Species.NONE && sp != Species.AUGUSTINE) {
                assertEquals(carriers.contains(sp), RipperRules.canCarry(sp, false, false, false), sp.name() + " outside the vampire faction");
            }
        }
    }

    /** D3 (panel round 1): a Ripper sire never lowers the odds, whatever the two settings say. */
    @Test
    void aRipperSireNeverLowersTheOdds() {
        assertTrue(RipperRules.passesRoll(0.7, true, 0.8, 0.5), "base 0.8 above sire 0.5: the sire must not lower it");
        assertFalse(RipperRules.passesRoll(0.8, true, 0.8, 0.5));
        assertFalse(RipperRules.passesRoll(0.9, true, 0.8, 0.5));
        assertTrue(RipperRules.passesRoll(0.7, false, 0.8, 0.5));
        assertFalse(RipperRules.passesRoll(0.6, false, 0.5, 0.8), "no Ripper sire: the base chance alone");
        assertTrue(RipperRules.passesRoll(0.6, true, 0.5, 0.8), "a Ripper sire with the higher sire chance");
    }

    @Test
    void classifyTable() {
        assertEquals(FeedKind.HUMAN, RipperRules.classify(true, true, false));
        assertEquals(FeedKind.HUMAN, RipperRules.classify(true, false, false));
        assertEquals(FeedKind.NEITHER, RipperRules.classify(false, true, false));
        assertEquals(FeedKind.NEITHER, RipperRules.classify(false, false, true));
        assertEquals(FeedKind.ANIMAL, RipperRules.classify(false, false, false));
    }

    @Test
    void anUngenedStateNeverChanges() {
        for (FeedKind k : FeedKind.values()) {
            FeedResult r = RipperRules.onFeed(RipperState.NONE, k, 5);
            assertEquals(RipperState.NONE, r.state());
            assertFalse(r.ripperFeed());
            assertFalse(r.woke());
        }
    }

    @Test
    void firstHumanFeedWakes() {
        FeedResult r = RipperRules.onFeed(GENE, FeedKind.HUMAN, 100);
        assertTrue(r.woke() && r.ripperFeed());
        assertTrue(r.state().awake() && r.state().known());
        assertEquals(0L, r.state().animalSince());
    }

    @Test
    void animalFeedStartsTheClockOnlyOnce() {
        RipperState started = RipperRules.onFeed(AWAKE, FeedKind.ANIMAL, 100).state();
        assertEquals(100L, started.animalSince());
        assertEquals(100L, RipperRules.onFeed(started, FeedKind.ANIMAL, 500).state().animalSince());
        assertEquals(GENE, RipperRules.onFeed(GENE, FeedKind.ANIMAL, 100).state(), "asleep: nothing");
        assertEquals(AWAKE, RipperRules.onFeed(AWAKE, FeedKind.NEITHER, 100).state());
        assertFalse(RipperRules.onFeed(AWAKE, FeedKind.ANIMAL, 100).ripperFeed());
    }

    @Test
    void suppressionBoundary() {
        RipperState s = AWAKE.withAnimalSince(1000);
        assertFalse(RipperRules.suppressed(s, 1000 + 71999));
        assertTrue(RipperRules.suppressed(s, 1000 + 72000));
        assertFalse(RipperRules.suppressed(AWAKE, 10_000_000), "no clock, no suppression");
        assertFalse(RipperRules.suppressed(GENE.withAnimalSince(1000), 1000 + 72000), "asleep");
    }

    @Test
    void aSuppressedHumanFeedIsNormalAndResets() {
        RipperState s = AWAKE.withAnimalSince(1000);
        FeedResult r = RipperRules.onFeed(s, FeedKind.HUMAN, 1000 + 72000);
        assertFalse(r.ripperFeed());
        assertFalse(r.woke());
        assertEquals(0L, r.state().animalSince());
        assertTrue(RipperRules.onFeed(r.state(), FeedKind.HUMAN, 1000 + 72001).ripperFeed());
    }

    @Test
    void anUnsuppressedHumanFeedIsARipperFeedAndResets() {
        FeedResult r = RipperRules.onFeed(AWAKE.withAnimalSince(100), FeedKind.HUMAN, 100 + 71999);
        assertTrue(r.ripperFeed());
        assertFalse(r.woke());
        assertEquals(0L, r.state().animalSince());
    }

    /** A player with PvP off is brought down to the floor and no lower; a lethal blow is one number, in one place. */
    @Test
    void floorDamageTable() {
        assertEquals(14f, RipperRules.floorDamage(20f, 20f, 0.30), 1e-4);
        assertEquals(0f, RipperRules.floorDamage(6f, 20f, 0.30), 1e-4, "exactly at the floor");
        assertEquals(0f, RipperRules.floorDamage(5f, 20f, 0.30), 1e-4, "under the floor");
        assertEquals(0f, RipperRules.floorDamage(10f, 20f, 1.0), 1e-4);
        assertEquals(20f, RipperRules.floorDamage(20f, 20f, 0.0), 1e-4, "no floor: everything, but it is the setting's business");
        assertTrue(RipperRules.LETHAL >= 1000f, "a lethal blow that armor cannot soften to nothing");
    }

    @Test
    void leavingKeepsTheGeneAndClearsAwakeAndClock() {
        RipperState s = RipperRules.leftCarrier(AWAKE.withAnimalSince(55));
        assertEquals(new RipperState(true, true, false, true, 0L), s);
    }
}
