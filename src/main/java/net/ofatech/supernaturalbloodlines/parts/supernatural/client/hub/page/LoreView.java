package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.factionguide.LoreBooks;
import net.ofatech.supernaturalbloodlines.shared.factionguide.LoreText;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.NumberText;

/**
 * The Diaries books of the Guide's Lore section, the same in every theme: which books each mod group has, and a found book's reader (author and every
 * page). Each book's text is the mod's own, in the player's language when the mod ships one. Which book is open is {@code GuideNav}'s (B15).
 */
final class LoreView {
    private static final String K = LoreBooks.KEY;

    record Entry(String id, Component title, Component author, List<Component> pages) {
    }

    private static final Map<String, List<Entry>> ENTRIES = new HashMap<>();

    private LoreView() {
    }

    private static List<String> groups() {
        return LoreBooks.groups(EnabledParts.isEnabled("bosses"), ModList.get()::isLoaded);
    }

    /** Group id to its readable books' lore ids, in group order; a group whose text could not be read is left out, so it opens no empty list. */
    static Map<String, List<String>> books() {
        Map<String, List<String>> out = new LinkedHashMap<>();
        for (String g : groups()) {
            List<String> ids = entries(g).stream().map(Entry::id).toList();
            if (!ids.isEmpty()) {
                out.put(g, ids);
            }
        }
        return out;
    }

    /** The book with this lore id, or null. */
    static Entry entry(String loreId) {
        String g = LoreBooks.group(loreId);
        return g == null ? null : entries(g).stream().filter(e -> e.id().equals(loreId)).findFirst().orElse(null);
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

    /** The open book's author and every page, from {@code y} (the page draws its title); returns the y under them. */
    static int book(HubScreen.Frame f, String loreId, int x, int y, int w) {
        Entry e = entry(loreId);
        if (e == null) {
            return y;
        }
        HubTheme t = f.theme();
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
}