package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalRace;
import net.ofatech.supernaturalbloodlines.core.supernatural.TaskSpec;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubModel;
import net.ofatech.supernaturalbloodlines.shared.hub.TaskState;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.SourceTag;
import org.junit.jupiter.api.Test;

/** A real 07-hunters ladder step, classified by HubModel.source as the ladder file gives it. */
class QuestFilterPanelHunterLadderTest {
    private static final TaskSpec STEP = new TaskSpec("L-HUN-1a", TaskSpec.Detector.LEVEL, Map.of("faction", "vampirism:hunter", "mod", "vampirism"), 3, null, null, false, List.of());

    private static HubModel.TaskRow step() {
        return new HubModel.TaskRow(SupernaturalRace.HUNTER, STEP, TaskState.OPEN, 0, 3, true, HubModel.source(STEP),
                new HubModel.TaskText("L-HUN-1a", "L-HUN-1a", List.of(), null, null), List.of());
    }

    private static List<String> ids(List<HubModel.TaskRow> rows) {
        return rows.stream().map(r -> r.task().id()).toList();
    }

    @Test
    void aHunterLadderStepIsUnderTheHunterTabAndAll() {
        QuestFilter q = new QuestFilter(true);
        q.filter(q.filters().indexOf(SourceTag.HNT) + 1);
        assertEquals(List.of("L-HUN-1a"), ids(q.rows(List.of(step()))));
        q.filter(0);
        assertEquals(List.of("L-HUN-1a"), ids(q.rows(List.of(step()))));
    }

    /** The 07-hunters steps show under Hunter and SB, though HubModel.source tags the level steps "hunter" (HNT). */
    @Test
    void aHunterLadderStepIsAlsoUnderSb() {
        QuestFilter q = new QuestFilter(true);
        q.filter(q.filters().indexOf(SourceTag.SB) + 1);
        assertEquals(List.of("L-HUN-1a"), ids(q.rows(List.of(step()))), "SB must keep the hunter ladder's own steps");
    }

    @Test
    void aHunterLadderStepIsUnderSbWithoutVampirismToo() {
        QuestFilter q = new QuestFilter(false);
        q.filter(q.filters().indexOf(SourceTag.SB) + 1);
        assertEquals(List.of("L-HUN-1a"), ids(q.rows(List.of(step()))), "without Vampirism the tab is gone, the step's SB status is not");
    }
}
