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

class QuestFilterTest {
    private static HubModel.TaskRow row(String id, TaskState state) {
        TaskSpec spec = new TaskSpec(id, null, Map.of(), 1, null, null, false, List.of());
        return new HubModel.TaskRow(SupernaturalRace.HUMAN, spec, state, 0, 1, false, "species", new HubModel.TaskText(id, id, List.of(), null, null), List.of());
    }

    private static List<String> ids(List<HubModel.TaskRow> rows) {
        return rows.stream().map(r -> r.task().id()).toList();
    }

    @Test
    void aMixedOneOfStepIsSplitUnderTheVampireAndWerewolfTabsAndWholeUnderAllAndSb() {
        HubModel.TaskRow wolf = row("w", TaskState.OPEN, "werewolves");
        HubModel.TaskRow vampire = row("v", TaskState.OPEN, "vampirism");
        HubModel.TaskRow vampireTasks = row("t", TaskState.CLAIMED, "vampirism");
        TaskSpec group = new TaskSpec("g", null, Map.of(), 0, null, null, false, List.of(wolf.task(), vampire.task(), vampireTasks.task()));
        HubModel.TaskRow mixed = new HubModel.TaskRow(SupernaturalRace.HYBRID, group, TaskState.OPEN, 0, 1, true, "species", wolf.text(), List.of(wolf, vampire, vampireTasks));
        HubModel.TaskRow plain = row("p", TaskState.OPEN, "werewolves");
        List<HubModel.TaskRow> tasks = List.of(mixed, plain);
        QuestFilter q = new QuestFilter();
        int sb = QuestFilter.FILTERS.indexOf(SourceTag.SB) + 1;
        int vmp = QuestFilter.FILTERS.indexOf(SourceTag.VMP) + 1;
        int ww = QuestFilter.FILTERS.indexOf(SourceTag.WW) + 1;
        int enc = QuestFilter.FILTERS.indexOf(SourceTag.ENC) + 1;
        assertEquals(List.of("g", "p"), ids(q.rows(tasks)), "All keeps the whole step");
        q.filter(sb);
        assertEquals(List.of("g"), ids(q.rows(tasks)), "SB keeps the whole step");
        q.filter(vmp);
        assertEquals(List.of("v", "t"), ids(q.rows(tasks)), "VMP lists only the vampire parts");
        q.filter(ww);
        assertEquals(List.of("w", "p"), ids(q.rows(tasks)), "WW lists only the werewolf parts");
        q.filter(enc);
        assertEquals(List.of(), ids(q.rows(tasks)));
        q.filter(vmp);
        q.toggleHideDone();
        assertEquals(List.of("v"), ids(q.rows(tasks)), "hide finished hides a finished part");
        HubModel.LadderView ladder = new HubModel.LadderView(SupernaturalRace.HYBRID, List.of(), java.util.Optional.empty(), tasks);
        assertEquals("g", QuestFilter.whole(List.of(ladder), vampire).task().id(), "the detail of a split part is the whole step");
        assertEquals("p", QuestFilter.whole(List.of(ladder), plain).task().id());
    }

    @Test
    void theTensuraRowsAreUnderAllAndTenOnly() {
        QuestFilter q = new QuestFilter();
        org.junit.jupiter.api.Assertions.assertTrue(q.showsTensura());
        for (int i = 0; i < QuestFilter.FILTERS.size(); i++) {
            q.filter(i + 1);
            assertEquals(QuestFilter.FILTERS.get(i) == SourceTag.TEN, q.showsTensura(), QuestFilter.FILTERS.get(i).name());
        }
    }

    private static HubModel.TaskRow row(String id, TaskState state, String source) {
        TaskSpec spec = new TaskSpec(id, null, Map.of(), 1, null, null, false, List.of());
        return new HubModel.TaskRow(SupernaturalRace.HUMAN, spec, state, 0, 1, false, source, new HubModel.TaskText(id, id, List.of(), null, null), List.of());
    }

    @Test
    void aSkillQuestCardCanBeThePickedOne() {
        HubModel.TaskRow ladder = row("ladder", TaskState.OPEN);
        HubModel.TaskRow skill = row("skill", TaskState.OPEN);
        assertEquals("skill", QuestFilter.choose(List.of(ladder), List.of(skill), "skill").orElseThrow().task().id());
    }

    @Test
    void withNothingPickedTheLadderTaskComesFirstThenTheSkillQuest() {
        HubModel.TaskRow ladder = row("ladder", TaskState.OPEN);
        HubModel.TaskRow skill = row("skill", TaskState.OPEN);
        assertEquals("ladder", QuestFilter.choose(List.of(ladder), List.of(skill), null).orElseThrow().task().id());
        assertEquals("skill", QuestFilter.choose(List.of(), List.of(skill), null).orElseThrow().task().id());
    }

    @Test
    void aClaimableSkillQuestIsChosenBeforeAnOpenLadderTask() {
        HubModel.TaskRow ladder = row("ladder", TaskState.OPEN);
        HubModel.TaskRow skill = row("skill", TaskState.CLAIMABLE);
        assertEquals("skill", QuestFilter.choose(List.of(ladder), List.of(skill), null).orElseThrow().task().id());
    }
}
