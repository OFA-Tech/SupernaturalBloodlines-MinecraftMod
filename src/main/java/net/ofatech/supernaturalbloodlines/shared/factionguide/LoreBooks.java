package net.ofatech.supernaturalbloodlines.shared.factionguide;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * The Diaries chapter's books: the story books, diaries and notes found in the world, grouped by the mod that ships them. A found book is the id
 * {@code lore:<group>/<book>} in {@link FactionGuideSaved}. The text stays in each mod (its json or its lang keys) and is read at run time. Pure but for a log line on a skipped Vampirism entry.
 * See docs/compat/lore-library-audit.md for why these groups and not others.
 */
public final class LoreBooks {
    public static final String KEY = "supernaturalbloodlines.hub.guide.diaries";
    private static final String PREFIX = "lore:";

    /** Group ids, in the order the chapter lists them; each is also the mod id whose books it holds. */
    public static final String OURS = "supernaturalbloodlines";
    public static final String VAMPIRISM = "vampirism";
    public static final String TWILIGHT = "twilightforest";
    public static final String GRAVEYARD = "graveyard";

    /** Our books (the bosses part's loot), each with {@code supernaturalbloodlines.lore.<id>.title}, {@code .author} and {@code .page1}... keys. */
    public static final List<String> OURS_BOOKS = List.of("hale_fire");
    /** The prefix of Twilight Forest's book keys: {@code <prefix><id>} title, {@code <prefix><id>.<n>} pages, {@code <prefix>author}. */
    public static final String TWILIGHT_KEY = "twilightforest.book.";
    /** Twilight Forest's structure hint books ({@code twilightforest.book.<id>}); its fallback "unknown" book says nothing of the world. */
    public static final List<String> TWILIGHT_BOOKS = List.of("lichtower", "labyrinth", "hydralair", "tfstronghold", "darktower", "yeticave", "icetower", "trollcave");
    /** Vampirism 1.10.13's books in its json's order (read from the jar at run time; a GameTest checks the jar still holds exactly these). */
    public static final List<String> VAMPIRISM_BOOKS = List.of("hunterdiary1", "thevampire", "poem1", "report1", "report2", "piklach", "report3", "everything", "report4",
            "report5", "s_olace", "martha1", "volqonah", "vampirediary1", "missingperson1", "missingperson2");
    // shortcut: Graveyard 4.0.1's chronicle pages (act 1: 17, act 2: 19) counted by hand: Graveyard is on neither our classpath nor CI. Recount on a Graveyard bump.
    public static final int GRAVEYARD_PAGES = 36;

    public record Book(String title, String author, List<String> pages) {
    }

    private LoreBooks() {
    }

    public static String id(String group, String book) {
        return PREFIX + group + "/" + book;
    }

    /** The group of a lore id; null when {@code id} is not one. */
    public static String group(String id) {
        int slash = id.indexOf('/');
        return id.startsWith(PREFIX) && slash > PREFIX.length() ? id.substring(PREFIX.length(), slash) : null;
    }

    /** The groups to show: ours while the bosses part (which places our books) is on, the others while their mod is loaded. */
    public static List<String> groups(boolean bosses, Predicate<String> modLoaded) {
        List<String> out = new ArrayList<>();
        if (bosses) {
            out.add(OURS);
        }
        for (String g : List.of(VAMPIRISM, TWILIGHT, GRAVEYARD)) {
            if (modLoaded.test(g)) {
                out.add(g);
            }
        }
        return out;
    }

    /** The most lore ids a player can find, with every lore mod present: the discovery list's cap must hold them (spec 7.5). */
    public static int worstCaseIds() {
        return OURS_BOOKS.size() + VAMPIRISM_BOOKS.size() + TWILIGHT_BOOKS.size() + GRAVEYARD_PAGES;
    }

    public static String ourKey(String book, String part) {
        return "supernaturalbloodlines.lore." + book + "." + part;
    }

    /** The id of our book whose first page is {@code key}; null for any other key. */
    public static String ours(String firstPageKey) {
        return OURS_BOOKS.stream().filter(b -> ourKey(b, "page1").equals(firstPageKey)).findFirst().map(b -> id(OURS, b)).orElse(null);
    }

    /**
     * The id of the Twilight Forest book whose title and author are the lang keys the mod writes; null for any other book. The author check keeps out a book a
     * player signed with such a title: signing sets the author to the player's name, which cannot hold a dot.
     */
    public static String twilight(String title, String author) {
        if (title == null || !title.startsWith(TWILIGHT_KEY) || !(TWILIGHT_KEY + "author").equals(author)) {
            return null;
        }
        String b = title.substring(TWILIGHT_KEY.length());
        return TWILIGHT_BOOKS.contains(b) ? id(TWILIGHT, b) : null;
    }

    /** Vampirism's {@code vampireBooks.json}: id to book, in the file's order. A book without a title or pages is left out; an unreadable file is empty. */
    public static Map<String, Book> vampireBooks(Reader json) {
        Map<String, Book> out = new LinkedHashMap<>();
        JsonArray all;
        try {
            all = JsonParser.parseReader(json).getAsJsonArray();
        } catch (RuntimeException e) {
            return Map.of();
        }
        for (JsonElement e : all) {
            String why;
            try { // one entry of an unexpected shape is skipped, not the whole file
                JsonObject o = e.getAsJsonObject();
                JsonObject b = o.has("id") && o.has("book") ? o.getAsJsonObject("book") : null;
                List<String> pages = b == null ? List.of() : strings(b.getAsJsonArray("content"));
                if (b != null && b.has("title") && !pages.isEmpty()) {
                    out.put(o.get("id").getAsString(), new Book(noColour(b.get("title").getAsString()), b.has("author") ? noColour(b.get("author").getAsString()) : "", pages));
                    continue;
                }
                why = "no id, book, title or pages";
            } catch (RuntimeException ex) {
                why = ex.toString();
            }
            com.mojang.logging.LogUtils.getLogger().warn("Diaries: skipped a Vampirism book of an unexpected shape ({}): {}", why,
                    e.isJsonObject() && e.getAsJsonObject().has("id") ? e.getAsJsonObject().get("id") : "?");
        }
        return out;
    }

    /**
     * {@code text} without its colour codes ({@code §0}-{@code §f}): a mod's book colours are for its own page, and a black {@code §0} vanishes on a dark Guide
     * theme. Bold, italic, obfuscated and reset stay.
     */
    public static String noColour(String text) {
        return text.replaceAll("\u00a7[0-9a-fA-F]", "");
    }

    /** The pages of one of Graveyard's chronicle files ({@code assets/graveyard/chronicle/<id>.json}); none when it cannot be read. */
    public static List<String> graveyardPages(Reader json) {
        try {
            return strings(JsonParser.parseReader(json).getAsJsonObject().getAsJsonArray("pages"));
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private static List<String> strings(JsonArray a) {
        List<String> out = new ArrayList<>();
        if (a != null) {
            a.forEach(p -> out.add(noColour(p.getAsString())));
        }
        return out;
    }
}
