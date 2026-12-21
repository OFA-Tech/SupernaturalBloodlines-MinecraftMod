package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideFilter;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideFolds;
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
               @Nullable Entry entry, boolean muted, boolean on, boolean note, @Nullable Runnable open, boolean fold) {
        static Row heading(Component label, @Nullable String right) {
            return new Row(null, label, right, null, null, null, true, false, false, null, false);
        }

        static Row note(Component text) {
            return new Row(null, text, null, null, null, null, true, false, true, null, false);
        }

        boolean item() {
            return open != null && !fold;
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
                    s, null, false, false, false, () -> GuideNav.openSection(s.id()), false));
        }
        return out;
    }

    /** One line of an open section's list: a group's heading ({@code entry} null) or an entry. */
    record Line(@Nullable String group, @Nullable Entry entry) {
    }

    private static final Map<String, GuideFilter.State> FILTERS = new HashMap<>();
    private static List<Entry> keptCache = List.of();
    private static Integer keptKey;

    /** Whether the section has the filter header and the paged list (the Bestiary and the Lore). */
    static boolean filterable(Section s) {
        return s.id().equals("bestiary") || s.id().equals("lore");
    }

    /** The section's filters, kept for the session; a section without them always shows everything. */
    static GuideFilter.State filter(Section s) {
        return filterable(s) ? FILTERS.getOrDefault(s.id(), GuideFilter.State.ALL) : GuideFilter.State.ALL;
    }

    static void filter(Section s, GuideFilter.State st) {
        FILTERS.put(s.id(), st);
    }

    /** What a list region's scroll follows, after {@code base}: the filters of a filtered section, so a new filter starts at the top and a fold does not move it. */
    static String listKey(View v, String base) {
        return base + (v.section() != null && filterable(v.section()) ? "|" + filter(v.section()).key() : "");
    }

    /** The mod picker under the header is open. */
    private static boolean picking;

    /**
     * A filtered section's own header and foot in {@code region} (the Appearance gallery's pattern): the chip rows reserved at the top (Found / Unknown / All,
     * Bosses / Creatures in the Bestiary, the sort and the mod picker), and the bar reserved at the foot, {@code cutBelow} over the region's bottom, with the
     * count and Previous / Next page. Nothing on other sections or on an entry page. Call before {@link HubScreen.Frame#begin}.
     */
    static void filterChrome(HubScreen.Frame f, View v, String region, int cutBelow) {
        if (v.section() == null || v.entry() != null || !filterable(v.section())) {
            return;
        }
        Section s = v.section();
        GuideFilter.State st = filter(s);
        Rect r = f.region(region);
        List<GalleryParts.Tab> shown = new ArrayList<>();
        for (GuideFilter.Found fo : GuideFilter.Found.values()) {
            String n = fo.name().toLowerCase(Locale.ROOT);
            shown.add(tab("guide:filter:" + n, Component.translatable(KEY + "filter." + n), st.found() == fo, () -> filter(s, st.found(fo))));
        }
        if (s.id().equals("bestiary")) {
            for (GuideFilter.Kind k : List.of(GuideFilter.Kind.BOSSES, GuideFilter.Kind.CREATURES)) {
                String n = k.name().toLowerCase(Locale.ROOT);
                // a second click on the chosen kind shows both again
                shown.add(tab("guide:filter:" + n, Component.translatable(KEY + "group." + n), st.kind() == k, () -> filter(s, st.kind(st.kind() == k ? GuideFilter.Kind.ALL : k))));
            }
        }
        int y = GalleryParts.textTabs(f, shown, r.x() + 2, r.y() + 2, r.w() - 4, 10);
        Component mod = Component.translatable(KEY + "filter.mod", st.mod() == null ? Component.translatable(KEY + "filter.mod.all") : groupTitle(st.mod()))
                .append(picking ? " \u25b4" : " \u25be");
        List<GalleryParts.Tab> order = List.of(
                tab("guide:filter:sort_mod", Component.translatable(KEY + "filter.sort.mod"), st.sort() == GuideFilter.Sort.MOD, () -> filter(s, st.sort(GuideFilter.Sort.MOD))),
                tab("guide:filter:sort_az", Component.translatable(KEY + "filter.sort.az"), st.sort() == GuideFilter.Sort.AZ, () -> filter(s, st.sort(GuideFilter.Sort.AZ))),
                tab("guide:filter:mod", fit(f, mod, r.w() - 4), picking || st.mod() != null, () -> picking = !picking));
        y = GalleryParts.textTabs(f, order, r.x() + 2, y, r.w() - 4, 10);
        if (picking) {
            // only the mods that have entries here
            List<GalleryParts.Tab> mods = new ArrayList<>(List.of(tab("guide:filter:mod:all", Component.translatable(KEY + "filter.mod.all"), st.mod() == null, () -> filter(s, st.mod(null)))));
            for (String g : GuideFilter.mods(s.entries().stream().map(Entry::group).filter(Objects::nonNull).toList())) {
                mods.add(tab("guide:filter:mod:" + g, fit(f, groupTitle(g), r.w() - 4), g.equals(st.mod()), () -> filter(s, st.mod(g))));
            }
            y = GalleryParts.textTabs(f, mods, r.x() + 2, y, r.w() - 4, 10);
        }
        f.g.fill(r.x(), y, r.right(), y + 1, (f.theme().muted() & 0xFFFFFF) | 0x80000000);
        f.reserveTop(region, y + 3 - r.y());
        f.reserve(region, cutBelow + PageWidgets.H + 4);
        pageBar(f, v, r.x(), r.bottom() - cutBelow - PageWidgets.H, r.w());
    }

    /** Development only (the dev shots): sets a section's filters from {@code found.kind.sort.mod[.pick]}. */
    static void devFilter(String section, String spec) {
        String[] p = spec.split("\\.");
        Locale r = Locale.ROOT;
        FILTERS.put(section, new GuideFilter.State(GuideFilter.Found.valueOf(p[0].toUpperCase(r)), p[3].equals("all") ? null : p[3],
                GuideFilter.Kind.valueOf(p[1].toUpperCase(r)), GuideFilter.Sort.valueOf(p[2].toUpperCase(r)), 0));
        picking = p.length > 4 && p[4].equals("pick");
    }

    private static GalleryParts.Tab tab(String id, Component label, boolean on, Runnable pick) {
        return new GalleryParts.Tab(id, label, on, true, null, pick);
    }

    private static Component fit(HubScreen.Frame f, Component c, int w) {
        return Component.literal(LabelFit.cut(c.getString(), w, f.font()::width));
    }

    /** The foot bar: "12 of 812" (and the page when there is more than one) at the left, Previous / Next page at the right. */
    private static void pageBar(HubScreen.Frame f, View v, int x, int y, int w) {
        Section s = v.section();
        GuideFilter.State st = filter(s);
        int lines = allLines(v).size();
        int pages = GuideFilter.pages(lines);
        int page = GuideFilter.clamp(st.page(), lines);
        Component prev = Component.translatable(KEY + "prev");
        Component next = Component.translatable(KEY + "next");
        int pw = PageWidgets.widthOf(f.font(), prev);
        int nw = PageWidgets.widthOf(f.font(), next);
        PageWidgets.button(f, "guide:page:prev", new Rect(x + w - pw - nw - 4, y, pw, PageWidgets.H), prev, page > 0, false, null, () -> filter(s, st.page(page - 1)));
        PageWidgets.button(f, "guide:page:next", new Rect(x + w - nw, y, nw, PageWidgets.H), next, page < pages - 1, false, null, () -> filter(s, st.page(page + 1)));
        Component count = Component.translatable(KEY + "filter.count", NumberText.grouped(kept(s).size()), NumberText.grouped(s.entries().size()));
        if (pages > 1) {
            count = count.copy().append(" \u00b7 ").append(Component.translatable(KEY + "filter.page", NumberText.grouped(page + 1), NumberText.grouped(pages)));
        }
        int room = w - pw - nw - 10;
        String shown = LabelFit.cut(count.getString(), room, f.font()::width);
        f.g.drawString(f.font(), shown, x + 2, y + (PageWidgets.H - 8) / 2, f.theme().muted(), false);
        f.target("guide:page:count", new Rect(x, y, Math.min(room, f.font().width(shown) + 4), PageWidgets.H), List.of(count), null);
    }

    /** The section's entries the filters keep, in the section's order or A-Z (unknown ones last); worked out again only when something it reads changes. */
    static List<Entry> kept(Section s) {
        GuideFilter.State st = filter(s);
        int key = Objects.hash(System.identityHashCode(s.entries()), st.found(), st.mod(), st.kind(), st.sort(), FactionGuideView.found().size(),
                FactionGuideView.bestiary().size(), GuideModel.lang());
        if (keptKey == null || key != keptKey) {
            List<Entry> out = new ArrayList<>(s.entries().stream()
                    .filter(e -> GuideFilter.keep(st, e.group(), GuideModel.unlocked(e), e.kind() == GuideSections.Kind.BOSS)).toList());
            if (st.sort() == GuideFilter.Sort.AZ) {
                out.sort(Comparator.<Entry, Boolean>comparing(e -> !GuideModel.unlocked(e))
                        .thenComparing(e -> GuideModel.title(e).getString(), String.CASE_INSENSITIVE_ORDER).thenComparing(Entry::id));
            }
            keptCache = List.copyOf(out);
            keptKey = key;
        }
        return keptCache;
    }

    /**
     * The open section's list before paging: each group's heading and, while the group is open (or holds the open entry), its kept entries; one flat list when
     * sorted A-Z or when the section has no groups.
     */
    static List<Line> allLines(View v) {
        Section s = v.section();
        List<Entry> kept = kept(s);
        boolean grouped = filter(s).sort() == GuideFilter.Sort.MOD && s.entries().stream().anyMatch(e -> e.group() != null);
        if (!grouped) {
            return kept.stream().map(e -> new Line(null, e)).toList();
        }
        List<String> open = HubClientConfig.guideOpenGroups();
        List<Line> out = new ArrayList<>();
        String group = null;
        boolean shown = false;
        for (Entry e : kept) {
            if (out.isEmpty() || !Objects.equals(e.group(), group)) {
                group = e.group();
                shown = group == null || expanded(v, s, group, open);
                if (group != null) {
                    out.add(new Line(group, null));
                }
            }
            if (shown) {
                out.add(new Line(group, e));
            }
        }
        return out;
    }

    /** A group is open when the player opened it, or while it holds the open entry. */
    static boolean expanded(View v, Section s, String group, List<String> open) {
        return GuideFolds.open(open, s.id(), group) || v.entry() != null && group.equals(v.entry().group());
    }

    /** The page of the list shown (only a filtered section pages). */
    static List<Line> lines(View v) {
        List<Line> all = allLines(v);
        return filterable(v.section()) ? GuideFilter.page(all, filter(v.section()).page()) : all;
    }

    /** "found / total" of a group, over the whole section (filters change the list, not the counts). */
    static int[] groupCount(Section s, String group) {
        int[] n = new int[2];
        for (Entry e : s.entries()) {
            if (group.equals(e.group())) {
                n[1]++;
                n[0] += GuideModel.unlocked(e) ? 1 : 0;
            }
        }
        return n;
    }

    /** A group's heading as a row that opens or closes it: "Vampirism 0 / 16 ▸", read as "Vampirism, 0 of 16, collapsed". */
    static Row foldRow(View v, String group) {
        Section s = v.section();
        int[] n = groupCount(s, group);
        boolean open = expanded(v, s, group, HubClientConfig.guideOpenGroups());
        String count = Component.translatable(KEY + "count", NumberText.grouped(n[0]), NumberText.grouped(n[1])).getString();
        Component said = Component.translatable(KEY + "group.narrate." + (open ? "open" : "closed"), groupTitle(group),
                Component.translatable(KEY + "count.narrate", NumberText.grouped(n[0]), NumberText.grouped(n[1])));
        Runnable flip = () -> HubClientConfig.setGuideOpenGroups(GuideFolds.toggle(HubClientConfig.guideOpenGroups(), s.id(), group));
        return new Row("guide:group:" + group, groupTitle(group), count + (open ? " \u25be" : " \u25b8"), said, s, null, false, open, false, flip, true);
    }

    /** The open section's list as rows: the group headings that fold, their entries, the open entry marked. */
    static List<Row> entryRows(View v) {
        List<Row> out = new ArrayList<>();
        for (Line l : lines(v)) {
            if (l.entry() == null) {
                out.add(foldRow(v, l.group()));
                continue;
            }
            Entry e = l.entry();
            Row row = entryRow("guide:entry:" + e.id(), v.section(), e, null, () -> GuideNav.openEntry(e.section(), e.id()));
            boolean on = v.entry() != null && v.entry().id().equals(e.id());
            out.add(on ? new Row(row.target(), row.label(), null, null, row.section(), e, row.muted(), true, false, () -> { }, false) : row);
        }
        if (out.isEmpty()) {
            out.add(Row.note(Component.translatable(KEY + "filter.none")));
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
        return new Row(target, GuideModel.title(e), right, said, s, e, locked, false, false, open, false);
    }

    static Component groupTitle(String group) {
        return switch (group) {
            case "bosses", "creatures", "rules", "diaries" -> Component.translatable(KEY + "group." + group);
            default -> FactionGuideView.modName(group);
        };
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
                Rect band = new Rect(x, y, w, style.band);
                boolean hot = r.fold() && f.hovered(band);
                if (drawn) {
                    if (hot) {
                        f.g.fill(band.x(), band.y(), band.right(), band.bottom(), (t.accent() & 0xFFFFFF) | 0x22000000);
                    }
                    heading(f, r, x, y, ty, w, style, first);
                }
                if (r.fold()) {
                    // a group that folds: the mouse, Enter or Space opens or closes it, and the narrator says its count and state
                    f.row(r.target(), band, r.narration(), drawn, true, r.open());
                    if (drawn && f.focused(r.target())) {
                        KitDraw.focusRing(f.g, BookGuidePage.ring(band), t.focusColor());
                    }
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
