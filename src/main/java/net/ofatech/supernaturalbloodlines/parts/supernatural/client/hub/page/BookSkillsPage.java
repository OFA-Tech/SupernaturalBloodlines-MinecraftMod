package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap.EmbeddedMap;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;

/**
 * The books' Skills page (R527, R532). The skill map is drawn in the page itself: in the Grimoire the map is the right page, a dark plate let into the parchment, and the
 * left page holds the title, the tab row (Skill map, Slots, Mastery) and the chosen skill's details with the Unlock seal and the Full screen link; in the Blood Moon and
 * Tensura (the {@code moon} versions) the map fills the content area under the same tab row, and the details go to the theme's own info bar or pane
 * ({@code Frame.detail}). Every theme draws the tab row, so the two tabs that are not skills to buy (the action slots, the Rite of Mastery's choice) are always reachable.
 */
public final class BookSkillsPage implements HubPageView {
    private static final String KEY = PageKit.HUB + "skills.";
    private static final String BOOK = PageKit.HUB + "book.skills.";
    private final SkillsPage legacy;
    private final boolean moon;

    public BookSkillsPage() {
        this(false);
    }

    /** @param moon the Blood Moon's and Tensura's version: the map across the content area, the details in the theme's bar or pane */
    public BookSkillsPage(boolean moon) {
        this.moon = moon;
        this.legacy = new SkillsPage(moon);
    }

    /** True while another tab (the loadout slots, the mastery choice) is showing, which draws into the two list cards. */
    public boolean legacyActive() {
        return legacy.tab() != SkillsPage.Tab.MAP;
    }

    @Override
    public void render(HubScreen.Frame f) {
        if (legacy.tab() != SkillsPage.Tab.MAP && (legacy.tab() == SkillsPage.Tab.LOADOUT && !LoadoutTab.available() || legacy.tab() == SkillsPage.Tab.MASTERY && !MasteryTab.available())) {
            legacy.tab(SkillsPage.Tab.MAP);
        }
        if (legacy.tab() != SkillsPage.Tab.MAP) {
            legacy.render(f);
            return;
        }
        EmbeddedMap map = legacy.map();
        Component chapter = Component.empty();
        for (int i = 0; i < f.view.races().size(); i++) {
            chapter = ((net.minecraft.network.chat.MutableComponent) chapter).append(i == 0 ? Component.empty() : Component.literal(" \u00b7 ")).append(PageKit.race(f.view, f.view.races().get(i)));
        }
        if (moon) {
            BookKit.moonHead(f, Component.translatable(PageKit.HUB + "page.skills"), chapter);
            Rect full = f.region(BookKit.FULL);
            int y = legacy.tabs(f, full, full.y());
            map.draw(f.g, f.font(), new Rect(full.x(), y, full.w(), Math.max(0, full.bottom() - y)), f.mouseX, f.mouseY, f.theme().kit());
            f.detail(map.detail());
            return;
        }
        Rect r = f.region(BookKit.MAIN);
        int y = BookKit.head(f, BookKit.MAIN, Component.translatable(PageKit.HUB + "page.skills"), Component.translatable(BOOK + "chapter", chapter));
        y = legacy.tabs(f, r, y);
        y = SkillsPage.details(f, map, r, y);
        var info = map.info();
        if (info.isPresent() && info.get().status().state() != net.ofatech.supernaturalbloodlines.core.skillmap.NodeState.OWNED) {
            y = BookKit.button(f, "skillmap:unlock", info.get().unlockLabel(), true, info.get().unlockEnabled(), r.x(), y + 2, r.w(), List.of(info.get().unlockLabel()), map::unlock);
        }
        y = BookKit.button(f, "skillmap:full", Component.translatable(KEY + "full_screen"), false, true, r.x(), y + 2, r.w(), List.of(Component.translatable(KEY + "full_screen")), EmbeddedMap::openFullScreen);
        f.end(y);
        f.end(f.begin(BookKit.SIDE));
        map.draw(f.g, f.font(), f.region(BookKit.SIDE), f.mouseX, f.mouseY, f.theme().kit());
    }

    @Override
    public boolean keyPressed(int key, int modifiers) {
        return legacy.keyPressed(key, modifiers);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        return legacy.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        return legacy.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, double dx, double dy, int button) {
        return legacy.mouseDragged(mx, my, dx, dy, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dy) {
        return legacy.mouseScrolled(mx, my, dy);
    }
}
