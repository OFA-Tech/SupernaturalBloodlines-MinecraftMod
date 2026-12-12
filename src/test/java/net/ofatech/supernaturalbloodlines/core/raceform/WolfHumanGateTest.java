package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class WolfHumanGateTest {
    private static RaceFamily family(FormRoute route, boolean unchanged) {
        return new RaceFamily("lizardman", Look.CREATURE, route, Optional.empty(), Optional.empty(), false, unchanged);
    }

    private static final RaceFamily LIZARDMAN = family(new FormRoute.Rite("second_shape"), false);

    @Test
    void aRaceThatIsNotHumanLikeNeedsOurHumanForm() {
        assertFalse(WolfHumanGate.allowed(false, LIZARDMAN, Set.of(), Set.of(), false));
        assertTrue(WolfHumanGate.allowed(false, LIZARDMAN, Set.of("rite:second_shape"), Set.of(), false), "the rite has been done");
    }

    @Test
    void aHumanLikeRaceIsAlwaysAllowed() {
        assertTrue(WolfHumanGate.allowed(true, LIZARDMAN, Set.of(), Set.of(), false));
        assertTrue(WolfHumanGate.allowed(false, family(new FormRoute.Rite("x"), true), Set.of(), Set.of(), false), "a family that looks human already");
        assertTrue(WolfHumanGate.allowed(false, null, Set.of(), Set.of(), false), "a race with no row in the family table");
    }

    @Test
    void aFamilyWithNoWayToAHumanFormIsNotLockedOutForever() {
        assertTrue(WolfHumanGate.allowed(false, family(new FormRoute.None(), false), Set.of(), Set.of(), false));
        assertTrue(WolfHumanGate.allowed(false, family(new FormRoute.Evolution(List.of("a")), false), Set.of(), Set.of(), false));
    }

    @Test
    void aSkillRouteNeedsTheSkill() {
        RaceFamily skill = family(new FormRoute.Skill("shapeshift"), false);
        assertFalse(WolfHumanGate.allowed(false, skill, Set.of(), Set.of(), false));
        assertTrue(WolfHumanGate.allowed(false, skill, Set.of(), Set.of("shapeshift"), false));
    }
}
