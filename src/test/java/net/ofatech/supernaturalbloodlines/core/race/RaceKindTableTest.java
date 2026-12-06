package net.ofatech.supernaturalbloodlines.core.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.race.RaceKindTable.Kind;
import org.junit.jupiter.api.Test;

class RaceKindTableTest {
    private static final List<String> SPIRIT_WOLVES = List.of("antumbra", "gale", "glacier", "magic", "molten", "mountain", "ocean", "penumbra", "planet",
            "storm", "string", "volcanic");
    private static final List<String> FANG_COLOURS = List.of("black", "blue", "brown", "green", "purple", "red", "light", "darkness");

    private static List<String> ownersWolves() {
        List<String> ids = new ArrayList<>(List.of("mysticism:direwolf", "mysticism:divine_wolf", "mysticism:star_wolf", "mysticism:tempest_star_wolf",
                "mysticism:frost_wolf", "mysticism:nivalis_frost_wolf", "mysticism:scorch_wolf", "mysticism:blazing_scorch_wolf"));
        SPIRIT_WOLVES.forEach(w -> ids.add("mysticism:" + w + "_spirit_wolf"));
        FANG_COLOURS.forEach(c -> {
            ids.add("mysticism:" + c + "_fang");
            ids.add("mysticism:mystical_" + c + "_fang");
        });
        return ids;
    }

    @Test
    void everyWolfOfTheOwnersListIsAWolf() {
        for (String id : ownersWolves()) {
            assertEquals(Optional.of(Kind.WOLF), RaceKindTable.kindOf(id), id);
        }
        assertEquals(8 + 12 + 16, ownersWolves().size());
        assertEquals(ownersWolves().size() + 2, RaceKindTable.idsOf(Kind.WOLF).size(), "the table holds the owner's wolves and the two guitar wolves, nothing else");
    }

    @Test
    void theBeastfolkLineIsBeastfolk() {
        for (String id : List.of("tensura:beastfolk", "tensura:beast_lord", "tensura:spirit_beast", "tensura:divine_beast")) {
            assertEquals(Optional.of(Kind.BEASTFOLK), RaceKindTable.kindOf(id), id);
        }
    }

    @Test
    void theFiveBloodfiendsAreBloodfiends() {
        for (String id : List.of("ascension:fledgling_bloodfiend", "ascension:kindred_bloodfiend", "ascension:blood_noble", "ascension:elder_bloodfiend",
                "ascension:progenitor_bloodfiend")) {
            assertEquals(Optional.of(Kind.BLOODFIEND), RaceKindTable.kindOf(id), id);
        }
    }

    @Test
    void theGhoulIsTheGhoul() {
        assertEquals(Optional.of(Kind.GHOUL), RaceKindTable.kindOf("tensura:ghoul"));
    }

    @Test
    void guitarWolvesAreDirewolvesAndSoWolves() {
        assertEquals(Optional.of(Kind.WOLF), RaceKindTable.kindOf("mysticism:guitar_wolf"));
        assertEquals(Optional.of(Kind.WOLF), RaceKindTable.kindOf("mysticism:amped_guitar_wolf"));
    }

    @Test
    void aNearMissIsNothing() {
        for (String id : new String[] {"mysticism:_spirit_wolf", "other:direwolf", "mysticism:spirit_wolf", "tensura:beastfolk2", "mysticism:rimefang_drake",
                "mysticism:fang", "tensura:human", "tensura:vampire", "", null}) {
            assertEquals(Optional.empty(), RaceKindTable.kindOf(id), String.valueOf(id));
        }
    }

    @Test
    void theVampireLineIsClosed() {
        for (String id : List.of("tensura:vampire", "tensura:vampire_overcomer", "tensura:vampire_lord", "tensura:divine_vampire", "tensura:ghoul",
                "ascension:fledgling_bloodfiend", "ascension:progenitor_bloodfiend")) {
            assertTrue(RaceKindTable.isVampireLine(id), id);
        }
        assertFalse(RaceKindTable.isVampireLine("tensura:human"));
        assertFalse(RaceKindTable.isVampireLine("mysticism:direwolf"));
        assertFalse(RaceKindTable.isVampireLine(null));
    }

    @Test
    void kindsAreExclusive() {
        Set<String> seen = new HashSet<>();
        for (Kind k : Kind.values()) {
            for (String id : RaceKindTable.idsOf(k)) {
                assertTrue(seen.add(id), id + " is listed under two kinds");
                assertEquals(Optional.of(k), RaceKindTable.kindOf(id));
            }
        }
    }
}
