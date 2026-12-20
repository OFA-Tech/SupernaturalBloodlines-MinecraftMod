package net.ofatech.supernaturalbloodlines.shared.factionguide;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Where the other mods keep their books, read once on either side: Vampirism's {@code vampireBooks.json} from its jar (the file its own book manager reads) and
 * Graveyard's list of chronicle pages. Empty without the mod or when its layout changed in an update; nothing here links against either mod.
 */
public final class LoreText {
    private static volatile Map<String, LoreBooks.Book> vampire;
    private static volatile List<String> graveyard;

    private LoreText() {
    }

    public static Map<String, LoreBooks.Book> vampireBooks() {
        Map<String, LoreBooks.Book> v = vampire;
        if (v == null) {
            vampire = v = readVampireBooks();
        }
        return v;
    }

    private static Map<String, LoreBooks.Book> readVampireBooks() {
        var file = ModList.get().getModFileById(LoreBooks.VAMPIRISM);
        if (file == null) {
            return Map.of();
        }
        try {
            Path p = file.getFile().findResource("vampireBooks.json");
            try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
                Map<String, LoreBooks.Book> books = LoreBooks.vampireBooks(r);
                if (books.isEmpty()) {
                    SupernaturalBloodlines.LOGGER.warn("Diaries: Vampirism's vampireBooks.json has no book we can read (its layout changed?); its group stays empty");
                }
                return books;
            }
        } catch (Exception e) {
            SupernaturalBloodlines.LOGGER.warn("Diaries: could not read Vampirism's books ({}); its group stays empty", e.toString());
            return Map.of();
        }
    }

    /** Graveyard's page ids in its own order ({@code Chronicle.allPages()}), by reflection: Graveyard is not on our compile classpath. */
    public static List<String> graveyardPages() {
        List<String> g = graveyard;
        if (g == null) {
            graveyard = g = readGraveyardPages();
        }
        return g;
    }

    private static List<String> readGraveyardPages() {
        if (!ModList.get().isLoaded(LoreBooks.GRAVEYARD)) {
            return List.of();
        }
        try {
            // only String elements: an update that changed the element type gives an empty group, not a crash while the Guide draws
            List<?> all = (List<?>) Class.forName("com.lion.graveyard.chronicle.Chronicle").getMethod("allPages").invoke(null);
            return all.stream().filter(String.class::isInstance).map(String.class::cast).toList();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            SupernaturalBloodlines.LOGGER.warn("Diaries: could not list Graveyard's chronicle pages ({}); its group stays empty", e.toString());
            return List.of();
        }
    }
}
