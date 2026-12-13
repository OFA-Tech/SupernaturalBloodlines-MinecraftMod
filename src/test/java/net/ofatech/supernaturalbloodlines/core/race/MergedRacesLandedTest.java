package net.ofatech.supernaturalbloodlines.core.race;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** When a queued race change counts as landed (RaceSettled): the race itself, or exactly its kept stage; never the old race or another table race. */
class MergedRacesLandedTest {
    private static final Map<String, String> MERGED = Map.of("ascension:kindred_bloodfiend", "tensura:vampire", "mysticism:mystical_red_fang", "mysticism:red_fang");

    @Test
    void theRaceItselfOrExactlyItsKeptStageLands() {
        assertTrue(MergedRaces.landedOn("tensura:ghoul", "tensura:ghoul", MERGED));
        assertTrue(MergedRaces.landedOn("ascension:kindred_bloodfiend", "tensura:vampire", MERGED));
        assertTrue(MergedRaces.landedOn("mysticism:mystical_red_fang", "mysticism:red_fang", MERGED));
    }

    @Test
    void aRefusedChangeLeavesTheOldRaceAndDoesNotLand() {
        // a table race picked over another table race, refused: the old race (itself in the table) is not the pick
        assertFalse(MergedRaces.landedOn("mysticism:direwolf", "tensura:ghoul", MERGED));
        assertFalse(MergedRaces.landedOn("mysticism:mystical_red_fang", "mysticism:blue_fang", MERGED));
        assertFalse(MergedRaces.landedOn("ascension:kindred_bloodfiend", "tensura:vampire_lord", MERGED), "another stage than the kept one");
        assertFalse(MergedRaces.landedOn("tensura:ghoul", null, MERGED));
        assertFalse(MergedRaces.landedOn("ascension:kindred_bloodfiend", "tensura:vampire", Map.of()), "no merge: the kept stage is just another race");
    }
}
