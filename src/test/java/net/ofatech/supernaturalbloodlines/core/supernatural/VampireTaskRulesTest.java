package net.ofatech.supernaturalbloodlines.core.supernatural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** R600-R605: a hybrid type takes Vampirism's vampire tasks; each different vampire task completed pays vampire skill points. */
class VampireTaskRulesTest {
    @Test
    void aTaskThatNeedsVampireOnlyStateIsHidden() {
        assertTrue(VampireTaskRules.hidden(List.of("vampirism:infected_creatures")), "infecting creatures needs the infect action");
        assertTrue(VampireTaskRules.hidden(List.of("vampirism:capture_village")));
        assertTrue(VampireTaskRules.hidden(List.of("vampirism:win_village_capture")));
        assertTrue(VampireTaskRules.hidden(List.of("minecraft:gold_ingot", "vampirism:infected_creatures")), "one hidden requirement hides the task");
    }

    @Test
    void aTaskWithOrdinaryRequirementsIsKept() {
        assertFalse(VampireTaskRules.hidden(List.of("vampirism:hunter")), "killing hunters works for a hybrid");
        assertFalse(VampireTaskRules.hidden(List.of("minecraft:gold_ingot", "vampirism:advanced_hunter")));
        assertFalse(VampireTaskRules.hidden(List.of()));
    }

    @Test
    void eachDifferentVampireTaskPaysOnePointAndNothingBelowZero() {
        assertEquals(0, VampireTaskRules.points(0));
        assertEquals(1, VampireTaskRules.points(1));
        assertEquals(7, VampireTaskRules.points(7));
        assertEquals(0, VampireTaskRules.points(-3));
    }

    @Test
    void theRouteIsOurOnlyForAnEligibleHybridAtAVampireBoard() {
        assertTrue(VampireTaskRules.routes(true, true));
        assertFalse(VampireTaskRules.routes(true, false), "no vampire board open: Vampirism's own route");
        assertFalse(VampireTaskRules.routes(false, true), "a plain werewolf, a vampire or anyone else: Vampirism's own route");
        assertFalse(VampireTaskRules.routes(false, false));
    }

    @Test
    void theMinionTasksOpenBySideLevelAndNothingElseDoes() {
        assertEquals(8, VampireTaskRules.minionLevel("vampirism:vampire_minion_binding").getAsInt());
        assertEquals(10, VampireTaskRules.minionLevel("vampirism:vampire_minion_upgrade_simple").getAsInt());
        assertEquals(12, VampireTaskRules.minionLevel("vampirism:vampire_minion_upgrade_enhanced").getAsInt());
        assertEquals(14, VampireTaskRules.minionLevel("vampirism:vampire_minion_upgrade_special").getAsInt());
        assertTrue(VampireTaskRules.minionLevel("vampirism:vampire_lord1").isEmpty(), "a lord task stays locked");
        assertTrue(VampireTaskRules.minionLevel("vampirism:hunter_minion_upgrade_simple").isEmpty());
        assertTrue(VampireTaskRules.minionLevel("vampirism:v_kill1").isEmpty());
    }

    @Test
    void thePoolIsTheCopyPlusTheTaskPoints() {
        assertEquals(12, VampireTaskRules.pool(10, 2));
        assertEquals(2, VampireTaskRules.pool(0, 2));
        assertEquals(10, VampireTaskRules.pool(10, 0));
        assertEquals(10, VampireTaskRules.pool(10, -5), "a bad saved value never takes points away");
    }
}
