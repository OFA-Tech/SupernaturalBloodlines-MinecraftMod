package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideNav;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.HubLayout;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;

/**
 * The plain Guide (design doc §10.4): the left a {@code ›} list (the search field and the sections or the results, a section's entries, or the open
 * entry's section with it marked), the right the landing page's intro and personal rows, a section's intro, or the entry.
 */
public final class GuidePage implements HubPageView {
    private static final String KEY = GuideModel.KEY;

    @Override
    public void render(HubScreen.Frame f) {
        GuideCodex.View v = GuideCodex.prepare(f);
        HubTheme t = f.theme();
        String at = GuideNav.key();
        Rect r = f.region(HubLayout.MAIN);
        f.shows(HubLayout.MAIN, v.landing() ? "landing|" + GuideNav.query() : GuideCodex.listKey(v, v.section().id()));
        GuideCodex.filterChrome(f, v, HubLayout.MAIN, 0);
        int y = f.begin(HubLayout.MAIN);
        y = PageKit.title(f, Component.translatable(KEY + "title"), r.x(), y, r.w(), t.ink());
        y = PageKit.wrapped(f, Component.translatable(KEY + "subtitle"), r.x(), y, r.w(), t.muted());
        t.drawRule(f.g, r.x(), y + 2, r.w());
        y += 8;
        if (v.landing()) {
            GuideCodex.searchField(f, new Rect(r.x(), y, r.w(), PageWidgets.H));
            y += PageWidgets.H + 6;
            y = GuideCodex.rows(f, v.searching() ? GuideCodex.resultRows(v) : GuideCodex.sectionRows(v), r.x(), y, r.w(), GuideCodex.Style.PLAIN, false);
        } else {
            y = GuideCodex.crumbs(f, v, r.x(), y, r.w()) + 2;
            Component back = Component.translatable(KEY + "back");
            PageWidgets.button(f, "guide:back", new Rect(r.x(), y, Math.min(r.w(), PageWidgets.widthOf(f.font(), back)), PageWidgets.H), back, true, false, null, () -> GuideCodex.back(v));
            y += PageWidgets.H + 6;
            y = GuideCodex.rows(f, GuideCodex.entryRows(v), r.x(), y, r.w(), GuideCodex.Style.PLAIN, false);
        }
        f.end(y);

        Rect s = f.region(HubLayout.SIDE);
        f.shows(HubLayout.SIDE, at);
        int sy = f.begin(HubLayout.SIDE);
        if (v.landing()) {
            sy = PageKit.wrapped(f, Component.translatable(KEY + "landing.intro"), s.x(), sy, s.w(), t.ink()) + 6;
            sy = GuideCodex.rows(f, GuideCodex.personalRows(v), s.x(), sy, s.w(), GuideCodex.Style.PLAIN, false);
        } else if (v.entry() == null) {
            sy = PageKit.title(f, GuideModel.sectionTitle(v.section().id()), s.x(), sy, s.w(), t.accent());
            t.drawRule(f.g, s.x(), sy + 2, s.w());
            sy = GuideModel.intro(f, v.section(), s.x(), sy + 6, s.w(), false);
        } else {
            int star = GuideCodex.star(f, v, s.right() - 9, sy + 2);
            int ix = s.x();
            if (GuideModel.icon(f, v.section(), v.entry(), ix, sy, 16)) {
                ix += 20;
            }
            sy = PageKit.title(f, GuideModel.title(v.entry()), ix, sy, s.right() - ix - star - 4, t.accent());
            t.drawRule(f.g, s.x(), sy + 2, s.w());
            if (GuideModel.beast(v.entry()) != null) {
                sy = BestiaryView.head(f, v.entry(), s.x(), sy + 6, s.w()) - 6;
            }
            sy = GuideModel.drawBody(f, v.entry(), s.x(), sy + 6, s.w(), false);
            sy = stepButtons(f, v, s, sy + 6);
        }
        f.end(sy);
    }

    /** Previous and Next under the entry, each off at its end of the section (no wrap). Returns the y under them. */
    private static int stepButtons(HubScreen.Frame f, GuideCodex.View v, Rect s, int y) {
        int w = (s.w() - PageWidgets.GAP) / 2;
        var prev = v.neighbour(-1);
        var next = v.neighbour(1);
        PageWidgets.button(f, "guide:prev", new Rect(s.x(), y, w, PageWidgets.H), Component.translatable(KEY + "prev"), prev.isPresent(),
                false, null, () -> prev.ifPresent(GuideCodex::step));
        PageWidgets.button(f, "guide:next", new Rect(s.right() - w, y, w, PageWidgets.H), Component.translatable(KEY + "next"), next.isPresent(),
                false, null, () -> next.ifPresent(GuideCodex::step));
        return y + PageWidgets.H + 2;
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
