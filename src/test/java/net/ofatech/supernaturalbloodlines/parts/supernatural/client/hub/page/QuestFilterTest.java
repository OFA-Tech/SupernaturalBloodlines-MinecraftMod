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
        QuestFilter q = new QuestFilter(true);
        int sb = q.filters().indexOf(SourceTag.SB) + 1;
        int vmp = q.filters().indexOf(SourceTag.VMP) + 1;
        int ww = q.filters().indexOf(SourceTag.WW) + 1;
        int enc = q.filters().indexOf(SourceTag.ENC) + 1;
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
        for (boolean vampirism : new boolean[] {true, false}) {
            QuestFilter q = new QuestFilter(vampirism);
            org.junit.jupiter.api.Assertions.assertTrue(q.showsTensura());
            for (int i = 0; i < q.filters().size(); i++) {
                q.filter(i + 1);
                assertEquals(q.filters().get(i) == SourceTag.TEN, q.showsTensura(), q.filters().get(i).name());
            }
        }
    }

    @Test
    void theHunterTabIsThereOnlyWithVampirismAndHoldsTheHunterFactionAndTheHunterLadder() {
        assertEquals(List.of(SourceTag.SB, SourceTag.VMP, SourceTag.HNT, SourceTag.WW, SourceTag.ENC, SourceTag.TEN), new QuestFilter(true).filters());
        org.junit.jupiter.api.Assertions.assertFalse(new QuestFilter(false).filters().contains(SourceTag.HNT), "no Vampirism, no hunters to list");
        org.junit.jupiter.api.Assertions.assertFalse(new QuestFilter(false).labels().contains("HNT"));
        HubModel.TaskRow level = row("hunter level", TaskState.OPEN, "hunter");
        HubModel.TaskRow vampire = row("vampire level", TaskState.OPEN, "vampirism");
        TaskSpec spec = new TaskSpec("prey", null, Map.of(), 1, null, null, false, List.of());
        HubModel.TaskRow ladder = new HubModel.TaskRow(SupernaturalRace.HUNTER, spec, TaskState.OPEN, 0, 1, false, "species", new HubModel.TaskText("prey", "prey", List.of(), null, null), List.of());
        QuestFilter q = new QuestFilter(true);
        q.filter(q.filters().indexOf(SourceTag.HNT) + 1);
        assertEquals(List.of("hunter level", "prey"), ids(q.rows(List.of(level, vampire, ladder))), "HNT: the hunter faction's tasks and our hunter ladder, not the vampire's");
        q.filter(q.filters().indexOf(SourceTag.VMP) + 1);
        assertEquals(List.of("vampire level"), ids(q.rows(List.of(level, vampire, ladder))), "a hunter task is not a vampire task");
        q.filter(q.filters().indexOf(SourceTag.SB) + 1);
        assertEquals(List.of("prey"), ids(q.rows(List.of(level, vampire, ladder))), "our hunter ladder's own tasks stay under SB too");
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
