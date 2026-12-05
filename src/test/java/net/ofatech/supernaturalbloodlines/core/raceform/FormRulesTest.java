package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRules.Facts;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRules.Switch;
import org.junit.jupiter.api.Test;

class FormRulesTest {
    private static RaceFamily family(String id, FormRoute route, Optional<FormRoute.Rite> slow, boolean unchanged) {
        return new RaceFamily(id, Look.CREATURE, route, slow, Optional.empty(), false, unchanged);
    }

    private static final RaceFamily WOLF = family("wolf", new FormRoute.Rite("moon_bound"), Optional.empty(), false);

    private static Facts facts(RaceFamily f, Form current, Set<String> unlocked, long now, long switchedAt) {
        return new Facts(f, current, unlocked, Set.of(), false, now, switchedAt, 600, false, true);
    }

    @Test
    void okAtExactlyTheCooldown() {
        Set<String> open = Set.of("rite:moon_bound");
        assertEquals(Switch.OK, FormRules.canSwitch(facts(WOLF, Form.TRUE, open, 700, 100), Form.HUMAN));
        assertEquals(Switch.COOLDOWN, FormRules.canSwitch(facts(WOLF, Form.TRUE, open, 699, 100), Form.HUMAN));
    }

    @Test
    void lockedWithoutTheRoute() {
        assertEquals(Switch.LOCKED, FormRules.canSwitch(facts(WOLF, Form.TRUE, Set.of(), 5000, 0), Form.HUMAN));
    }

    @Test
    void sameFormIsSame() {
        assertEquals(Switch.SAME, FormRules.canSwitch(facts(WOLF, Form.TRUE, Set.of("rite:moon_bound"), 5000, 0), Form.TRUE));
    }

    @Test
    void moonLockBlocksHumanOnly() {
        Set<String> open = Set.of("rite:moon_bound");
        Facts toHuman = new Facts(WOLF, Form.TRUE, open, Set.of(), false, 5000, 0, 600, true, true);
        assertEquals(Switch.MOON, FormRules.canSwitch(toHuman, Form.HUMAN));
        Facts toTrue = new Facts(WOLF, Form.HUMAN, open, Set.of(), false, 5000, 0, 600, true, true);
        assertEquals(Switch.OK, FormRules.canSwitch(toTrue, Form.TRUE));
    }

    @Test
    void possessionFamiliesAnswerGolem() {
        RaceFamily daemon = family("daemon", new FormRoute.Possession(), Optional.empty(), false);
        assertEquals(Switch.GOLEM, FormRules.canSwitch(facts(daemon, Form.TRUE, Set.of(), 5000, 0), Form.HUMAN));
        assertEquals(Switch.GOLEM, FormRules.canSwitch(facts(daemon, Form.HUMAN, Set.of(), 5000, 0), Form.TRUE));
    }

    @Test
    void unchangedFamilyIsNoForm() {
        RaceFamily elf = family("human", new FormRoute.None(), Optional.empty(), true);
        assertEquals(Switch.NO_FORM, FormRules.canSwitch(facts(elf, Form.TRUE, Set.of(), 5000, 0), Form.HUMAN));
    }

    @Test
    void evolutionFamilyHasNoSwitch() {
        RaceFamily goblin = family("goblin", new FormRoute.Evolution(java.util.List.of("tensura:hobgoblin")), Optional.empty(), false);
        assertEquals(Switch.NO_FORM, FormRules.canSwitch(facts(goblin, Form.TRUE, Set.of(), 5000, 0), Form.HUMAN));
    }

    @Test
    void offIsOff() {
        Facts off = new Facts(WOLF, Form.TRUE, Set.of("rite:moon_bound"), Set.of(), false, 5000, 0, 600, false, false);
        assertEquals(Switch.OFF, FormRules.canSwitch(off, Form.HUMAN));
    }

    @Test
    void cooldownLeftNeverNegative() {
        assertEquals(0, FormRules.cooldownLeft(1000, 0, 600));
        assertEquals(500, FormRules.cooldownLeft(100, 0, 600));
    }

    @Test
    void skillRouteNeedsTheOwnedSkill() {
        RaceFamily kitsune = family("kitsune", new FormRoute.Skill("tensura:beast_transformation"), Optional.empty(), false);
        assertFalse(FormRules.humanAvailable(kitsune, Set.of(), Set.of(), false));
        assertTrue(FormRules.humanAvailable(kitsune, Set.of(), Set.of("tensura:beast_transformation"), false));
        Facts owned = new Facts(kitsune, Form.TRUE, Set.of(), Set.of("tensura:beast_transformation"), false, 5000, 0, 600, false, true);
        assertEquals(Switch.OK, FormRules.canSwitch(owned, Form.HUMAN));
    }

    @Test
    void slowRiteAlsoOpensHuman() {
        RaceFamily goblin = family("goblin", new FormRoute.Evolution(java.util.List.of("tensura:hobgoblin")),
                Optional.of(new FormRoute.Rite("second_shape")), false);
        assertTrue(FormRules.humanAvailable(goblin, Set.of("rite:second_shape"), Set.of(), false));
        assertFalse(FormRules.humanAvailable(goblin, Set.of(), Set.of(), false));
        Facts f = facts(goblin, Form.TRUE, Set.of("rite:second_shape"), 5000, 0);
        assertEquals(Switch.OK, FormRules.canSwitch(f, Form.HUMAN));
    }

    @Test
    void aRiteServesItsOwnFamilyAndTheSlowOneAndRefusesTheRest() {
        assertEquals(FormRules.Serve.PRIMARY, FormRules.serve(WOLF, "moon_bound"));
        assertEquals(FormRules.Serve.WRONG, FormRules.serve(WOLF, "feast"));
        RaceFamily goblin = family("goblin", new FormRoute.Evolution(java.util.List.of("tensura:hobgoblin")), Optional.of(new FormRoute.Rite("second_shape")), false);
        assertEquals(FormRules.Serve.SLOW, FormRules.serve(goblin, "second_shape"));
        assertEquals(FormRules.Serve.NAMING, FormRules.serve(goblin, "feast"));
        assertEquals(FormRules.Serve.NONE, FormRules.serve(family("elf", new FormRoute.None(), Optional.empty(), true), "second_shape"));
        assertEquals(FormRules.Serve.NONE, FormRules.serve(family("daemon", new FormRoute.Possession(), Optional.empty(), false), "second_shape"));
        assertEquals(FormRules.Serve.NONE, FormRules.serve(family("kit", new FormRoute.Skill("tensura:beast_transformation"), Optional.empty(), false), "second_shape"));
    }

    @Test
    void keepUnlockedDropsRoutesTheNewFamilyLacks() {
        RaceFamily orc = family("orc", new FormRoute.Rite("feast"), Optional.empty(), false);
        Set<String> held = Set.of("rite:moon_bound", "rite:feast");
        assertEquals(Set.of("rite:moon_bound"), FormRules.keepUnlocked(held, WOLF));
        assertEquals(Set.of("rite:feast"), FormRules.keepUnlocked(held, orc));
        RaceFamily goblin = family("goblin", new FormRoute.Evolution(java.util.List.of()), Optional.of(new FormRoute.Rite("second_shape")), false);
        assertEquals(Set.of(), FormRules.keepUnlocked(held, goblin));
    }
}
