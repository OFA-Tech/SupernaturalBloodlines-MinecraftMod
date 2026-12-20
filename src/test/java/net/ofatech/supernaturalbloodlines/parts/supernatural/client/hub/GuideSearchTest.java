package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideSearch.Doc;
import org.junit.jupiter.api.Test;

class GuideSearchTest {
    private static List<String> ids(List<Doc> docs) {
        return docs.stream().map(Doc::id).toList();
    }

    @Test
    void foldStripsAccents() {
        assertEquals("gevaudan", GuideSearch.fold("Gévaudan"));
        assertEquals("diarios", GuideSearch.fold("Diários"));
    }

    @Test
    void minTwoChars() {
        List<Doc> index = List.of(new Doc("a", "s", "Abc", ""));
        assertTrue(GuideSearch.find(index, "a").isEmpty());
        assertTrue(GuideSearch.find(index, "").isEmpty());
        assertTrue(GuideSearch.find(index, "á ").isEmpty(), "one letter after folding and trimming");
        assertEquals(List.of("a"), ids(GuideSearch.find(index, "ab")));
    }

    @Test
    void titleBeforeBody() {
        List<Doc> index = List.of(new Doc("body1", "s", "Moon", "the Beast of Gévaudan"), new Doc("title", "s", "Gévaudan", "x"), new Doc("body2", "s", "Other", "GEVAUDAN"),
                new Doc("none", "s", "Klaus", null));
        assertEquals(List.of("title", "body1", "body2"), ids(GuideSearch.find(index, "gevaudan")));
    }

    @Test
    void capAt50() {
        List<Doc> index = new ArrayList<>();
        for (int i = 0; i < 80; i++) {
            index.add(new Doc("d" + i, "s", "Wolf " + i, ""));
        }
        List<Doc> found = GuideSearch.find(index, "wolf");
        assertEquals(50, found.size());
        assertEquals("d0", found.get(0).id());
    }

    @Test
    void lockedNeverMatches() {
        List<GuideSections.Entry> entries = List.of(new GuideSections.Entry("vampirism_start", "factions", "vampirism", GuideSections.Kind.FACTION),
                new GuideSections.Entry("vampirism_hunter", "factions", "vampirism", GuideSections.Kind.FACTION));
        Set<String> unlocked = Set.of("vampirism_start");
        List<Doc> index = GuideSearch.index(entries, unlocked::contains, e -> "Title " + e.id(), e -> "secret hunter text");
        assertEquals(List.of("vampirism_start"), ids(index));
        assertEquals(new Doc("vampirism_start", "factions", "Title vampirism_start", "secret hunter text"), index.get(0));
        assertEquals(List.of("vampirism_start"), ids(GuideSearch.find(index, "hunter")), "the locked hunter chapter is never found");
    }
}
