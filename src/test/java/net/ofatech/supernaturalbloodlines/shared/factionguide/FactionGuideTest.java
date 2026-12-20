package net.ofatech.supernaturalbloodlines.shared.factionguide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FactionGuideTest {
    private static JsonObject lang(String name) throws Exception {
        try (var in = FactionGuideTest.class.getResourceAsStream("/assets/supernaturalbloodlines/lang/" + name + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void noFactionModsNoChapters() {
        assertEquals(List.of(), FactionGuide.ids(false, false));
        assertEquals(List.of(), FactionGuide.ids(false, true), "Werewolves is a Vampirism faction: nothing without Vampirism");
        List<String> v = FactionGuide.ids(true, false);
        assertTrue(v.stream().allMatch(id -> id.startsWith("vampirism_")), v.toString());
        assertTrue(FactionGuide.ids(true, true).containsAll(List.of("werewolves_werewolf", "werewolves_leveling")));
    }

    @Test
    void ourKeysAreInBothLanguages() throws Exception {
        JsonObject en = lang("en_us");
        JsonObject pt = lang("pt_br");
        for (String k : List.of("locked", "locked.hint", "locked.hint.met", "locked.hint.item", "locked.hint.faction", "reached", "legend", "hunter_trainer", "tip_label", "levels", "level", "blood", "structure", "creatures",
                "unknown_table", "from_mod")) {
            assertTrue(en.has(FactionGuide.OURS + k) && pt.has(FactionGuide.OURS + k), k);
        }
        for (FactionGuide.Chapter c : FactionGuide.CHAPTERS) {
            for (FactionGuide.Part p : c.parts()) {
                if (p instanceof FactionGuide.Tip t) {
                    assertTrue(en.has(t.key()) && pt.has(t.key()), t.key());
                    assertEquals(count(en.get(t.key()).getAsString()), count(pt.get(t.key()).getAsString()), "argument count differs: " + t.key());
                    // what FactionGuideView.tipArgs gives: the top level, a count and a name per item, and the vampire's blood total
                    long given = t.args().table == null ? 0 : 1 + 2L * FactionLevels.tipItems(t.args()).size() + FactionLevels.tipLabels(t.args()).size();
                    assertEquals(given, count(en.get(t.key()).getAsString()), "the text and its arguments differ: " + t.key());
                }
            }
        }
    }

    private static long count(String s) {
        return s.chars().filter(ch -> ch == '%').count();
    }

    @Test
    void lockedUntilAnyUnlockIdIsFound() {
        assertTrue(FactionGuide.unlocked(List.of(), Set.of()));
        assertFalse(FactionGuide.unlocked(List.of("a", "b"), Set.of("c")));
        assertTrue(FactionGuide.unlocked(List.of("a", "b"), Set.of("b")));
    }

    @Test
    void discoveredHoldsEveryLevelUpToTheCurrentAndOnlyWatchedThings() {
        Set<String> d = FactionGuide.discovered(FactionGuide.WEREWOLF, 3, List.of("werewolves:liver", "minecraft:dirt"), List.of("vampirism:hunter_trainer", "minecraft:cow"));
        assertTrue(d.containsAll(List.of("faction:werewolves:werewolf", "level:werewolves:werewolf:1", "level:werewolves:werewolf:2", "level:werewolves:werewolf:3",
                "item:werewolves:liver", "met:vampirism:hunter_trainer")), d.toString());
        assertFalse(d.contains("item:minecraft:dirt") || d.contains("met:minecraft:cow") || d.contains("level:werewolves:werewolf:4"), d.toString());
        assertTrue(FactionGuide.discovered(null, 0, List.of(), List.of()).isEmpty());
    }

    @Test
    void reachedAndRowsShown() {
        List<String> found = List.of("level:vampirism:vampire:1", "level:vampirism:vampire:4", "level:werewolves:werewolf:9", "level:vampirism:vampire:x");
        assertEquals(4, FactionGuide.reached(found, FactionGuide.VAMPIRE));
        assertEquals(0, FactionGuide.reached(found, FactionGuide.HUNTER));
        assertTrue(FactionGuide.rowShown(5, 4));
        assertFalse(FactionGuide.rowShown(6, 4));
        assertTrue(FactionGuide.rowShown(2, 1), "a level 1 member can read the first level-up");
    }

    @Test
    void everyChapterOfAFactionOpensForItsMembers() {
        for (FactionGuide.Chapter c : FactionGuide.CHAPTERS) {
            String faction = c.mod().equals("werewolves") ? FactionGuide.WEREWOLF : c.id().contains("hunter") ? FactionGuide.HUNTER : FactionGuide.VAMPIRE;
            assertTrue(FactionGuide.unlocked(c.unlock(), FactionGuide.discovered(faction, 1, List.of(), List.of())), c.id());
        }
    }

    @Test
    void totalsAddTheRightCells() {
        List<FactionLevels.Row> rows = List.of(new FactionLevels.Row(2, List.of(new FactionLevels.Cell("werewolves:liver", 3, null), new FactionLevels.Cell(null, 50, FactionLevels.CREATURES))),
                new FactionLevels.Row(3, List.of(new FactionLevels.Cell("werewolves:liver", 4, null), new FactionLevels.Cell(null, 75, FactionLevels.CREATURES))));
        assertEquals(7, FactionLevels.total(rows, "werewolves:liver", null));
        assertEquals(125, FactionLevels.total(rows, null, FactionLevels.CREATURES));
        assertEquals(0, FactionLevels.total(rows, "werewolves:cracked_bone", null));
    }
}
