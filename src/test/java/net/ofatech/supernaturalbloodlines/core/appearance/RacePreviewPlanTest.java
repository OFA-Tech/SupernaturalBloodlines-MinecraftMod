package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.appearance.RacePreviewPlan.Shot;
import org.junit.jupiter.api.Test;

class RacePreviewPlanTest {
    @Test
    void aChangingRaceShowsBothForms() {
        assertEquals(List.of(Shot.TRUE, Shot.HUMAN), RacePreviewPlan.of(true, false, false, false));
    }

    @Test
    void aHumanLikeRaceShowsItsMarksOrNothing() {
        assertEquals(List.of(Shot.MARKS), RacePreviewPlan.of(true, true, false, true));
        assertEquals(List.of(), RacePreviewPlan.of(true, true, false, false));
        assertEquals(List.of(Shot.MARKS), RacePreviewPlan.of(false, false, false, true));
    }

    @Test
    void aRaceAnotherModDrawsShowsNothing() {
        assertEquals(List.of(), RacePreviewPlan.of(true, false, true, true));
    }

    @Test
    void anUnknownRaceWithNoMarksShowsNothing() {
        assertEquals(List.of(), RacePreviewPlan.of(false, false, false, false));
    }
}
