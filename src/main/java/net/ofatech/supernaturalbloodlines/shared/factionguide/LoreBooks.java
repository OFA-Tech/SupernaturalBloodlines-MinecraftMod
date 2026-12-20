package net.ofatech.supernaturalbloodlines.shared.factionguide;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * The Diaries chapter's books: the story books, diaries and notes found in the world, grouped by the mod that ships them. A found book is the id
 * {@code lore:<group>/<book>} in {@link FactionGuideSaved}. The text stays in each mod (its json or its lang keys) and is read at run time. Pure.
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
    /** Twilight Forest's structure hint books ({@code twilightforest.book.<id>}); its fallback "unknown" book says nothing of the world. */
    public static final List<String> TWILIGHT_BOOKS = List.of("lichtower", "labyrinth", "hydralair", "tfstronghold", "darktower", "yeticave", "icetower", "trollcave");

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

    public static String book(String id) {
        return id.substring(id.indexOf('/') + 1);
    }

    /** How many of {@code found} are books of {@code group}. */
    public static int count(Collection<String> found, String group) {
        return (int) found.stream().filter(id -> group.equals(group(id))).count();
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

    public static String ourKey(String book, String part) {
        return "supernaturalbloodlines.lore." + book + "." + part;
    }

    /** The id of our book whose first page is {@code key}; null for any other key. */
    public static String ours(String firstPageKey) {
        return OURS_BOOKS.stream().filter(b -> ourKey(b, "page1").equals(firstPageKey)).findFirst().map(b -> id(OURS, b)).orElse(null);
    }

    /** The id of the Twilight Forest book whose title (a lang key, as the mod writes it) is {@code title}; null for any other book. */
    public static String twilight(String title) {
        String p = "twilightforest.book.";
        if (title == null || !title.startsWith(p)) {
            return null;
        }
        String b = title.substring(p.length());
        return TWILIGHT_BOOKS.contains(b) ? id(TWILIGHT, b) : null;
    }

    /** Vampirism's {@code vampireBooks.json}: id to book, in the file's order. A book without a title or pages is left out; an unreadable file is empty. */
    public static Map<String, Book> vampireBooks(Reader json) {
        Map<String, Book> out = new LinkedHashMap<>();
        try {
            for (JsonElement e : JsonParser.parseReader(json).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                if (!o.has("id") || !o.has("book")) {
                    continue;
                }
                JsonObject b = o.getAsJsonObject("book");
                List<String> pages = strings(b.getAsJsonArray("content"));
                if (b.has("title") && !pages.isEmpty()) {
                    out.put(o.get("id").getAsString(), new Book(b.get("title").getAsString(), b.has("author") ? b.get("author").getAsString() : "", pages));
                }
            }
        } catch (RuntimeException e) {
            return Map.of();
        }
        return out;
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
            a.forEach(p -> out.add(p.getAsString()));
        }
        return out;
    }
}
