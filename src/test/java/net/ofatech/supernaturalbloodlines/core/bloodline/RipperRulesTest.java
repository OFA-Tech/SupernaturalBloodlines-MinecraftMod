package net.ofatech.supernaturalbloodlines.core.bloodline;

import net.ofatech.supernaturalbloodlines.core.bloodline.RipperRules.FeedKind;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperRules.FeedResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RipperRulesTest {
    private static final RipperState GENE = RipperState.NONE.withGene(true).withRolled(true);
    private static final RipperState AWAKE = GENE.withAwake(true).withSireRolled(true);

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
        assertTrue(RipperRules.passesRoll(0.049, 0.05));
        assertFalse(RipperRules.passesRoll(0.05, 0.05));
        assertFalse(RipperRules.passesRoll(0.0, 0.0));
    }

    /** Every species, so a new one fails here until somebody decides: the carriers are exactly the vampire kinds that are not Originals. */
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

    /** The sire's second roll makes the whole chance the higher of the two settings, and never lowers it. */
    @Test
    void theSireRollMakesTheHigherOfTheTwoChances() {
        assertEquals(0.45 / 0.95, RipperRules.sireRollChance(0.05, 0.5), 1e-9);
        assertEquals(0.0, RipperRules.sireRollChance(0.8, 0.5), "a base above the sire chance: the sire adds nothing");
        assertEquals(0.0, RipperRules.sireRollChance(0.5, 0.5));
        assertEquals(0.0, RipperRules.sireRollChance(1.0, 1.0), "a base of 1 leaves nothing to add");
        assertEquals(1.0, RipperRules.sireRollChance(0.0, 1.0), 1e-9);
        for (double[] c : new double[][]{{0.05, 0.5}, {0.3, 0.9}, {0.0, 0.25}, {0.6, 0.4}}) {
            double total = c[0] + (1 - c[0]) * RipperRules.sireRollChance(c[0], c[1]);
            assertEquals(Math.max(c[0], c[1]), total, 1e-9, c[0] + "/" + c[1]);
        }
        assertTrue(RipperRules.passesSireRoll(0.4, 0.05, 0.5));
        assertFalse(RipperRules.passesSireRoll(0.48, 0.05, 0.5));
    }

    private static RipperState settle(RipperState r, boolean original, boolean carrier, boolean sireIsRipper, double roll, double base, double sire) {
        return RipperRules.settle(r, original, carrier, sireIsRipper, () -> roll, base, sire);
    }

    @Test
    void everyoneIsRolledOnceAtTheBaseChance() {
        assertEquals(new RipperState(true, true, false, false, 0), settle(RipperState.NONE, false, false, false, 0.01, 0.05, 0.5), "a human who rolls under it");
        assertEquals(new RipperState(false, true, false, false, 0), settle(RipperState.NONE, false, false, false, 0.5, 0.05, 0.5));
        RipperState rolled = settle(RipperState.NONE, false, false, false, 0.99, 0.05, 0.5);
        assertSame(rolled, settle(rolled, false, false, false, 0.0, 1.0, 1.0), "a second check never rolls again");
    }

    @Test
    void aRollIsOneDrawAndASireOnlyEverAddsASecondOne() {
        int[] draws = {0};
        java.util.function.DoubleSupplier counting = () -> {
            draws[0]++;
            return 0.99;
        };
        RipperState first = RipperRules.settle(RipperState.NONE, false, false, true, counting, 0.05, 0.5);
        assertEquals(1, draws[0], "a human is rolled once, the sire is not asked until the turning");
        RipperRules.settle(first, false, true, true, counting, 0.05, 0.5);
        assertEquals(2, draws[0], "turned by a Ripper sire: one more draw");
        RipperRules.settle(first.withSireRolled(true), false, true, true, counting, 0.05, 0.5);
        assertEquals(2, draws[0], "and never a third");
    }

    @Test
    void aRipperSireReRollsOnlyAtTheTurningAndOnlyUpward() {
        RipperState human = settle(RipperState.NONE, false, false, true, 0.9, 0.05, 0.5);
        assertFalse(human.gene() || human.sireRolled(), "a human with a Ripper sire is not turned yet");
        RipperState turned = settle(human, false, true, true, 0.4, 0.05, 0.5);
        assertTrue(turned.gene() && turned.sireRolled(), "turned by a Ripper sire: the higher chance");
        RipperState missed = settle(human, false, true, true, 0.49, 0.05, 0.5);
        assertTrue(!missed.gene() && missed.sireRolled());
        RipperState plain = settle(human, false, true, false, 0.0, 0.05, 0.5);
        assertTrue(!plain.gene() && plain.sireRolled(), "no Ripper sire: no second roll, and it is spent");
        assertTrue(settle(missed, false, true, true, 0.0, 0.05, 0.5).equals(missed), "never rerolled again");
        RipperState lucky = settle(RipperState.NONE, false, false, false, 0.01, 0.05, 0.5);
        assertTrue(settle(lucky.withSireRolled(false), false, true, true, 0.99, 0.05, 0.5).gene(), "a roll already won is never lost to the sire's");
        RipperState higherBase = settle(human, false, true, true, 0.0, 0.8, 0.5);
        assertFalse(higherBase.gene(), "a base above the sire chance: the sire never lowers it, and adds nothing");
    }

    @Test
    void anOriginalIsRolledAndNeverCarriesAndAnOldRollIsIgnored() {
        RipperState fresh = settle(RipperState.NONE, true, false, true, 0.0, 1.0, 1.0);
        assertEquals(new RipperState(false, true, false, true, 0), fresh, "rolled, never the gene, whatever the chance");
        RipperState held = new RipperState(true, true, true, true, 55);
        assertEquals(new RipperState(false, true, false, true, 0), settle(held, true, false, true, 0.0, 1.0, 1.0), "an old roll is cleared, and asleep");
    }

    @Test
    void notBeingACarrierPutsAnAwakeGeneToSleepAndKeepsIt() {
        RipperState awake = new RipperState(true, true, true, true, 9);
        assertEquals(new RipperState(true, true, false, true, 0), settle(awake, false, false, false, 0.9, 0.05, 0.5));
        assertSame(awake, settle(awake, false, true, false, 0.9, 0.05, 0.5), "a carrier keeps it awake");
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
        assertTrue(r.state().awake());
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
