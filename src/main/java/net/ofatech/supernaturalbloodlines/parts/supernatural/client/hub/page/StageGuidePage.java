package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideNav;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideSections;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.theme.BloodMoonLayout;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.Detail;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.TextCache;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.KitDraw;

/**
 * The Guide for the Blood Moon and Tensura (design doc §10.2, §10.3; B14). Blood Moon: the landing page's personal rows and search on the left, six section
 * cards (2 × 3) on the right; a section's intro left and its numbered entries right. Tensura (its own hook, {@link #tensura}): the {@code ◆} list on the
 * left and the "Analysis" pane on the right. Both: an entry's head and its section's entries on the left, its text on the right, and Back, Previous and
 * Next as the theme's detail actions (the floating bar, the info pane).
 */
public final class StageGuidePage implements HubPageView {
    private static final String KEY = GuideModel.KEY;
    private static final int CARD_H = 40;
    private static final int GAP = 6;

    /** The Tensura look: the list on the left, the info on the right, diamonds and capitals. */
    private static boolean tensura(HubScreen.Frame f) {
        return GuideModel.tensura(f.theme());
    }

    @Override
    public void render(HubScreen.Frame f) {
        GuideCodex.View v = GuideCodex.prepare(f);
        boolean tensura = tensura(f);
        GuideCodex.Style style = tensura ? GuideCodex.Style.TENSURA : GuideCodex.Style.STAGE;
        // the lists end above the floating bar of the Blood Moon; a theme whose detail is a pane at the side keeps nothing
        f.reserve(BookKit.MAIN, BloodMoonLayout.cardCut(f.region(BookKit.MAIN), f.layout().chrome().detail()));
        f.reserve(BookKit.SIDE, BloodMoonLayout.cardCut(f.region(BookKit.SIDE), f.layout().chrome().detail()));
        BookKit.moonHead(f, Component.translatable(KEY + "title"), Component.translatable(KEY + "subtitle"));
        HubTheme t = f.theme();
        String list = tensura ? BookKit.MAIN : BookKit.SIDE;
        String info = tensura ? BookKit.SIDE : BookKit.MAIN;
        if (v.entry() != null) {
            list = BookKit.MAIN;
            info = BookKit.SIDE;
        }
        Rect l = f.region(list);
        Rect in = f.region(info);
        f.shows(list, GuideCodex.listKey(v, GuideNav.key()));
        f.shows(info, v.landing() ? "landing" : GuideNav.key()); // the search field's side: typing must not move it

        if (v.landing()) {
            int y = f.begin(info);
            y = caption(f, tensura, "tensura.analysis", in, y);
            GuideCodex.searchField(f, new Rect(in.x(), y, in.w(), PageWidgets.H));
            y += PageWidgets.H + 6;
            f.end(GuideCodex.rows(f, GuideCodex.personalRows(v), in.x(), y, in.w(), style, false));
            int ly = f.begin(list);
            if (v.searching()) {
                ly = GuideCodex.rows(f, GuideCodex.resultRows(v), l.x(), ly, l.w(), style, false);
            } else {
                // Tensura tells about the pointed section in its info pane (detail); the Blood Moon under its cards
                ly = tensura ? GuideCodex.rows(f, GuideCodex.sectionRows(v), l.x(), ly, l.w(), style, false) : GuideCodex.panel(f, v, l.x(), cards(f, v, l, ly) + 8, l.w(), style);
            }
            f.end(ly);
            detail(f, v);
            return;
        }
        if (v.entry() == null) {
            int y = f.begin(info);
            y = GuideCodex.crumbs(f, v, in.x(), y, in.w()) + 2;
            y = caption(f, tensura, "tensura.appraisal", in, y);
            y = PageKit.title(f, GuideModel.sectionTitle(v.section().id()), in.x(), y, in.w(), t.ink());
            t.drawRule(f.g, in.x(), y + 2, in.w());
            f.end(GuideModel.intro(f, v.section(), in.x(), y + 8, in.w(), false));
            GuideCodex.filterChrome(f, v, list, BloodMoonLayout.cardCut(l, f.layout().chrome().detail()));
            int ly = f.begin(list);
            f.end(BestiaryView.isBestiary(v) ? BestiaryView.grid(f, v, l.x(), ly, l.w(), tensura ? BestiaryView.Look.TENSURA : BestiaryView.Look.STAGE, style)
                    : GuideCodex.rows(f, GuideCodex.entryRows(v), l.x(), ly, l.w(), style, false));
            detail(f, v);
            return;
        }
        int y = f.begin(list);
        y = GuideCodex.crumbs(f, v, l.x(), y, l.w() - 14) + 2;
        GuideCodex.star(f, v, l.right() - 9, y - 13);
        if (GuideModel.beast(v.entry()) != null) {
            f.end(BestiaryView.head(f, v.entry(), l.x(), y, l.w())); // Previous / Next are the detail's
        } else {
            if (f.whole(y, 24) && y >= f.clipTop() && GuideModel.icon(f, v.section(), v.entry(), l.x(), y, 24)) {
                y += 28;
            }
            t.drawRule(f.g, l.x(), y + 2, l.w());
            f.end(GuideCodex.rows(f, GuideCodex.entryRows(v), l.x(), y + 6, l.w(), style, false));
        }

        int sy = f.begin(info);
        sy = caption(f, tensura, "tensura.report", in, sy);
        sy = PageKit.title(f, GuideModel.title(v.entry()), in.x(), sy, in.w(), t.ink());
        t.drawRule(f.g, in.x(), sy + 2, in.w());
        f.end(GuideModel.drawBody(f, v.entry(), in.x(), sy + 8, in.w(), false));
        detail(f, v);
    }

    /** Tensura's pane caption ("« Analysis »"); nothing in the Blood Moon. Returns the y under it. */
    private static int caption(HubScreen.Frame f, boolean tensura, String key, Rect r, int y) {
        if (!tensura) {
            return y;
        }
        String text = "\u00ab " + Component.translatable(KEY + key).getString().toUpperCase(java.util.Locale.ROOT) + " \u00bb";
        if (f.whole(y, 10) && y >= f.clipTop()) {
            f.g.drawString(f.font(), TextCache.cut(f.font(), text, r.w(), f.font()::width), r.x(), y, f.theme().accent(), false);
        }
        return y + 13;
    }

    /** The six section cards, two to a row: the item, the title (cut, whole in the tooltip) and the counter; a card half under an edge is not drawn. */
    private static int cards(HubScreen.Frame f, GuideCodex.View v, Rect l, int y) {
        HubTheme t = f.theme();
        int w = (l.w() - GAP) / 2;
        List<GuideSections.Section> all = v.sections();
        for (int i = 0; i < all.size(); i++) {
            GuideSections.Section s = all.get(i);
            Rect c = new Rect(l.x() + (i % 2) * (w + GAP), y + (i / 2) * (CARD_H + GAP), w, CARD_H);
            String id = "guide:section:" + s.id();
            boolean drawn = f.whole(c.y(), c.h()) && c.y() >= f.clipTop();
            Component title = GuideModel.sectionTitle(s.id());
            if (f.hovered(c) || f.focused(id)) {
                GuideCodex.point(s);
            }
            if (drawn) {
                boolean hot = f.hovered(c) || f.focused(id);
                BookKit.card(f, c, hot ? t.accent() : 0);
                int tx = c.x() + 6;
                if (GuideModel.icon(f, s, null, c.x() + 6, c.y() + 6, 16)) {
                    tx += 20;
                }
                f.g.drawString(f.font(), TextCache.cut(f.font(), title.getString(), c.right() - 6 - tx, f.font()::width), tx, c.y() + 10, hot ? t.accent() : t.ink(), false);
                String n = GuideModel.counter(s);
                f.g.drawString(f.font(), n, c.right() - 6 - f.font().width(n), c.bottom() - 13, t.muted(), false);
            }
            f.target(id, c, List.of(title, GuideModel.counterNarration(s)), () -> GuideNav.openSection(s.id()));
            if (drawn && f.focused(id)) {
                KitDraw.focusRing(f.g, BookGuidePage.ring(c), t.focusColor());
            }
        }
        return y + (all.size() + 1) / 2 * (CARD_H + GAP);
    }

    /** The theme's detail: where the Guide is (on the landing page, its intro), Back (off on the landing page) and, on an entry, Previous and Next (off at the section's ends). */
    private static void detail(HubScreen.Frame f, GuideCodex.View v) {
        // Tensura's info pane on the landing page: the pointed section (its intro) and each lockable section's progress, what the others draw under their list
        GuideSections.Section pointed = v.landing() && tensura(f) && !v.searching() ? GuideCodex.pointed(v) : null;
        Component title = v.entry() != null ? GuideModel.title(v.entry()) : v.section() != null ? GuideModel.sectionTitle(v.section().id())
                : pointed != null ? GuideModel.sectionTitle(pointed.id()) : Component.translatable(KEY + "title");
        Detail.Builder d = Detail.of(title);
        if (pointed != null) {
            if (GuideModel.counted(pointed)) {
                d.subtitle(GuideModel.counterNarration(pointed)); // "2 of 9"; a bare count says nothing here
            }
            d.body(Component.translatable(pointed.introKey()));
            v.sections().stream().filter(GuideModel::counted).forEach(s -> d.row(GuideModel.sectionTitle(s.id()), null,
                    s.entries().stream().filter(GuideModel::unlocked).count(), s.entries().size()));
        } else if (v.landing()) {
            d.body(Component.translatable(KEY + "landing.intro")); // what the Grimoire and the plain Guide say on their landing page too
        }
        if (v.entry() != null) {
            Optional<GuideSections.Entry> prev = v.neighbour(-1);
            d.action("prev", Component.translatable(KEY + "prev"), false, prev.isPresent(), () -> prev.ifPresent(GuideCodex::step));
        }
        d.action("back", Component.translatable(KEY + "back"), false, !v.landing(), () -> GuideCodex.back(v));
        if (v.entry() != null) {
            Optional<GuideSections.Entry> next = v.neighbour(1);
            d.action("next", Component.translatable(KEY + "next"), true, next.isPresent(), () -> next.ifPresent(GuideCodex::step));
        }
        f.detail(d.build());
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
