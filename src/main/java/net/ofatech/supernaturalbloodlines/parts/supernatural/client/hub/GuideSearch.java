package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/** The Guide codex's search (design doc §9): case- and accent-free substring match over an index of unlocked entries. Pure. */
public final class GuideSearch {
    public static final int MIN = 2;
    public static final int MAX = 50;
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");

    /** @param body may be null */
    public record Doc(String id, String section, String title, String body) {
    }

    private GuideSearch() {
    }

    /** Lower case without accents, so "gevaudan" finds "Gévaudan". */
    public static String fold(String s) {
        return MARKS.matcher(Normalizer.normalize(s, Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT);
    }

    /** The index: only the entries {@code unlocked} accepts, so a locked entry's text can never match. */
    public static List<Doc> index(List<GuideSections.Entry> entries, Predicate<String> unlocked, Function<GuideSections.Entry, String> title,
                                  Function<GuideSections.Entry, String> body) {
        return entries.stream().filter(e -> unlocked.test(e.id())).map(e -> new Doc(e.id(), e.section(), title.apply(e), body.apply(e))).toList();
    }

    /** Title matches, then body matches, each in index order; at most {@link #MAX}; none below {@link #MIN} characters. */
    public static List<Doc> find(List<Doc> index, String query) {
        String q = fold(query).strip();
        if (q.length() < MIN) {
            return List.of();
        }
        List<Doc> titles = new ArrayList<>();
        List<Doc> bodies = new ArrayList<>();
        for (Doc d : index) {
            if (fold(d.title()).contains(q)) {
                titles.add(d);
            } else if (d.body() != null && fold(d.body()).contains(q)) {
                bodies.add(d);
            }
        }
        titles.addAll(bodies);
        return List.copyOf(titles.subList(0, Math.min(MAX, titles.size())));
    }
}
