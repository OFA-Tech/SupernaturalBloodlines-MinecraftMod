package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.compat.smouldered.SunHits;
import org.junit.jupiter.api.Test;

/** Who gets Smouldered's char from the sun: a landed hit of Vampirism's sun damage, once, and nothing else. */
class SunHitsTest {
    private static final ResourceLocation SUN = ResourceLocation.fromNamespaceAndPath("vampirism", "sun_damage");
    private static final ResourceLocation FIRE = ResourceLocation.withDefaultNamespace("in_fire");

    @Test
    void aNewSunHitCountsForSeveralFireHits() {
        SunHits seen = new SunHits();
        assertEquals(SunHits.FIRE_HITS_PER_SUN_HIT, seen.hitsFor(7, SUN, new Object()));
        assertTrue(SunHits.FIRE_HITS_PER_SUN_HIT > 1, "the sun hurts every two seconds, flames far oftener: one fire hit per sun hit would take 25 hits to char");
    }

    @Test
    void theSameSourceSeenOnTheNextTickCountsOnce() {
        SunHits seen = new SunHits();
        Object hit = new Object();
        assertEquals(SunHits.FIRE_HITS_PER_SUN_HIT, seen.hitsFor(7, SUN, hit));
        assertEquals(0, seen.hitsFor(7, SUN, hit), "the client keeps a damage source for 40 ticks; one hit is one hit");
        assertEquals(SunHits.FIRE_HITS_PER_SUN_HIT, seen.hitsFor(7, SUN, new Object()), "the next hit is a new source");
    }

    @Test
    void twoPlayersWithTheSameSourceObjectAreCountedEach() {
        SunHits seen = new SunHits();
        Object hit = new Object();
        assertEquals(SunHits.FIRE_HITS_PER_SUN_HIT, seen.hitsFor(1, SUN, hit));
        assertEquals(SunHits.FIRE_HITS_PER_SUN_HIT, seen.hitsFor(2, SUN, hit));
    }

    @Test
    void anyOtherDamageTypeCountsForNothing() {
        SunHits seen = new SunHits();
        assertEquals(0, seen.hitsFor(7, FIRE, new Object()), "real fire is Smouldered's own business");
        assertEquals(0, seen.hitsFor(7, ResourceLocation.fromNamespaceAndPath("vampirism", "vampire_in_fire"), new Object()));
        assertEquals(0, seen.hitsFor(7, null, new Object()), "a source with no registered type");
        assertEquals(0, seen.hitsFor(7, SUN, null), "no damage source at all (the client forgets it after 40 ticks)");
    }

    @Test
    void aSourceOfAnotherTypeDoesNotHideTheNextSunHit() {
        SunHits seen = new SunHits();
        assertEquals(0, seen.hitsFor(7, FIRE, new Object()));
        assertEquals(SunHits.FIRE_HITS_PER_SUN_HIT, seen.hitsFor(7, SUN, new Object()));
    }

    @Test
    void forgettingAPlayerWhoLeftFreesItsEntry() {
        SunHits seen = new SunHits();
        Object hit = new Object();
        seen.hitsFor(1, SUN, hit);
        seen.hitsFor(2, SUN, hit);
        seen.retainOnly(Set.of(2));
        assertEquals(SunHits.FIRE_HITS_PER_SUN_HIT, seen.hitsFor(1, SUN, hit), "player 1 was dropped, so the same object counts again");
        assertEquals(0, seen.hitsFor(2, SUN, hit), "player 2 stayed");
    }
}
