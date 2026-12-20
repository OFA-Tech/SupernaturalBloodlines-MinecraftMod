package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideMarks;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideNav;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideSearch;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideSections;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideSections.Entry;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideSections.Section;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubClientConfig;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.factionguide.LoreBooks;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.LabelFit;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.NumberText;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.TextCache;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.KitDraw;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * The Guide codex's shared pieces (design doc §6, §9, §11): where the Guide is this frame, the rows of each level, the search field and its keys, the
 * breadcrumb, the bookmark star and Previous / Next. The three Guide pages only place them in their regions and pick a {@link Style}.
 */
final class GuideCodex {
    static final String SEARCH = "guide:search";
    private static final String KEY = GuideModel.KEY;
    private static final int MAX_QUERY = 32;
    /** The search field has the keyboard (every key goes to it). */
    private static List<GuideSearch.Doc> lastIndex;
    private static String lastQuery = "";
    private static List<GuideSearch.Doc> lastFound = List.of();
    /** The landing page's section last under the mouse or the keyboard: the panel tells about it. */
    private static String pointed;

    private GuideCodex() {
    }

    /** What the Guide shows this frame: the shown sections, and the open section and entry (null on the landing page / section page). */
    record View(List<Section> sections, @Nullable Section section, @Nullable Entry entry) {
        boolean landing() {
            return section == null;
        }

        /** Whether the landing page lists search results instead of the sections. */
        boolean searching() {
            return landing() && GuideSearch.fold(GuideNav.query()).strip().length() >= GuideSearch.MIN;
        }

        /** The entry {@code dir} steps away in the same section, locked ones included; empty at either end. */
        Optional<Entry> neighbour(int dir) {
            if (entry == null) {
                return Optional.empty();
            }
            return GuideNav.neighbour(section.entries().stream().map(Entry::id).toList(), entry.id(), dir).map(id -> GuideModel.entry(List.of(section), id));
        }
    }

    /** The look of a list: its row pitch, the band each row's highlight, target and ring fill, and where the text sits in the band. */
    enum Style {
        PLAIN(12, 11, 1), BOOK(BookGuidePage.ROW, BookGuidePage.ROW, BookGuidePage.ROW_ABOVE), STAGE(17, 15, 4), TENSURA(17, 15, 4);

        final int pitch;
        final int band;
        final int text;

        Style(int pitch, int band, int text) {
            this.pitch = pitch;
            this.band = band;
            this.text = text;
        }
    }

    /** One line of a list: a heading ({@code open} null and no note), a wrapped note, or a row that opens something. */
    record Row(@Nullable String target, Component label, @Nullable String right, @Nullable Component narration, @Nullable Section section,
               @Nullable Entry entry, boolean muted, boolean on, boolean note, @Nullable Runnable open) {
        static Row heading(Component label, @Nullable String right) {
            return new Row(null, label, right, null, null, null, true, false, false, null);
        }

        static Row note(Component text) {
            return new Row(null, text, null, null, null, null, true, false, true, null);
        }

        boolean item() {
            return open != null;
        }
    }

    /** Works out the location: the Guide falls back to its landing page when what it showed is gone, and Continue reading remembers an open entry. */
    static View prepare(HubScreen.Frame f) {
        BestiaryView.noHead();
        List<Section> shown = GuideModel.sections(f.view.context());
        GuideNav.keepIn(shown.stream().flatMap(s -> s.entries().stream()).map(Entry::id).toList(), shown.stream().map(Section::id).collect(Collectors.toSet()));
        GuideNav.Location at = GuideNav.at();
        Section section = at.section() == null ? null : GuideModel.section(shown, at.section());
        Entry entry = at.entry() == null || section == null ? null : GuideModel.entry(List.of(section), at.entry());
        if (entry != null) {
            HubClientConfig.setGuideLastEntry(entry.id()); // writes only when it changes (B18)
        }
        if (section != null) {
            GuideNav.typing(false); // the field is only on the landing page
        }
        return new View(shown, section, entry);
    }

    // ---- rows of each level

    /** The landing page's sections, each with its counter. */
    static List<Row> sectionRows(View v) {
        List<Row> out = new ArrayList<>();
        for (Section s : v.sections()) {
            out.add(new Row("guide:section:" + s.id(), GuideModel.sectionTitle(s.id()), GuideModel.counter(s), GuideModel.counterNarration(s),
                    s, null, false, false, false, () -> GuideNav.openSection(s.id())));
        }
        return out;
    }

    /** The open section's entries under their group headings; the Diaries books under their mod with its found count, and the Bosses' second intro paragraph (B16). */
    static List<Row> entryRows(View v) {
        List<Row> out = new ArrayList<>();
        String group = null;
        String mod = null;
        for (Entry e : v.section().entries()) {
            if (e.group() != null && !e.group().equals(group)) {
                group = e.group();
                out.add(Row.heading(groupTitle(group), null));
                if (group.equals("bosses")) {
                    out.add(Row.note(Component.translatable(KEY + "boss.intro.p2")));
                }
            }
            if (e.kind() == GuideSections.Kind.BOOK) {
                String g = LoreBooks.group(GuideSections.loreId(e.id()));
                if (!g.equals(mod)) {
                    mod = g;
                    out.add(Row.heading(FactionGuideView.modName(g), found(v.section(), g)));
                }
            }
            Row row = entryRow("guide:entry:" + e.id(), v.section(), e, null, () -> GuideNav.openEntry(e.section(), e.id()));
            boolean on = v.entry() != null && v.entry().id().equals(e.id());
            out.add(on ? new Row(row.target(), row.label(), null, null, row.section(), e, row.muted(), true, false, () -> { }) : row);
        }
        return out;
    }

    /** The search results (title matches first), each with its section's name; a note when nothing matches. */
    static List<Row> resultRows(View v) {
        List<Row> out = new ArrayList<>();
        List<GuideSearch.Doc> index = GuideModel.index(v.sections());
        // folding every body each frame is wasted work: the results change only with the query or the index
        if (index != lastIndex || !GuideNav.query().equals(lastQuery)) {
            lastIndex = index;
            lastQuery = GuideNav.query();
            lastFound = GuideSearch.find(index, lastQuery);
        }
        for (GuideSearch.Doc d : lastFound) {
            Section s = GuideModel.section(v.sections(), d.section());
            Entry e = GuideModel.entry(v.sections(), d.id());
            if (s != null && e != null) {
                out.add(entryRow("guide:result:" + e.id(), s, e, Component.translatable(KEY + "result.section", GuideModel.sectionTitle(s.id())).getString(),
                        () -> GuideNav.openFromLanding(s.id(), e.id())));
            }
        }
        if (out.isEmpty()) {
            out.add(Row.note(Component.translatable(KEY + "search.empty")));
        }
        return out;
    }

    /** Continue reading (when its entry is shown here) and the bookmarks that are shown here; a bookmark of a mod or race not here is kept but not drawn, until a full list needs its slot (see {@link #star}). */
    static List<Row> personalRows(View v) {
        List<Row> out = new ArrayList<>();
        int typed = GuideSearch.fold(GuideNav.query()).strip().length();
        if (typed > 0 && typed < GuideSearch.MIN) {
            out.add(Row.note(Component.translatable(KEY + "search.short", GuideSearch.MIN))); // one letter searches nothing: say why
        }
        Entry last = GuideModel.entry(v.sections(), HubClientConfig.guideLastEntry());
        if (last != null) {
            out.add(Row.heading(Component.translatable(KEY + "continue"), null));
            out.add(fromLanding("guide:continue", v, last));
        }
        out.add(Row.heading(Component.translatable(KEY + "bookmarks"), null));
        int before = out.size();
        for (String id : HubClientConfig.guideBookmarks()) {
            Entry e = GuideModel.entry(v.sections(), id);
            if (e != null) {
                out.add(fromLanding("guide:mark:" + id, v, e));
            }
        }
        if (out.size() == before) {
            out.add(Row.note(Component.translatable(KEY + "bookmarks.empty")));
        }
        return out;
    }

    private static Row fromLanding(String target, View v, Entry e) {
        Section s = GuideModel.section(v.sections(), e.section());
        return entryRow(target, s, e, GuideModel.sectionTitle(s.id()).getString(), () -> GuideNav.openFromLanding(e.section(), e.id()));
    }

    private static Row entryRow(String target, Section s, Entry e, @Nullable String right, Runnable open) {
        boolean locked = !GuideModel.unlocked(e);
        // read aloud what the row shows beside its name: the section, and for a locked entry how to find it ("???" alone says nothing)
        MutableComponent said = right == null ? null : Component.literal(right);
        Component hint = locked && GuideModel.beast(e) == null ? GuideModel.hint(e) : null;
        if (hint != null) {
            said = said == null ? hint.copy() : said.append(", ").append(hint);
        }
        return new Row(target, GuideModel.title(e), right, said, s, e, locked, false, false, open);
    }

    static Component groupTitle(String group) {
        return switch (group) {
            case "bosses", "creatures", "rules", "diaries" -> Component.translatable(KEY + "group." + group);
            default -> FactionGuideView.modName(group);
        };
    }

    /** "Found: n/m" of one Diaries mod group, as the Diaries said it. */
    private static String found(Section lore, String group) {
        List<Entry> books = lore.entries().stream().filter(e -> e.kind() == GuideSections.Kind.BOOK && group.equals(LoreBooks.group(GuideSections.loreId(e.id())))).toList();
        long open = books.stream().filter(GuideModel::unlocked).count();
        return Component.translatable(LoreBooks.KEY + ".found", NumberText.grouped(open), NumberText.grouped(books.size())).getString();
    }

    // ---- drawing

    /** Roman numerals as a book numbers its contents. */
    static String roman(int n, boolean lower) {
        String r = BookGuidePage.roman(n);
        return lower ? r.toLowerCase(Locale.ROOT) : r;
    }

    /**
     * Draws {@code rows} from {@code y} in the look of {@code style}: rows tile at its pitch and only a whole row is drawn (its target is registered either
     * way, so the keyboard scrolls it in); a label too wide is cut, the whole of it the row's tooltip. {@code lower} numbers items in lower-case roman
     * (the Grimoire's entries). Returns the y under the list.
     */
    static int rows(HubScreen.Frame f, List<Row> rows, int x, int y, int w, Style style, boolean lower) {
        HubTheme t = f.theme();
        int n = 0;
        boolean first = true;
        for (Row r : rows) {
            if (r.note()) {
                // in from the band's edge like the headings: the band is a pixel wider than the page, and the clip cuts at the page
                y = PageKit.wrapped(f, r.label(), x + 2, y + 1, w - 4, t.muted()) + 3;
                first = false;
                continue;
            }
            boolean drawn = f.whole(y, style.band) && y >= f.clipTop();
            int ty = y + style.text;
            if (!r.item()) {
                n = 0; // each group numbers its own rows
                if (drawn) {
                    heading(f, r, x, y, ty, w, style, first);
                }
                y += style.pitch;
                first = false;
                continue;
            }
            n++;
            first = false;
            Rect band = new Rect(x, y, w, style.band);
            boolean hot = f.hovered(band);
            if (drawn && (hot || r.on())) {
                f.g.fill(band.x(), band.y(), band.right(), band.bottom(), (t.accent() & 0xFFFFFF) | 0x22000000);
            }
            String prefix = switch (style) {
                case PLAIN -> "\u203a ";
                case BOOK -> roman(n, lower) + ".";
                case STAGE -> String.format("%02d", n);
                case TENSURA -> "\u25c6 ";
            };
            int labelX = x + 2 + switch (style) {
                case BOOK -> Math.max(30, f.font().width(prefix) + 4);
                case STAGE -> 22;
                default -> f.font().width(prefix);
            };
            // a boss its portrait, a section (the landing page's list) its item; the plain list has no pictures
            // the plain Bestiary is an icon list (design doc 10.4)
            boolean beast = r.entry() != null && GuideModel.beast(r.entry()) != null;
            boolean iconRoom = beast || style != Style.PLAIN && r.entry() == null && r.section() != null;
            if (iconRoom) {
                if (drawn) {
                    GuideModel.icon(f, r.section(), r.entry(), labelX, y + (style.band - 12) / 2, 12);
                }
                labelX += 15; // the same indent with or without a picture, so the names line up
            }
            String right = r.right() == null ? "" : r.right();
            int rightW = right.isEmpty() ? 0 : Math.min(f.font().width(right), w / 3);
            String rightShown = LabelFit.cut(right, rightW, f.font()::width);
            int room = x + w - 2 - labelX - (rightW > 0 ? rightW + 6 : 0);
            String label = style == Style.TENSURA && r.section() != null && r.entry() == null ? r.label().getString().toUpperCase(Locale.ROOT) : r.label().getString();
            boolean whole = f.font().width(label) <= room;
            String shown = TextCache.cut(f.font(), label, Math.max(8, room), f.font()::width);
            if (drawn) {
                int ink = r.muted() ? t.muted() : t.ink();
                f.g.drawString(f.font(), prefix, x + 2, ty, style == Style.PLAIN || style == Style.TENSURA ? t.accent() : t.muted(), false);
                f.g.drawString(f.font(), shown, labelX, ty, hot || r.on() ? t.accent() : ink, false);
                if (rightW > 0) {
                    int rx = x + w - 2 - f.font().width(rightShown);
                    if (style == Style.BOOK) {
                        dots(f, labelX + f.font().width(shown) + 3, rx - 3, ty);
                    }
                    f.g.drawString(f.font(), rightShown, rx, ty, t.muted(), false);
                }
            }
            if (beast) {
                // the tier word and the hint are not on the row, so the tooltip always shows
                f.target(r.target(), band, GuideModel.beastTip(r.entry()), r.open());
            } else {
                Component name = r.narration() == null ? r.label() : r.label().copy().append(Component.literal(", ")).append(r.narration());
                f.row(r.target(), band, name, drawn, whole && r.narration() == null, r.open());
            }
            if (drawn && f.focused(r.target())) {
                KitDraw.focusRing(f.g, BookGuidePage.ring(band), t.focusColor());
            }
            if (r.entry() == null && r.section() != null && (hot || f.focused(r.target()))) {
                point(r.section());
            }
            y += style.pitch;
        }
        return y;
    }

    /** The landing page's section {@code s} is under the mouse or the keyboard. */
    static void point(Section s) {
        pointed = s.id();
    }

    /** The section the panel tells about: the one last pointed at, else the first shown. */
    @Nullable
    static Section pointed(View v) {
        Section s = pointed == null ? null : GuideModel.section(v.sections(), pointed);
        return s != null || v.sections().isEmpty() ? s : v.sections().get(0);
    }

    private static final int BAR_ROW = 22;

    /**
     * The landing page's panel (under the contents, or the theme's info pane): the pointed section's name, counter and intro, then a progress bar for each
     * section that can be locked, each a row that opens its section. Returns the y under it.
     */
    static int panel(HubScreen.Frame f, View v, int x, int y, int w, Style style) {
        HubTheme t = f.theme();
        Section s = pointed(v);
        if (s != null) {
            y = rows(f, List.of(Row.heading(GuideModel.sectionTitle(s.id()), GuideModel.counter(s))), x, y, w, style, false);
            y = PageKit.wrapped(f, Component.translatable(s.introKey()), x + 2, y + 1, w - 4, t.ink()) + 6;
        }
        List<Section> counted = v.sections().stream().filter(GuideModel::counted).toList();
        if (counted.isEmpty()) {
            return y;
        }
        y = rows(f, List.of(Row.heading(Component.translatable(KEY + "progress"), null)), x, y, w, style, false);
        for (Section c : counted) {
            String id = "guide:progress:" + c.id();
            Rect band = new Rect(x, y, w, BAR_ROW - 2);
            boolean drawn = f.whole(y, band.h()) && y >= f.clipTop();
            boolean hot = f.hovered(band) || f.focused(id);
            Component title = GuideModel.sectionTitle(c.id());
            if (drawn) {
                if (hot) {
                    f.g.fill(band.x(), band.y(), band.right(), band.bottom(), (t.accent() & 0xFFFFFF) | 0x22000000);
                }
                String n = GuideModel.counter(c);
                int nw = f.font().width(n);
                f.g.drawString(f.font(), TextCache.cut(f.font(), title.getString(), w - 10 - nw, f.font()::width), x + 2, y + 2, hot ? t.accent() : t.ink(), false);
                f.g.drawString(f.font(), n, x + w - 2 - nw, y + 2, t.muted(), false);
                net.ofatech.supernaturalbloodlines.shared.hub.kit.client.KitWidgets.bar(f.g, t, new Rect(x + 2, y + 12, w - 4, 6), GuideModel.progress(c));
            }
            f.row(id, band, title.copy().append(", ").append(GuideModel.counterNarration(c)), drawn, false, () -> GuideNav.openSection(c.id()));
            if (drawn && f.focused(id)) {
                KitDraw.focusRing(f.g, BookGuidePage.ring(band), t.focusColor());
            }
            y += BAR_ROW;
        }
        return y;
    }

    private static void heading(HubScreen.Frame f, Row r, int x, int y, int ty, int w, Style style, boolean first) {
        HubTheme t = f.theme();
        String label = r.label().getString();
        String right = r.right() == null ? "" : r.right();
        int rightW = f.font().width(right);
        if (style == Style.BOOK || style == Style.TENSURA) {
            label = label.toUpperCase(Locale.ROOT);
        }
        f.g.drawString(f.font(), LabelFit.cut(label, w - 4 - (rightW > 0 ? rightW + 6 : 0), f.font()::width), x + 2, ty, style == Style.PLAIN ? t.accent() : t.muted(), false);
        if (rightW > 0) {
            f.g.drawString(f.font(), right, x + w - 2 - rightW, ty, t.muted(), false);
        }
        if (!first && style == Style.BOOK) {
            f.g.fill(x, BookGuidePage.ruleY(ty), x + w, BookGuidePage.ruleY(ty) + 1, t.muted());
        } else if (style == Style.STAGE || style == Style.TENSURA) {
            f.g.fill(x, y + style.band - 1, x + w, y + style.band, (t.muted() & 0xFFFFFF) | 0x80000000);
        }
    }

    private static void dots(HubScreen.Frame f, int from, int to, int ty) {
        int color = f.theme().muted() & 0x80FFFFFF | 0x80000000;
        KitDraw.batch(f.g, () -> {
            for (int dx = from; dx < to; dx += 3) {
                f.g.fill(dx, ty + 7, dx + 1, ty + 8, color);
            }
        });
    }

    /** The search field in {@code box} (a hint while empty); a click or {@code /} gives it the keyboard. */
    static void searchField(HubScreen.Frame f, Rect box) {
        String q = GuideNav.query();
        Component hint = Component.translatable(KEY + "search.hint");
        Component name = Component.translatable(KEY + "search");
        String text = q.isEmpty() && !GuideNav.typing() ? LabelFit.cut(name.getString(), box.w() - 9, f.font()::width) : q;
        // the field's name first, then what is typed (or the hint), so a screen reader says what the field is
        Component tip = name.copy().append(q.isEmpty() ? Component.literal(". ").append(hint) : Component.literal(": " + q));
        PageWidgets.field(f, SEARCH, box, text, q.length(), GuideNav.typing(), false, tip, () -> GuideNav.typing(true));
    }

    /**
     * "Guide › Section › Entry", muted, one line from {@code y}: every crumb but the last opens its level. The last is cut to the width that is left.
     * Returns the y under it.
     */
    static int crumbs(HubScreen.Frame f, View v, int x, int y, int w) {
        HubTheme t = f.theme();
        List<Component> names = new ArrayList<>(List.of(Component.translatable(KEY + "crumb.root"), GuideModel.sectionTitle(v.section().id())));
        List<GuideNav.Location> to = new ArrayList<>(List.of(GuideNav.Location.LANDING, new GuideNav.Location(v.section().id(), null)));
        if (v.entry() != null) {
            names.add(GuideModel.title(v.entry()));
        }
        String sep = " \u203a ";
        // the crumb is the region's first line: its band starts at y, or the clip top would always hide it
        boolean drawn = f.whole(y, 10) && y >= f.clipTop();
        int cx = x;
        for (int i = 0; i < names.size(); i++) {
            boolean last = i == names.size() - 1;
            String s = names.get(i).getString();
            int left = x + w - cx;
            String shown = TextCache.cut(f.font(), s, Math.max(8, left), f.font()::width);
            int sw = f.font().width(shown);
            Rect hit = new Rect(cx - 1, y, sw + 2, 10);
            boolean hot = !last && f.hovered(hit);
            if (drawn) {
                f.g.drawString(f.font(), shown, cx, y, hot ? t.accent() : t.muted(), false);
            }
            if (!last) {
                GuideNav.Location level = to.get(i);
                String id = "guide:crumb:" + i;
                f.target(id, hit, List.of(names.get(i)), () -> GuideNav.up(level));
                if (drawn && f.focused(id)) {
                    KitDraw.focusRing(f.g, BookGuidePage.ring(hit), t.focusColor());
                }
                cx += sw;
                if (drawn) {
                    f.g.drawString(f.font(), sep, cx, y, t.muted(), false);
                }
                cx += f.font().width(sep);
            }
        }
        return y + 11;
    }

    /** The bookmark star of an unlocked entry at ({@code x}, {@code y}), 10 px square; none on a locked one. Returns its width (0 when not drawn). */
    static int star(HubScreen.Frame f, View v, int x, int y) {
        Entry e = v.entry();
        if (!GuideModel.unlocked(e)) {
            return 0;
        }
        List<String> stored = HubClientConfig.guideBookmarks();
        boolean on = stored.contains(e.id());
        List<String> marks = on ? stored : GuideMarks.makeRoom(stored, id -> GuideModel.entry(v.sections(), id) != null);
        boolean can = on || !GuideMarks.full(marks);
        Rect r = new Rect(x - 1, y, 10, 10);
        // the bookmark of an entry not shown here given up to make room: say which before the click (one at most: the stored list is capped at MAX)
        String dropped = stored.stream().filter(id -> !marks.contains(id)).findFirst().orElse(null);
        Component name = on ? Component.translatable(KEY + "bookmark.remove")
                : !can ? Component.translatable(KEY + "bookmark.full", GuideMarks.MAX)
                : dropped != null ? Component.translatable(KEY + "bookmark.add_drop", GuideModel.markTitle(dropped))
                : Component.translatable(KEY + "bookmark.add");
        if (f.whole(r.y(), r.h()) && r.y() >= f.clipTop()) {
            HubTheme t = f.theme();
            f.g.drawString(f.font(), on ? "\u2605" : "\u2606", x, y, on || can && f.hovered(r) ? t.accent() : t.muted(), false);
            if (f.focused("guide:star")) {
                KitDraw.focusRing(f.g, BookGuidePage.ring(r), t.focusColor());
            }
        }
        f.target("guide:star", r, List.of(name), can ? () -> HubClientConfig.setGuideBookmarks(GuideMarks.toggle(marks, e.id())) : null);
        return 10;
    }

    /** Back on a section or entry page: one level up (where the player came from when the stack has it). */
    static void back(View v) {
        if (!GuideNav.back()) {
            GuideNav.up(v.entry() != null ? new GuideNav.Location(v.section().id(), null) : GuideNav.Location.LANDING);
        }
    }

    /** Moves to the entry beside this one (Previous / Next): replaces the location, so Back still goes up a level. */
    static void step(Entry to) {
        GuideNav.step(to.id());
    }

    // ---- keys

    static boolean typing() {
        return GuideNav.typing();
    }

    /** Esc and Backspace: the field first while typing; otherwise Back, false when there is nothing to go back to (the hub then does its own Back). */
    static boolean keyPressed(int key, int modifiers) {
        String q = GuideNav.query();
        if (GuideNav.typing()) {
            switch (key) {
                case GLFW.GLFW_KEY_BACKSPACE -> {
                    if (!q.isEmpty()) {
                        GuideNav.query(q.substring(0, q.length() - 1));
                    }
                }
                // the first Esc clears the query, the next leaves the field
                case GLFW.GLFW_KEY_ESCAPE -> {
                    if (q.isEmpty()) {
                        GuideNav.typing(false);
                    } else {
                        GuideNav.query("");
                    }
                }
                case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_TAB -> GuideNav.typing(false);
                default -> {
                }
            }
            return true;
        }
        if (key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_BACKSPACE) {
            return false;
        }
        if (GuideNav.back()) {
            return true;
        }
        // results left on the landing page: the first Back clears them, the next leaves the Guide as before
        if (GuideNav.at().section() == null && !q.isEmpty()) {
            GuideNav.query("");
            return true;
        }
        return false;
    }

    /** A typed character goes into the field while typing; otherwise {@code /} on the landing page opens the field and is not typed (B19). */
    static boolean charTyped(char c) {
        if (!GuideNav.typing()) {
            if (c == '/' && GuideNav.at().section() == null) {
                GuideNav.typing(true);
                return true;
            }
            return false;
        }
        String q = GuideNav.query();
        if (c >= 32 && q.length() < MAX_QUERY) {
            GuideNav.query(q + c);
        }
        return true;
    }
}
