package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.appearance.RacePreviewPlan.Shot;
import org.junit.jupiter.api.Test;

class RacePreviewPlanTest {
    @Test
    void aChangingRaceShowsBothForms() {
        assertEquals(List.of(Shot.TRUE, Shot.HUMAN), RacePreviewPlan.of(true, false, false));
    }

    @Test
    void aHumanLikeOrUnknownRaceShowsOneAsYouLookShot() {
        assertEquals(List.of(Shot.MARKS), RacePreviewPlan.of(true, true, false));
        assertEquals(List.of(Shot.MARKS), RacePreviewPlan.of(false, false, false));
    }

    @Test
    void aRaceAnotherModDrawsShowsNothing() {
        assertEquals(List.of(), RacePreviewPlan.of(true, false, true));
    }

    @Test
    void labelsAreTrueAndHumanFormTogetherOrAsYouLookAlone() {
        assertEquals("supernaturalbloodlines.race_preview.true", RacePreviewPlan.labelKey(Shot.TRUE));
        assertEquals("supernaturalbloodlines.race_preview.human", RacePreviewPlan.labelKey(Shot.HUMAN));
        assertEquals("supernaturalbloodlines.race_preview.marks", RacePreviewPlan.labelKey(Shot.MARKS));
    }
}
