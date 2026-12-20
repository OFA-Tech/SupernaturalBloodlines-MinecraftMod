package net.ofatech.supernaturalbloodlines.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** Guide codex Task 1 (spec 5.3): the old bosses chapter is cut into one key per paragraph, the same keys in both languages, and the codex UI keys exist. */
class BossSplitLangTest {
    private static final String G = "supernaturalbloodlines.hub.guide.";

    /** Every paragraph key of the old body, in the order of the spec's table. */
    static final List<String> PARAGRAPHS = List.of("boss.intro.p1", "boss.intro.p2", "boss.mikael.p1", "boss.klaus.p1", "boss.klaus.p2", "boss.elijah.p1", "boss.elijah.p2",
            "boss.rebekah.p1", "boss.rebekah.p2", "boss.kol.p1", "boss.kol.p2", "boss.finn.p1", "boss.finn.p2", "boss.finn.p3", "boss.deucalion.p1", "boss.deucalion.p2",
            "boss.deucalion.p3", "boss.deucalion.p4", "boss.peter_hale.p1", "boss.peter_hale.p2", "boss.peter_hale.p3", "boss.peter_hale.p4", "boss.beast_of_gevaudan.p1",
            "boss.beast_of_gevaudan.p2", "boss.beast_of_gevaudan.p3", "boss.beast_of_gevaudan.p4", "rule.cloaking.p1", "rule.linking_spell.p1", "rule.linking_spell.p2",
            "rule.linking_spell.p3", "rule.valet_pike.p1", "rule.white_oak.p1", "rule.white_oak.p2");

    static final List<String> BOSSES = List.of("mikael", "klaus", "elijah", "rebekah", "kol", "finn", "deucalion", "peter_hale", "beast_of_gevaudan");

    static final List<String> UI = List.of("rule.cloaking", "rule.linking_spell", "rule.valet_pike", "rule.white_oak", "group.bosses", "group.rules", "group.diaries",
            "section.start", "section.start.intro", "section.kind", "section.kind.intro", "section.powers", "section.powers.intro", "section.factions", "section.factions.intro",
            "section.bestiary", "section.bestiary.intro", "section.lore", "section.lore.intro", "landing.intro", "continue", "bookmarks", "bookmarks.empty", "bookmark.add",
            "bookmark.remove", "search", "search.hint", "search.empty", "crumb.root", "back", "prev", "next", "count", "count.narrate", "result.section", "bosses.link");

    private static JsonObject lang(String code) throws Exception {
        try (var in = new InputStreamReader(BossSplitLangTest.class.getResourceAsStream("/assets/supernaturalbloodlines/lang/" + code + ".json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        }
    }

    private static Set<String> splitKeys(JsonObject lang) {
        Set<String> keys = new TreeSet<>();
        for (String k : lang.keySet()) {
            if (k.matches("^supernaturalbloodlines\\.hub\\.guide\\.(boss|rule)\\..*")) {
                keys.add(k);
            }
        }
        return keys;
    }

    @Test
    void theSplitKeysAreTheSameInBothLanguages() throws Exception {
        assertEquals(splitKeys(lang("en_us")), splitKeys(lang("pt_br")));
    }

    @Test
    void theOldBodyIsGone() throws Exception {
        for (String code : List.of("en_us", "pt_br")) {
            assertFalse(lang(code).has(G + "bosses.body"), code + " still has bosses.body");
        }
    }

    @Test
    void everyBossHasAFirstParagraphAndEveryKeyExists() throws Exception {
        for (String code : List.of("en_us", "pt_br")) {
            JsonObject lang = lang(code);
            for (String b : BOSSES) {
                assertTrue(lang.has(G + "boss." + b + ".p1"), code + ": no first paragraph for " + b);
            }
            List<String> missing = new ArrayList<>();
            for (String k : PARAGRAPHS) {
                if (!lang.has(G + k)) {
                    missing.add(k);
                }
            }
            for (String k : UI) {
                if (!lang.has(G + k)) {
                    missing.add(k);
                }
            }
            assertTrue(missing.isEmpty(), code + " is missing " + missing);
            assertEquals("%s / %s", lang.get(G + "count").getAsString(), code);
        }
    }

    @Test
    void theParagraphsHoldTheWholeOldChapter() throws Exception {
        assertLength("en_us", 8945);
        assertLength("pt_br", 9693);
    }

    private static void assertLength(String code, int old) throws Exception {
        JsonObject lang = lang(code);
        int total = 0;
        for (String k : PARAGRAPHS) {
            assertTrue(lang.has(G + k), code + ": no " + k);
            total += lang.get(G + k).getAsString().length();
        }
        assertTrue(Math.abs(total - old) <= old * 0.02, code + ": the paragraphs hold " + total + " characters, the old chapter " + old);
    }
}
