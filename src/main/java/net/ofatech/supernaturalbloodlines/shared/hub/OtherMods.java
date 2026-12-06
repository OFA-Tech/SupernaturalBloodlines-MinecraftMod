package net.ofatech.supernaturalbloodlines.shared.hub;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The menus of other mods (R355): each is a badge on the Other mods page, there only while its mod is installed and its opener works. Every opener opens
 * the mod's screen itself (or sends the mod's own open packet); none presses a key. The parts that reach the other mods install the openers; the page
 * reads them. A key a menu used to open with is hidden only while its entry works, so a menu is never left with nothing to open it. Pure: no game classes.
 */
public final class OtherMods {
    /**
     * {@code keyId} is the key this entry replaces, or empty when it replaces none; {@code labelKey} is the lang key of its full name,
     * {@code <labelKey>.short} its name on the badge and {@code <labelKey>.tip} its tip.
     */
    public record Entry(String id, String mod, String keyId, String labelKey, boolean debug) {
        public Entry(String id, String mod, String keyId, String labelKey) {
            this(id, mod, keyId, labelKey, false);
        }
    }

    public interface Opener {
        /** The mod is there and the opener found what it needs. */
        boolean works();

        /** The lang key of why the menu cannot be opened right now (its badge is shown, greyed), or null when it can. */
        default String blocked() {
            return null;
        }

        void open();
    }

    /** The round badge of a mod: one letter and the colour of its face. */
    public record Badge(String letter, int color) {
    }

    private static final Map<String, Badge> BADGES = Map.of(
            "tensura", new Badge("T", 0xFF9fd8e6),
            "vampirism", new Badge("V", 0xFFf4c9c9),
            "enchanted", new Badge("E", 0xFFb7f0c4),
            "ascension", new Badge("A", 0xFFe8c77a),
            "tensurahorizons", new Badge("H", 0xFFc5b3ef));

    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();
    private static final Map<String, Opener> OPENERS = new LinkedHashMap<>();

    private OtherMods() {
    }

    public static synchronized void install(Entry entry, Opener opener) {
        ENTRIES.put(entry.id(), entry);
        OPENERS.put(entry.id(), opener);
    }

    /** Forget everything (tests). */
    public static synchronized void clear() {
        ENTRIES.clear();
        OPENERS.clear();
    }

    /** The menu entries (the page's badges) whose opener works now, in install order. */
    public static synchronized List<Entry> installed() {
        return working(false);
    }

    /** The debug entries (the Admin page's OP toggles) whose opener works now; they change only this client. */
    public static synchronized List<Entry> installedDebug() {
        return working(true);
    }

    private static List<Entry> working(boolean debug) {
        List<Entry> out = new ArrayList<>();
        ENTRIES.forEach((id, e) -> {
            if (e.debug() == debug && OPENERS.get(id).works()) {
                out.add(e);
            }
        });
        return out;
    }

    /** The ids of the keys these entries, menu and debug, replace. */
    public static synchronized Set<String> replacedKeys() {
        return Stream.concat(working(false).stream(), working(true).stream()).map(Entry::keyId).filter(k -> !k.isEmpty()).collect(Collectors.toUnmodifiableSet());
    }

    /** Opens the menu of {@code id}; false when there is no such working entry or the mod cannot open it right now. */
    public static synchronized boolean open(String id) {
        Opener o = OPENERS.get(id);
        if (o == null || !o.works() || o.blocked() != null) {
            return false;
        }
        o.open();
        return true;
    }

    /** What the page draws: a badge for each working entry, and whether it can be pressed now ({@code why} is the lang key of the reason). */
    public record Button(Entry entry, boolean enabled, String why) {
    }

    public static List<Button> plan(List<Entry> working, Map<String, String> blockedWhy) {
        return working.stream().map(e -> {
            String why = blockedWhy.get(e.id());
            return new Button(e, why == null, why == null ? "" : why);
        }).toList();
    }

    /** The page's badges now: every working menu entry, each with the reason its opener gives while it cannot open. */
    public static synchronized List<Button> buttons() {
        Map<String, String> why = new LinkedHashMap<>();
        for (Entry e : working(false)) {
            String w = OPENERS.get(e.id()).blocked();
            if (w != null) {
                why.put(e.id(), w);
            }
        }
        return plan(working(false), why);
    }

    /** The badges by mod, in the order the mods first appear. */
    public static Map<String, List<Button>> groups(List<Button> buttons) {
        Map<String, List<Button>> out = new LinkedHashMap<>();
        for (Button b : buttons) {
            out.computeIfAbsent(b.entry().mod(), m -> new ArrayList<>()).add(b);
        }
        return out;
    }

    /** The badge of a mod; one this mod has no art for is its first letter on a neutral face. */
    public static Badge badge(String mod) {
        Badge b = BADGES.get(mod);
        return b != null ? b : new Badge(mod.isEmpty() ? "?" : mod.substring(0, 1).toUpperCase(Locale.ROOT), 0xFFd0d0d8);
    }

    /** The lang key of a mod's name over its badges. */
    public static String modKey(String mod) {
        return "supernaturalbloodlines.hub.other_mods.mod." + mod;
    }
}
