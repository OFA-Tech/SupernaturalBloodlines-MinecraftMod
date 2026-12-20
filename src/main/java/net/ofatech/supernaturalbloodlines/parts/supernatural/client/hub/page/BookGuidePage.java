package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideChapters;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.HubPage;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.KitDraw;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.UiKit;

/**
 * The Grimoire's Guide: contents on the left (roman numerals, dotted leaders to the page), the chapter on the right with a drop cap, and a dog-ear
 * that turns to the next chapter.
 */
public final class BookGuidePage implements HubPageView {
    private static final String KEY = PageKit.HUB + "guide.";
    private static final String BOOK = PageKit.HUB + "book.guide.";
    private String chapter;

    /**
     * What the right of a Contents row says. Every chapter is read on the same spread, so a page number would be the same for all of them ("p. 14" on every row);
     * the one that is open says so, and the rest just lead to the edge.
     */
    static boolean marksOpen(int row, int open) {
        return row == open;
    }

    /** Where the chapter ends once the link to the Bloodline page is drawn under it: always lower than where its text ended. */
    static int afterLink(int textEnd) {
        return textEnd + 6 + 12;
    }

    /** A Contents row: the text 9 px tall from its y, with 3 px of air above it (where a group's rule goes) and 2 under it. Rows tile, so nothing of one is drawn over the next. */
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
        int[] v = {10, 9, 5, 4, 1};
        String[] s = {"X", "IX", "V", "IV", "I"};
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
        HubPage.Context c = f.view.context();
        List<String> ids = FactionGuideView.withFactions(GuideChapters.forRaces(c.creature(), c.magic(), c.werewolves(), c.enchanted(), c.loadout(), net.ofatech.supernaturalbloodlines.core.EnabledParts.isEnabled("bosses")));
        chapter = GuideLinks.chapterOr(chapter);
        if (chapter == null || !ids.contains(chapter)) {
            chapter = ids.get(0);
        }
        HubTheme t = f.theme();
        Rect r = f.region(BookKit.MAIN);
        int y = BookKit.head(f, BookKit.MAIN, Component.translatable(KEY + "title"), Component.translatable(KEY + "subtitle"));
        y = BookKit.caps(f, Component.translatable(BOOK + "contents"), r.x(), y, t.muted()) + ROW_ABOVE;
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            boolean on = id.equals(chapter);
            Rect hit = row(r.x(), y, r.w());
            // a row half under either edge is not drawn (the scroll shows it), so no half line sits under the top of the page
            boolean drawn = f.whole(hit.y(), hit.h()) && hit.y() >= f.clipTop();
            if (drawn && on) {
                f.g.fill(hit.x(), hit.y(), hit.right(), hit.bottom(), (t.accent() & 0xFFFFFF) | 0x22000000);
            }
            Component name = FactionGuideView.title(id);
            if (drawn) {
                f.g.drawString(f.font(), roman(i + 1) + ".", r.x(), y, on ? t.accent() : t.muted(), false);
            }
            Component mark = marksOpen(i, ids.indexOf(chapter)) ? Component.translatable(BOOK + "reading") : Component.empty();
            if (drawn) {
                BookKit.leader(f, name, mark, r.x() + 30, y, r.w() - 30, on ? t.accent() : t.muted());
            }
            if (drawn && i > 0 && FactionGuideView.is(id) && !FactionGuideView.is(ids.get(i - 1))) {
                f.g.fill(r.x(), ruleY(y), r.right(), ruleY(y) + 1, t.muted());
            }
            String target = "chapter:" + id;
            f.row(target, hit, name, drawn, BookKit.leaderFits(f.font(), name, mark, r.w() - 30), () -> chapter = id);
            if (drawn && f.focused(target)) {
                KitDraw.focusRing(f.g, ring(hit), t.focusColor());
            }
            y += ROW;
        }
        f.end(y);

        Rect s = f.region(BookKit.SIDE);
        f.shows(BookKit.SIDE, GuideLinks.shown(chapter));
        int sy = BookKit.head(f, BookKit.SIDE, FactionGuideView.title(chapter), null);
        if (FactionGuideView.is(chapter)) {
            sy = FactionGuideView.draw(f, chapter, s.x(), sy, s.w());
        } else {
            sy = BookKit.dropCap(f, Component.translatable(GuideChapters.bodyKey(chapter)), s.x(), sy, s.w(), t.ink());
        }
        if (GuideLinks.CHAPTER.equals(chapter)) {
            Component to = Component.translatable(KEY + "bosses.link");
            // BookKit.link returns the link's width, not a y: taking it for one made the chapter look 90 pixels long and switched its scrolling off
            BookKit.link(f, "guide:bloodline", to, s.x(), sy + 6, List.of(Component.translatable("supernaturalbloodlines.hub.page.bloodline")),
                    () -> f.screen().setPage(net.ofatech.supernaturalbloodlines.shared.hub.HubPage.BLOODLINE));
            sy = afterLink(sy);
        }
        int at = ids.indexOf(chapter);
        if (at < ids.size() - 1) {
            String next = ids.get(at + 1);
            Component label = Component.translatable(BOOK + "turn");
            BookKit.link(f, "guide:turn", label, s.right() - f.font().width(label), Math.max(sy + 6, f.floor() - 12), List.of(FactionGuideView.title(next)),
                    () -> chapter = next);
        }
        // the foot in the page's own (scrolled) coordinates: the region's bottom on screen would count a stale scroll as content and keep it
        f.end(Math.max(sy + 6, f.floor()));
    }
}
