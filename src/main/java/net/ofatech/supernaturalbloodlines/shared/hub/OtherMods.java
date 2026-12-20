package net.ofatech.supernaturalbloodlines.shared.hub;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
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
     * {@code keyId} is the key this entry replaces (several separated by spaces, when the mod has two keys for the same menu), or empty when it replaces
     * none; {@code labelKey} is the lang key of its full name, {@code <labelKey>.short} its name on the badge and {@code <labelKey>.tip} its tip.
     */
    public record Entry(String id, String mod, String keyId, String labelKey, boolean debug) {
        public Entry(String id, String mod, String keyId, String labelKey) {
            this(id, mod, keyId, labelKey, false);
        }

        public List<String> keys() {
            return keyId.isEmpty() ? List.of() : List.of(keyId.split(" "));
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

    /**
     * The entries that have art of ours, a 24 x 24 colour texture each under {@link #ICON_DIR} (drawn by {@code tools/gen_icons.py}). The mods' own jars
     * have no item or GUI texture for most of these menus (no codex, journal or status item), so every badge uses ours and they look alike.
     */
    private static final Set<String> ART = Set.of("enchanted_book", "tensura_status", "vampirism_skills", "ascension_codex", "horizons_journal",
            "voicechat_menu", "voicechat_groups", "voicechat_settings", "infinity_codex", "infinity_panel", "infinity_fear", "jade_config", "jes_browser", "pingwheel_settings",
            "voicephysics_settings", "iris_shaders", "modernfix_config", "configured_mods", "modmenu_mods", "chunkloaders_map", "xaero_minimap_settings",
            "xaero_waypoints", "xaero_worldmap_settings", "opac_menu", "opac_party", "oreexcavation_shapes", "litematica_menu");

    public static final String ICON_DIR = "textures/gui/other_mods/";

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
        return Stream.concat(working(false).stream(), working(true).stream()).flatMap(e -> e.keys().stream()).collect(Collectors.toUnmodifiableSet());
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

    /** The texture path (under the mod's assets) of an entry's badge, or null for an entry with no art (the page draws the kit's puzzle piece). */
    public static String iconPath(String id) {
        return ART.contains(id) ? ICON_DIR + id + ".png" : null;
    }

    /** The ids that have art. */
    public static Set<String> artIds() {
        return ART;
    }

    /** The lang key of a mod's name over its badges. */
    public static String modKey(String mod) {
        return "supernaturalbloodlines.hub.other_mods.mod." + mod;
    }
}
