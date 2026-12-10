package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class RacePinMigrationTest {
    private static final List<Boolean> NONE = List.of(false, false, false, false, false, false);
    private static final List<Boolean> ALL_EMPTY = List.of(true, true, true, true, true, true);

    @Test
    void emptyTensuraSlotReceivesThePin() {
        RacePinMigration.Plan plan = RacePinMigration.plan(List.of(false, false, true, false, false, false), ALL_EMPTY);
        assertEquals(List.of(2), plan.moveTo());
        assertEquals(List.of(2), plan.clearLoadout());
    }

    @Test
    void occupiedTensuraSlotIsNeverOverwritten() {
        RacePinMigration.Plan plan = RacePinMigration.plan(List.of(true, false, false, false, false, false), List.of(false, true, true, true, true, true));
        assertEquals(List.of(), plan.moveTo());
        assertEquals(List.of(0), plan.clearLoadout(), "the old pin is cleared either way");
    }

    @Test
    void onlyOneSlotGetsTheSkillWhenSeveralWerePinned() {
        // a Tensura skill can be in one slot of a preset; the first empty one wins
        RacePinMigration.Plan plan = RacePinMigration.plan(List.of(true, false, false, true, false, false), List.of(false, true, true, true, true, true));
        assertEquals(List.of(3), plan.moveTo());
        assertEquals(List.of(0, 3), plan.clearLoadout());
    }

    @Test
    void noPinNoChange() {
        RacePinMigration.Plan plan = RacePinMigration.plan(NONE, ALL_EMPTY);
        assertEquals(List.of(), plan.moveTo());
        assertEquals(List.of(), plan.clearLoadout());
    }
}
