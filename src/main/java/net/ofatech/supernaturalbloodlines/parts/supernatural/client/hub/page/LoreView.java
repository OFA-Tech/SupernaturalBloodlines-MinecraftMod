package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuide;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuideSaved;
import net.ofatech.supernaturalbloodlines.shared.factionguide.LoreBooks;
import net.ofatech.supernaturalbloodlines.shared.factionguide.LoreText;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.NumberText;

/**
 * The Diaries chapter of the Guide, the same in every theme: the books found, grouped by mod with a found counter, "???" for the rest; a found book opens
 * in place with its title, author and every page. Each book's text is the mod's own, in the player's language when the mod ships one.
 */
final class LoreView {
    static final String CHAPTER = "diaries";
    private static final String K = LoreBooks.KEY;

    record Entry(String id, Component title, Component author, List<Component> pages) {
    }

    /** The open book's id, or null for the list; shared by the three Guide pages so a theme switch keeps the page. */
    private static String open;
    private static final Map<String, List<Entry>> ENTRIES = new HashMap<>();

    private LoreView() {
    }

    /** The open book's id, or null for the list: the Guide's right page starts at its top whenever this changes. */
    static String openBook() {
        return open;
    }

    /** Development only (the dev screenshots): opens this book. */
    static void devOpen(String id) {
        open = id;
    }

    private static List<String> groups() {
        return LoreBooks.groups(EnabledParts.isEnabled("bosses"), ModList.get()::isLoaded);
    }

    /** Whether any group has a book to list: a group whose text could not be read does not open an empty chapter. */
    static boolean shown() {
        return groups().stream().anyMatch(g -> !entries(g).isEmpty());
    }

    static void reload() {
        ENTRIES.clear();
    }

    private static List<Entry> entries(String group) {
        return ENTRIES.computeIfAbsent(group, LoreView::load);
    }

    private static List<Entry> load(String group) {
        List<Entry> out = new ArrayList<>();
        switch (group) {
            case LoreBooks.OURS -> {
                for (String b : LoreBooks.OURS_BOOKS) {
                    keyed(out, LoreBooks.id(group, b), LoreBooks.ourKey(b, "title"), LoreBooks.ourKey(b, "author"), LoreBooks.ourKey(b, "page"));
                }
            }
            case LoreBooks.VAMPIRISM -> LoreText.vampireBooks().forEach((id, b) -> out.add(new Entry(LoreBooks.id(group, id), Component.literal(b.title()),
                    b.author().isEmpty() ? null : Component.literal(b.author()), b.pages().stream().map(modText -> (Component) Component.literal(modText)).toList())));
            case LoreBooks.TWILIGHT -> {
                String k = LoreBooks.TWILIGHT_KEY;
                for (String b : LoreBooks.TWILIGHT_BOOKS) {
                    keyed(out, LoreBooks.id(group, b), k + b, k + "author", k + b + ".");
                }
            }
            case LoreBooks.GRAVEYARD -> {
                Language lang = Language.getInstance();
                for (String p : LoreText.graveyardPages()) {
                    List<Component> pages = graveyardPages(p).stream().map(modText -> (Component) Component.literal(modText)).toList();
                    String title = "chronicle.graveyard.page." + p + ".title";
                    if (!pages.isEmpty() && lang.has(title)) {
                        // the pages are unsigned: Graveyard names no author, only its chronicle
                        out.add(new Entry(LoreBooks.id(group, p), Component.translatable(title), null, pages));
                    }
                }
            }
            default -> {
            }
        }
        return out;
    }

    /**
     * A book whose text is lang keys: {@code page} followed by 1, 2... while the key exists. Left out when its title or first page is missing. The pages are
     * resolved here, without their colour codes (Twilight's are black); a language change reloads them.
     */
    private static void keyed(List<Entry> out, String id, String title, String author, String page) {
        Language lang = Language.getInstance();
        List<Component> pages = new ArrayList<>();
        for (int i = 1; lang.has(page + i); i++) {
            String modText = LoreBooks.noColour(lang.getOrDefault(page + i));
            pages.add(Component.literal(modText));
        }
        if (lang.has(title) && !pages.isEmpty()) {
            out.add(new Entry(id, Component.translatable(title), lang.has(author) ? Component.translatable(author) : null, pages));
        }
    }

    private static List<String> graveyardPages(String page) {
        ResourceLocation at = ResourceLocation.tryBuild(LoreBooks.GRAVEYARD, "chronicle/" + page + ".json"); // an id Graveyard lists may not be a valid path
        var res = at == null ? java.util.Optional.<net.minecraft.server.packs.resources.Resource>empty() : Minecraft.getInstance().getResourceManager().getResource(at);
        if (res.isEmpty()) {
            return List.of();
        }
        try (Reader r = new InputStreamReader(res.get().open(), StandardCharsets.UTF_8)) {
            return LoreBooks.graveyardPages(r);
        } catch (java.io.IOException e) {
            return List.of();
        }
    }

    private static List<String> found() {
        var p = Minecraft.getInstance().player;
        return p == null ? List.of() : FactionGuideSaved.found(p);
    }

    static int draw(HubScreen.Frame f, int x, int y, int w) {
        List<String> found = found();
        if (open != null && found.contains(open)) {
            for (String g : groups()) {
                for (Entry e : entries(g)) {
                    if (e.id().equals(open)) {
                        return book(f, e, x, y, w);
                    }
                }
            }
        }
        open = null;
        HubTheme t = f.theme();
        y = PageKit.wrapped(f, Component.translatable(K + ".intro"), x, y, w, t.muted()) + 4;
        for (String g : groups()) {
            List<Entry> list = entries(g);
            if (list.isEmpty()) {
                continue;
            }
            y = PageKit.wrapped(f, FactionGuideView.modName(g), x, y + 2, w, t.accent());
            t.drawRule(f.g, x, y, w);
            y += 3;
            int have = (int) list.stream().filter(e -> found.contains(e.id())).count();
            y = PageKit.wrapped(f, Component.translatable(K + ".found", NumberText.grouped(have), NumberText.grouped(list.size())), x, y, w, t.muted()) + 2;
            for (Entry e : list) {
                if (!found.contains(e.id())) {
                    y = PageKit.wrapped(f, Component.translatable(FactionGuide.OURS + "locked"), x + 6, y, w - 6, t.muted()) + 2;
                    continue;
                }
                y = link(f, "lore:" + e.id(), e.title(), x + 6, y, w - 6, t.ink(), () -> {
                    open = e.id();
                    f.screen().focusOn("lore:back"); // the list's targets are gone once the book is open
                }) + 2;
            }
            y += 4;
        }
        return y;
    }

    private static int book(HubScreen.Frame f, Entry e, int x, int y, int w) {
        HubTheme t = f.theme();
        y = link(f, "lore:back", Component.literal("\u2039 ").append(Component.translatable(K + ".back")), x, y, w, t.accent(), () -> {
            open = null;
            f.screen().focusOn("lore:" + e.id());
        }) + 4;
        y = PageKit.title(f, e.title(), x, y, w, t.ink());
        if (e.author() != null) {
            y = PageKit.wrapped(f, Component.translatable(K + ".author", e.author()), x, y, w, t.muted());
        }
        t.drawRule(f.g, x, y + 2, w);
        y += 8;
        int n = e.pages().size();
        for (int i = 0; i < n; i++) {
            if (n > 1) {
                y = PageKit.wrapped(f, Component.translatable(K + ".page", NumberText.grouped(i + 1), NumberText.grouped(n)), x, y, w, t.muted());
            }
            y = PageKit.wrapped(f, e.pages().get(i), x, y, w, t.ink()) + 8;
        }
        return y;
    }

    /** A line of text the player can click or focus; returns the y under it. */
    private static int link(HubScreen.Frame f, String target, Component label, int x, int y, int w, int color, Runnable action) {
        int end = PageKit.wrapped(f, label, x, y, w, color);
        Rect hit = new Rect(x - 1, y - 1, w + 2, end - y + 1);
        f.target(target, hit, List.of(label), action);
        if (f.whole(hit.y(), hit.h()) && f.focused(target)) {
            f.theme().drawFocus(f.g, hit);
        }
        return end;
    }
}
