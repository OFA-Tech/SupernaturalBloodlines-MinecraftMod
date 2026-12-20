package net.ofatech.supernaturalbloodlines.shared.species;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.shared.species.PrestigeQuests.Category;
import net.ofatech.supernaturalbloodlines.shared.species.PrestigeQuests.Row;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PrestigeQuestsTest {

    private static final Map<String, PrestigeQuests.Def> DEFS = Map.of(
            "stextras:daily_novice_kill_slime", new PrestigeQuests.Def("Kill Slime", 8),
            "stextras:daily_novice_name_slime", new PrestigeQuests.Def("Name Slime", 1),
            "stextras:weekly_adept_mine", new PrestigeQuests.Def("Mine Ore", 20),
            "stextras:required_0_kill_ogre", new PrestigeQuests.Def("Kill Ogre", 3));

    @Test
    void rowsGoByStextrasCategoryOrderOpenBeforeDoneAndUnknownIdsAreSkipped() {
        Map<Category, Set<String>> active = new EnumMap<>(Category.class);
        active.put(Category.REQUIRED, Set.of("stextras:required_0_kill_ogre"));
        active.put(Category.DAILY, Set.of("stextras:daily_novice_kill_slime", "stextras:daily_novice_name_slime", "stextras:daily_gone"));
        active.put(Category.WEEKLY, Set.of("stextras:weekly_adept_mine"));
        Map<Category, Set<String>> completed = new EnumMap<>(Category.class);
        completed.put(Category.DAILY, Set.of("stextras:daily_novice_name_slime"));
        Map<String, Integer> progress = Map.of("stextras:daily_novice_kill_slime", 3, "stextras:weekly_adept_mine", 25);

        List<Row> rows = PrestigeQuests.assemble(active, completed, id -> progress.getOrDefault(id, 0), DEFS::get);

        assertEquals(List.of("Kill Slime", "Name Slime", "Mine Ore", "Kill Ogre"), rows.stream().map(Row::name).toList());
        assertEquals(List.of(Category.DAILY, Category.DAILY, Category.WEEKLY, Category.REQUIRED), rows.stream().map(Row::category).toList());
        Row slime = rows.get(0);
        assertEquals(3, slime.progress());
        assertEquals(8, slime.amount());
        assertFalse(slime.done());
        assertTrue(rows.get(1).done(), "a completed quest is done");
        assertEquals(1, rows.get(1).progress(), "a completed quest shows its whole amount");
        assertTrue(rows.get(2).done(), "progress at or past the amount is done");
        assertEquals(20, rows.get(2).progress(), "progress is capped at the amount");
    }

    @Test
    void aCompletedQuestNoLongerActiveIsStillListed() {
        Map<Category, Set<String>> completed = new EnumMap<>(Category.class);
        completed.put(Category.REQUIRED, Set.of("stextras:required_0_kill_ogre"));
        List<Row> rows = PrestigeQuests.assemble(Map.of(), completed, id -> 0, DEFS::get);
        assertEquals(1, rows.size());
        assertTrue(rows.get(0).done());
    }

    @Test
    void categoriesUseOurKeysAndNamesTryAStextrasKeyFirst() {
        assertEquals("supernaturalbloodlines.hub.quests.prestige.daily", Category.DAILY.key());
        assertEquals("supernaturalbloodlines.hub.quests.prestige.weekly", Category.WEEKLY.key());
        assertEquals("supernaturalbloodlines.hub.quests.prestige.repeatable", Category.REPEATABLE.key());
        assertEquals("supernaturalbloodlines.hub.quests.prestige.required", Category.REQUIRED.key());
        Row row = new Row(Category.DAILY, "stextras:daily_novice_kill_slime", "Kill Slime", 0, 8, false);
        assertEquals(net.minecraft.network.chat.Component.translatableWithFallback("stextras.quest.daily_novice_kill_slime", "Kill Slime"), row.title());
    }

    @Test
    void theRefreshIsDueOnlyAfterTenSeconds() {
        assertFalse(PrestigeQuests.due(9_000, 0));
        assertFalse(PrestigeQuests.due(10_000, 0));
        assertTrue(PrestigeQuests.due(10_001, 0));
        assertTrue(PrestigeQuests.due(0, Long.MIN_VALUE / 2), "the first call is due");
    }

    @Test
    void withoutStextrasThereIsNothingAndNoCrash() {
        assertEquals(List.of(), PrestigeQuests.read());
        assertFalse(PrestigeQuests.available());
        assertNull(PrestigeQuests.refreshType(), "no packet type, so the client never checks or sends");
        assertFalse(PrestigeQuests.requestRefresh(Long.MAX_VALUE / 2));
    }
}
