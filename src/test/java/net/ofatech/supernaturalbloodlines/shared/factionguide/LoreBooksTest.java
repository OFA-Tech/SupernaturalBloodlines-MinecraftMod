package net.ofatech.supernaturalbloodlines.shared.factionguide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LoreBooksTest {
    @Test
    void idsNameTheirGroupAndBook() {
        String id = LoreBooks.id(LoreBooks.VAMPIRISM, "report1");
        assertEquals("lore:vampirism/report1", id);
        assertEquals(LoreBooks.VAMPIRISM, LoreBooks.group(id));
        assertNull(LoreBooks.group("item:vampirism:vampire_book"), "a faction id is not a lore id");
    }

    @Test
    void groupsAppearOnlyWithTheirMod() {
        assertEquals(List.of(), LoreBooks.groups(false, m -> false));
        assertEquals(List.of(LoreBooks.OURS), LoreBooks.groups(true, m -> false));
        assertEquals(List.of(LoreBooks.OURS, LoreBooks.VAMPIRISM, LoreBooks.TWILIGHT, LoreBooks.GRAVEYARD), LoreBooks.groups(true, m -> true));
        assertEquals(List.of(LoreBooks.GRAVEYARD), LoreBooks.groups(false, "graveyard"::equals));
    }

    @Test
    void twilightBooksAreKnownByTheirTitleAndAuthorKeys() {
        String author = "twilightforest.book.author";
        assertEquals(LoreBooks.id(LoreBooks.TWILIGHT, "lichtower"), LoreBooks.twilight("twilightforest.book.lichtower", author));
        assertNull(LoreBooks.twilight("twilightforest.book.lichtower", "Steve"), "a book a player signed with the title is not the mod's");
        assertNull(LoreBooks.twilight("twilightforest.book.unknown", author), "the fallback book is not lore");
        assertNull(LoreBooks.twilight("My own book", author));
        assertNull(LoreBooks.twilight(null, author));
    }

    @Test
    void ourBooksAreKnownByTheirFirstPageKey() {
        assertEquals(LoreBooks.id(LoreBooks.OURS, "hale_fire"), LoreBooks.ours("supernaturalbloodlines.lore.hale_fire.page1"));
        assertNull(LoreBooks.ours("supernaturalbloodlines.lore.hale_fire.page2"));
        assertNull(LoreBooks.ours("supernaturalbloodlines.lore.made_up.page1"));
    }

    @Test
    void ourBooksHaveTitleAuthorAndPagesInBothLanguages() throws Exception {
        JsonObject en = lang("en_us");
        JsonObject pt = lang("pt_br");
        for (String b : LoreBooks.OURS_BOOKS) {
            for (String k : List.of(LoreBooks.ourKey(b, "title"), LoreBooks.ourKey(b, "author"), LoreBooks.ourKey(b, "page1"))) {
                assertTrue(en.has(k) && pt.has(k), k);
            }
        }
        for (String k : List.of(".intro", ".found", ".author", ".page")) {
            assertTrue(en.has(LoreBooks.KEY + k) && pt.has(LoreBooks.KEY + k), LoreBooks.KEY + k);
        }
        for (String k : List.of("", ".back")) { // the old Diaries chapter's title and back link: nothing draws them now
            assertTrue(!en.has(LoreBooks.KEY + k) && !pt.has(LoreBooks.KEY + k), "dead key " + LoreBooks.KEY + k);
        }
    }

    @Test
    void vampireBooksAreReadFromTheModsJson() {
        String json = "[{\"id\":\"hunterdiary1\",\"unique\":false,\"tags\":[],\"book\":{\"title\":\"Hunter's diary\",\"author\":\"Unknown\",\"content\":[\"\\u00a7lDay one\\u00a7r\\n A\",\"two\"]}},"
                + "{\"id\":\"broken\",\"book\":{\"title\":\"No pages\",\"author\":\"x\",\"content\":[]}},{\"id\":\"nobook\"}]";
        Map<String, LoreBooks.Book> books = LoreBooks.vampireBooks(new StringReader(json));
        assertEquals(List.of("hunterdiary1"), List.copyOf(books.keySet()), "a book without pages or contents is left out");
        LoreBooks.Book b = books.get("hunterdiary1");
        assertEquals("Hunter's diary", b.title());
        assertEquals("Unknown", b.author());
        assertEquals(List.of("\u00a7lDay one\u00a7r\n A", "two"), b.pages());
        assertTrue(LoreBooks.vampireBooks(new StringReader("not json")).isEmpty());
        assertTrue(LoreBooks.vampireBooks(new StringReader("{}")).isEmpty());
    }

    @Test
    void colourCodesAreDroppedAndStylesKept() {
        assertEquals("\u00a7l[note]\n\nbody\u00a7r", LoreBooks.noColour("\u00a78\u00a7l[note]\u00a70\n\nbody\u00a7r"));
        assertEquals("Hi", LoreBooks.noColour("\u00a7AHi"));
    }

    @Test
    void oneVampireBookOfAnUnexpectedShapeDoesNotDropTheOthers() {
        String good = "{\"id\":\"good\",\"book\":{\"title\":\"G\",\"author\":\"a\",\"content\":[\"p\"]}}";
        for (String bad : List.of("{\"id\":\"bad\",\"book\":{\"title\":{},\"author\":\"x\",\"content\":[\"p\"]}}",
                "{\"id\":\"bad\",\"book\":{\"title\":\"B\",\"author\":\"x\",\"content\":\"oops\"}}", "\"not an object\"")) {
            assertEquals(List.of("good"), List.copyOf(LoreBooks.vampireBooks(new StringReader("[" + good + "," + bad + "]")).keySet()), bad);
        }
    }

    @Test
    void graveyardPagesAreReadFromTheirJson() {
        assertEquals(List.of("A bell is not for the living."), LoreBooks.graveyardPages(new StringReader("{\"act\":1,\"order\":1,\"source\":\"Small Graveyard\",\"pages\":[\"A bell is not for the living.\"]}")));
        assertEquals(List.of(), LoreBooks.graveyardPages(new StringReader("{}")));
    }

    private static JsonObject lang(String name) throws Exception {
        try (var in = LoreBooksTest.class.getResourceAsStream("/assets/supernaturalbloodlines/lang/" + name + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
