package net.ofatech.supernaturalbloodlines.core.restart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class UnsealRulesTest {
    private static UnsealRules.Facts facts() {
        return new UnsealRules.Facts(1000, 500, Set.of(), Set.of(), "", 0, Map.of(), Set.of(), Set.of());
    }

    private static Sealed tensura(String id, boolean raceOwned, double cost, double ep) {
        return new Sealed(Sealed.TENSURA, id, "", 0, raceOwned, cost, ep, "{}");
    }

    @Test
    void aSkillOfTheOldRaceWaitsForARaceThatGrantsIt() {
        Sealed s = tensura("tensura:sense", true, 10, 100);
        assertFalse(UnsealRules.met(s, facts()), "cheap and EP met, but the old race's own skill");
        assertTrue(UnsealRules.met(s, new UnsealRules.Facts(0, 0, Set.of("tensura:sense"), Set.of(), "", 0, Map.of(), Set.of(), Set.of())));
    }

    @Test
    void aReadableCostNeedsMoreMaxMagiculeThanTheCost() {
        Sealed s = tensura("tensura:fire", false, 500, 99999);
        assertFalse(UnsealRules.met(s, facts()), "Tensura refuses when max magicule <= cost");
        assertTrue(UnsealRules.met(s, new UnsealRules.Facts(0, 501, Set.of(), Set.of(), "", 0, Map.of(), Set.of(), Set.of())));
    }

    @Test
    void anUnreadableCostWaitsForTheEpOfTheRestart() {
        Sealed s = tensura("tensura:x", false, -1, 2000);
        assertFalse(UnsealRules.met(s, facts()));
        assertTrue(UnsealRules.met(s, new UnsealRules.Facts(2000, 0, Set.of(), Set.of(), "", 0, Map.of(), Set.of(), Set.of())));
    }

    @Test
    void aSkillThePlayerHoldsAgainIsResolved() {
        Sealed s = tensura("tensura:x", true, -1, 2000);
        assertTrue(UnsealRules.met(s, new UnsealRules.Facts(0, 0, Set.of(), Set.of("tensura:x"), "", 0, Map.of(), Set.of(), Set.of())));
    }

    @Test
    void aFactionSkillNeedsTheSameFactionAndTheLevel() {
        Sealed s = new Sealed(Sealed.FACTION, "vampirism:blood_vision", "vampirism:vampire", 4, false, -1, 0, "");
        assertFalse(UnsealRules.met(s, new UnsealRules.Facts(0, 0, Set.of(), Set.of(), "vampirism:vampire", 3, Map.of(), Set.of(), Set.of())));
        assertFalse(UnsealRules.met(s, new UnsealRules.Facts(0, 0, Set.of(), Set.of(), "werewolves:werewolf", 9, Map.of(), Set.of(), Set.of())));
        assertTrue(UnsealRules.met(s, new UnsealRules.Facts(0, 0, Set.of(), Set.of(), "vampirism:vampire", 4, Map.of(), Set.of(), Set.of())));
    }

    @Test
    void aHubSkillNeedsTheRaceAgainAndItsRung() {
        Sealed s = new Sealed(Sealed.HUB_SKILL, "S-VAM-4", "vampire", 2, false, -1, 0, "");
        assertFalse(UnsealRules.met(s, new UnsealRules.Facts(0, 0, Set.of(), Set.of(), "", 0, Map.of("vampire", 5), Set.of(), Set.of())), "rung kept but never the race again");
        assertFalse(UnsealRules.met(s, new UnsealRules.Facts(0, 0, Set.of(), Set.of(), "", 0, Map.of("vampire", 1), Set.of("vampire"), Set.of())));
        assertTrue(UnsealRules.met(s, new UnsealRules.Facts(0, 0, Set.of(), Set.of(), "", 0, Map.of("vampire", 2), Set.of("vampire"), Set.of())));
    }

    @Test
    void aRiteComesBackWhenItIsKnownAgain() {
        Sealed s = new Sealed(Sealed.RITE, "rite_of_severance", "", 0, false, -1, 0, "");
        assertFalse(UnsealRules.met(s, facts()));
        assertTrue(UnsealRules.met(s, new UnsealRules.Facts(0, 0, Set.of(), Set.of(), "", 0, Map.of(), Set.of(), Set.of("rite_of_severance"))));
    }

    @Test
    void theMasteryChoiceComesBackWithItsSkill() {
        Sealed s = new Sealed(Sealed.MASTERY, "tensura:fire", "", 0, false, -1, 0, "");
        assertFalse(UnsealRules.met(s, facts()));
        assertTrue(UnsealRules.met(s, new UnsealRules.Facts(0, 0, Set.of(), Set.of("tensura:fire"), "", 0, Map.of(), Set.of(), Set.of())));
    }

    @Test
    void dueKeepsTheOrderAndLeavesTheOthers() {
        SealedState st = SealedState.NONE.with(tensura("a", false, 1, 0)).with(tensura("b", false, 9999, 0)).with(tensura("c", false, 1, 0));
        assertEquals(List.of("a", "c"), UnsealRules.due(st, facts()).stream().map(Sealed::id).toList());
    }

    @Test
    void stateMergesTheSameSkillOnceKeepingTheFirstRecord() {
        Sealed first = new Sealed(Sealed.TENSURA, "a", "", 0, false, 1, 5, "{m:9}");
        Sealed again = new Sealed(Sealed.TENSURA, "a", "", 0, false, 1, 7, "{m:1}");
        SealedState st = SealedState.NONE.with(first).with(again);
        assertEquals(1, st.powers().size());
        assertEquals("{m:9}", st.powers().get(0).data());
        assertEquals(0, st.without(Sealed.TENSURA, "a").powers().size());
    }

    @Test
    void stateSurvivesTheCodec() {
        SealedState st = SealedState.NONE.with(new Sealed(Sealed.FACTION, "v:s", "v:f", 3, false, -1, 0, "")).withEp(1234);
        var json = SealedState.CODEC.encodeStart(JsonOps.INSTANCE, st).getOrThrow();
        assertEquals(st, SealedState.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test
    void scopeParsesItsNamesAndAllCoversEverything() {
        assertEquals(Scope.ALL, Scope.parse("all").orElseThrow());
        assertEquals(Scope.TENSURA, Scope.parse("Tensura").orElseThrow());
        assertTrue(Scope.parse("nope").isEmpty());
        assertTrue(Scope.ALL.includes(Scope.VAMPIRISM) && Scope.ALL.includes(Scope.SUPERNATURAL) && Scope.ALL.includes(Scope.TENSURA));
        assertFalse(Scope.TENSURA.includes(Scope.VAMPIRISM));
    }

    @Test
    void everyPowerSaysWhatItWaitsFor() {
        assertEquals("supernaturalbloodlines.restart.need.race_skill", UnsealRules.need(tensura("a", true, 1, 0)).key());
        assertEquals("supernaturalbloodlines.restart.need.magicule", UnsealRules.need(tensura("a", false, 1, 0)).key());
        assertEquals("supernaturalbloodlines.restart.need.ep", UnsealRules.need(tensura("a", false, -1, 0)).key());
        assertEquals(List.of("vampirism:vampire", "4"), UnsealRules.need(new Sealed(Sealed.FACTION, "x", "vampirism:vampire", 4, false, -1, 0, "")).args());
    }
}
