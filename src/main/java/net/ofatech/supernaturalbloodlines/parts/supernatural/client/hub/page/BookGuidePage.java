package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideNav;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideSections;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.UiKit;

/**
 * The Grimoire's Guide (design doc §10.1), an open book. Landing: the head, the intro with a drop cap, the search field and the personal rows on the left,
 * the Contents (roman numerals, the section's item, dotted leaders to its counter) or the search results on the right. A section: the crumb, its intro and
 * Back on the left, its entries on the right. An entry: the crumb, the star, its picture, Previous / Next and its section's entries on the left, the text
 * with a drop cap on the right.
 */
public final class BookGuidePage implements HubPageView {
    private static final String KEY = GuideModel.KEY;
    private static final String BOOK = PageKit.HUB + "book.guide.";

    static boolean marksOpen(int row, int open) {
        return row == open;
    }

    /** Where the chapter ends once the link to the Bloodline page is drawn under it: always lower than where its text ended. */
    static int afterLink(int textEnd) {
        return textEnd + 6 + 12;
    }

    /** A row: the text 9 px tall from its y, with 3 px of air above it (where a group's rule goes) and 2 under it. Rows tile, so nothing of one is drawn over the next. */
    static final int ROW = 14;
    static final int ROW_ABOVE = 3;

    /** The band of the row whose text stands at {@code y}: its highlight, its target and its focus ring, all inside it. */
    static Rect row(int x, int y, int w) {
        return new Rect(x - 1, y - ROW_ABOVE, w + 2, ROW);
    }

    /** The box given to the focus ring of a row: the band less the ring's reach, so the ring stays inside the row and never crosses its neighbours. */
    static Rect ring(Rect band) {
        int out = UiKit.FOCUS_OUT;
        return new Rect(band.x() + out, band.y() + out, band.w() - 2 * out, band.h() - 2 * out);
    }

    /** The y of the rule over a row that starts a group: the band's top pixel, clear of the text under it and of the row above. */
    static int ruleY(int y) {
        return y - ROW_ABOVE;
    }

    static String roman(int n) {
        int[] v = {50, 40, 10, 9, 5, 4, 1};
        String[] s = {"L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < v.length; i++) {
            while (n >= v[i]) {
                out.append(s[i]);
                n -= v[i];
            }
        }
        return out.toString();
    }

    @Override
    public void render(HubScreen.Frame f) {
        GuideCodex.View v = GuideCodex.prepare(f);
        HubTheme t = f.theme();
        Rect l = f.region(BookKit.MAIN);
        Rect r = f.region(BookKit.SIDE);
        // the left page holds the search field on the landing page: typing must not move it, so its key leaves the query out
        f.shows(BookKit.MAIN, v.landing() ? "landing" : GuideNav.key());
        f.shows(BookKit.SIDE, GuideCodex.listKey(v, GuideNav.key()));
        if (v.landing()) {
            int y = BookKit.head(f, BookKit.MAIN, Component.translatable(KEY + "title"), Component.translatable(KEY + "subtitle"));
            y = BookKit.dropCap(f, Component.translatable(KEY + "landing.intro"), l.x(), y, l.w(), t.ink()) + 4;
            GuideCodex.searchField(f, new Rect(l.x(), y, l.w(), PageWidgets.H));
            y += PageWidgets.H + 6 + ROW_ABOVE;
            f.end(GuideCodex.rows(f, GuideCodex.personalRows(v), l.x() - 1, y - ROW_ABOVE, l.w() + 2, GuideCodex.Style.BOOK, false));

            int sy = f.begin(BookKit.SIDE);
            Component head = Component.translatable(v.searching() ? KEY + "search" : BOOK + "contents");
            sy = BookKit.caps(f, head, r.x(), sy, r.w(), t.muted()) + ROW_ABOVE;
            sy = GuideCodex.rows(f, v.searching() ? GuideCodex.resultRows(v) : GuideCodex.sectionRows(v), r.x() - 1, sy - ROW_ABOVE, r.w() + 2, GuideCodex.Style.BOOK, false);
            f.end(v.searching() ? sy : GuideCodex.panel(f, v, r.x() - 1, sy + 8, r.w() + 2, GuideCodex.Style.BOOK));
            return;
        }
        int y = f.begin(BookKit.MAIN);
        y = GuideCodex.crumbs(f, v, l.x(), y, l.w() - (v.entry() != null ? 14 : 0)) + 2;
        if (v.entry() == null) {
            y = PageKit.title(f, GuideModel.sectionTitle(v.section().id()), l.x(), y, l.w(), t.ink());
            t.drawRule(f.g, l.x(), y + 2, l.w());
            y = GuideModel.intro(f, v.section(), l.x(), y + 8, l.w(), true);
            Component back = Component.translatable(KEY + "back");
            BookKit.link(f, "guide:back", back, l.right() - f.font().width(back), y + 6, List.of(back), () -> GuideCodex.back(v));
            f.end(y + 6 + 12);

            GuideCodex.filterChrome(f, v, BookKit.SIDE, 0);
            int sy = f.begin(BookKit.SIDE);
            sy = BookKit.caps(f, Component.translatable(KEY + "entries"), r.x(), sy, r.w(), t.muted()) + ROW_ABOVE;
            if (BestiaryView.isBestiary(v)) {
                f.end(BestiaryView.grid(f, v, r.x() - 1, sy - ROW_ABOVE, r.w() + 2, BestiaryView.Look.BOOK, GuideCodex.Style.BOOK));
                return;
            }
            f.end(GuideCodex.rows(f, GuideCodex.entryRows(v), r.x() - 1, sy - ROW_ABOVE, r.w() + 2, GuideCodex.Style.BOOK, true));
            return;
        }
        GuideCodex.star(f, v, l.right() - 9, y - 13);
        if (GuideModel.beast(v.entry()) != null) {
            // a creature's head in place of the list: Previous / Next walk the Bestiary
            y = BestiaryView.head(f, v.entry(), l.x(), y, l.w());
            f.end(stepLinks(f, v, l, y + 2));
            int sy = BookKit.head(f, BookKit.SIDE, GuideModel.title(v.entry()), null);
            f.end(GuideModel.drawBody(f, v.entry(), r.x(), sy, r.w(), true));
            return;
        }
        // the portrait or the section's item, whole or not at all
        if (f.whole(y, 24) && y >= f.clipTop() && GuideModel.icon(f, v.section(), v.entry(), l.x(), y, 24)) {
            y += 28;
        }
        y = stepLinks(f, v, l, y);
        t.drawRule(f.g, l.x(), y + 2, l.w());
        y += 8 + ROW_ABOVE;
        f.end(GuideCodex.rows(f, GuideCodex.entryRows(v), l.x() - 1, y - ROW_ABOVE, l.w() + 2, GuideCodex.Style.BOOK, true));

        int sy = BookKit.head(f, BookKit.SIDE, GuideModel.title(v.entry()), null);
        f.end(GuideModel.drawBody(f, v.entry(), r.x(), sy, r.w(), true));
    }

    /** "‹ Previous" at the left and "Next ›" at the right, a muted word at the section's ends. Returns the y under them. */
    private static int stepLinks(HubScreen.Frame f, GuideCodex.View v, Rect l, int y) {
        Optional<GuideSections.Entry> prev = v.neighbour(-1);
        Optional<GuideSections.Entry> next = v.neighbour(1);
        Component p = Component.translatable(KEY + "prev");
        Component n = Component.translatable(KEY + "next");
        BookKit.link(f, "guide:prev", p, l.x(), y, List.of(prev.map(GuideModel::title).orElse(p)), prev.<Runnable>map(e -> () -> GuideCodex.step(e)).orElse(null));
        BookKit.link(f, "guide:next", n, l.right() - f.font().width(n), y, List.of(next.map(GuideModel::title).orElse(n)), next.<Runnable>map(e -> () -> GuideCodex.step(e)).orElse(null));
        return y + 11;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, double dx, double dy, int button) {
        return BestiaryView.mouseDragged(mouseX, mouseY, dx, button);
    }

    @Override
    public boolean keyPressed(int key, int modifiers) {
        return GuideCodex.keyPressed(key, modifiers);
    }

    @Override
    public boolean typing() {
        return GuideCodex.typing();
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        return GuideCodex.charTyped(c);
    }
}