package net.ofatech.supernaturalbloodlines.shared.hub;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The menus of other mods that a key used to open (R355): each is a button on the Other mods page, there only while its mod is installed and its opener
 * works. The HUD part installs the openers (it is the part that reaches the other mods' keys); the page reads them. A key is hidden only while its entry
 * works, so a menu is never left with nothing to open it. Pure: no game classes.
 */
public final class OtherMods {
    /** {@code keyId} is the key this entry replaces; {@code labelKey} is the lang key of its button, {@code <labelKey>.tip} its tip. */
    public record Entry(String id, String mod, String keyId, String labelKey) {
    }

    public interface Opener {
        /** The mod is there and the opener found what it needs. */
        boolean works();

        void open();
    }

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

    /** The entries whose opener works now, in install order. */
    public static synchronized List<Entry> installed() {
        List<Entry> out = new ArrayList<>();
        ENTRIES.forEach((id, e) -> {
            if (OPENERS.get(id).works()) {
                out.add(e);
            }
        });
        return out;
    }

    /** The ids of the keys these entries replace. */
    public static Set<String> replacedKeys() {
        return installed().stream().map(Entry::keyId).collect(Collectors.toUnmodifiableSet());
    }

    /** Opens the menu of {@code id}; false when there is no such working entry. */
    public static synchronized boolean open(String id) {
        Opener o = OPENERS.get(id);
        if (o == null || !o.works()) {
            return false;
        }
        o.open();
        return true;
    }

    /** What the page draws: a button for each working entry, and whether it can be pressed now ({@code blockedWhy} names a lang key of the reason). */
    public record Button(Entry entry, boolean enabled, String why) {
    }

    public static List<Button> plan(List<Entry> working, Map<String, String> blockedWhy) {
        return working.stream().map(e -> {
            String why = blockedWhy.get(e.id());
            return new Button(e, why == null, why == null ? "" : why);
        }).toList();
    }
}
