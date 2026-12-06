package net.ofatech.supernaturalbloodlines.core.race;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.ofatech.supernaturalbloodlines.core.race.MapRules.Do;
import net.ofatech.supernaturalbloodlines.core.race.MapRules.Facts;
import net.ofatech.supernaturalbloodlines.core.race.MapRules.Holds;
import net.ofatech.supernaturalbloodlines.core.race.MapRules.Switches;
import net.ofatech.supernaturalbloodlines.core.race.RaceKindTable.Kind;
import org.junit.jupiter.api.Test;

class MapRulesTest {
    private static final Switches ON = new Switches(true, true, true, true, true);

    private static Facts facts(Kind kind, Switches sw, Holds holds, boolean speciesBlocks, boolean ghoul, boolean ours) {
        return new Facts(kind, sw, holds, speciesBlocks, ghoul, ours);
    }

    private static Do decide(Kind kind, Holds holds) {
        return MapRules.decide(facts(kind, ON, holds, false, false, false));
    }

    @Test
    void oursIsNeverMapped() {
        for (Kind k : Kind.values()) {
            assertEquals(Do.NONE, MapRules.decide(facts(k, ON, Holds.NOTHING, false, false, true)), k.name());
        }
    }

    @Test
    void aSwitchOffIsNothing() {
        assertEquals(Do.NONE, MapRules.decide(facts(Kind.GHOUL, new Switches(true, false, true, true, true), Holds.NOTHING, false, false, false)));
        assertEquals(Do.NONE, MapRules.decide(facts(Kind.WOLF, new Switches(true, true, false, true, true), Holds.NOTHING, false, false, false)));
        assertEquals(Do.NONE, MapRules.decide(facts(Kind.BEASTFOLK, new Switches(true, true, true, false, true), Holds.NOTHING, false, false, false)));
        assertEquals(Do.NONE, MapRules.decide(facts(Kind.BLOODFIEND, new Switches(true, true, true, true, false), Holds.NOTHING, false, false, false)));
    }

    @Test
    void theMasterSwitchOffSwitchesEveryKindOff() {
        Switches off = new Switches(false, true, true, true, true);
        for (Kind k : Kind.values()) {
            assertEquals(Do.NONE, MapRules.decide(facts(k, off, Holds.NOTHING, false, false, false)), k.name());
        }
    }

    @Test
    void theGhoulNeedsNoFactionNoSpeciesAndNotAlreadyAGhoul() {
        assertEquals(Do.MAKE_GHOUL, decide(Kind.GHOUL, Holds.NOTHING));
        assertEquals(Do.NONE, MapRules.decide(facts(Kind.GHOUL, ON, Holds.NOTHING, true, false, false)));
        assertEquals(Do.NONE, MapRules.decide(facts(Kind.GHOUL, ON, Holds.NOTHING, false, true, false)));
        for (Holds h : new Holds[] {Holds.VAMPIRE, Holds.WEREWOLF, Holds.HUNTER, Holds.OTHER}) {
            assertEquals(Do.NONE, decide(Kind.GHOUL, h), h.name());
        }
    }

    @Test
    void aWolfNeedsNoFaction() {
        assertEquals(Do.MAKE_WEREWOLF, decide(Kind.WOLF, Holds.NOTHING));
        assertEquals(Do.MAKE_WEREWOLF, decide(Kind.BEASTFOLK, Holds.NOTHING));
    }

    @Test
    void aHunterAVampireAnOriginalAHybridAreNeverMadeWolves() {
        for (Kind k : new Kind[] {Kind.WOLF, Kind.BEASTFOLK}) {
            for (Holds h : new Holds[] {Holds.VAMPIRE, Holds.HUNTER, Holds.OTHER}) {
                assertEquals(Do.NONE, decide(k, h), k + " " + h);
            }
            assertEquals(Do.NONE, MapRules.decide(facts(k, ON, Holds.NOTHING, true, false, false)), k + " with a species that blocks");
        }
    }

    @Test
    void aWitchAndASiphonerCanBeWolves() {
        // the caller passes speciesBlocks=false for a witch or a siphoner: the species flag is not part of the wolf rule beyond that
        assertEquals(Do.MAKE_WEREWOLF, MapRules.decide(facts(Kind.WOLF, ON, Holds.NOTHING, false, false, false)));
    }

    @Test
    void anAlreadyWerewolfIsLeftAlone() {
        assertEquals(Do.NONE, decide(Kind.WOLF, Holds.WEREWOLF));
        assertEquals(Do.NONE, decide(Kind.BEASTFOLK, Holds.WEREWOLF));
    }

    @Test
    void aBloodfiendJoinsOrRaisesButNeverFromAnotherFaction() {
        assertEquals(Do.JOIN_OR_RAISE_VAMPIRE, decide(Kind.BLOODFIEND, Holds.NOTHING));
        assertEquals(Do.JOIN_OR_RAISE_VAMPIRE, decide(Kind.BLOODFIEND, Holds.VAMPIRE));
        for (Holds h : new Holds[] {Holds.WEREWOLF, Holds.HUNTER, Holds.OTHER}) {
            assertEquals(Do.NONE, decide(Kind.BLOODFIEND, h), h.name());
        }
    }

    @Test
    void aSpeciesWithNoFactionIsNotMadeAVampireByABloodfiendPick() {
        assertEquals(Do.NONE, MapRules.decide(facts(Kind.BLOODFIEND, ON, Holds.NOTHING, true, false, false)));
        assertEquals(Do.JOIN_OR_RAISE_VAMPIRE, MapRules.decide(facts(Kind.BLOODFIEND, ON, Holds.VAMPIRE, true, false, false)));
    }

    @Test
    void aGhoulIsNeverRemadeAsABloodfiendOrWolf() {
        for (Kind k : new Kind[] {Kind.WOLF, Kind.BEASTFOLK}) {
            assertEquals(Do.NONE, MapRules.decide(facts(k, ON, Holds.VAMPIRE, false, true, false)));
        }
    }

    @Test
    void aGhoulIsNeverRaisedByABloodfiendPick() {
        assertEquals(Do.NONE, MapRules.decide(facts(Kind.BLOODFIEND, ON, Holds.VAMPIRE, false, true, false)));
    }

    @Test
    void theDecisionNeverNamesARank() {
        for (Do d : Do.values()) {
            assertEquals(false, d.name().contains("RANK") || d.name().contains("ALPHA"), d.name());
        }
    }

    @Test
    void aFloorRaisesAndNeverLowers() {
        assertEquals(10, MapRules.levelAfter(10, 4, 20));
        assertEquals(4, MapRules.levelAfter(1, 4, 20));
        assertEquals(20, MapRules.levelAfter(3, -1, 20));
        assertEquals(20, MapRules.levelAfter(3, 99, 20));
        assertEquals(1, MapRules.levelAfter(0, 0, 20));
    }

    @Test
    void loginIsDueForANewOrChangedRace() {
        assertEquals(true, MapRules.loginDue("tensura:ghoul", null));
        assertEquals(true, MapRules.loginDue("tensura:ghoul", "tensura:direwolf"));
        assertEquals(false, MapRules.loginDue("tensura:ghoul", "tensura:ghoul"));
    }
}
