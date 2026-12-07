package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.Detail;

/**
 * The books' Skills page (R527). The skill map is where skills are bought, so this page opens it (as {@link SkillsPage} does, once per visit) and keeps the two tabs
 * that are not skills to buy (the action slots, the Rite of Mastery's choice) through the shared page. The Blood Moon draws the map's button in its floating bar.
 */
public final class BookSkillsPage implements HubPageView {
    private static final String KEY = PageKit.HUB + "skills.";
    private static final String BOOK = PageKit.HUB + "book.skills.";
    private final SkillsPage legacy = new SkillsPage();
    private final boolean moon;

    public BookSkillsPage() {
        this(false);
    }

    /** @param moon the Blood Moon's version: the button in the floating bar, no left page */
    public BookSkillsPage(boolean moon) {
        this.moon = moon;
    }

    /** True while another tab (the loadout slots, the mastery choice) is showing, which draws into the two list cards. */
    public boolean legacyActive() {
        return legacy.tab() != SkillsPage.Tab.MAP;
    }

    @Override
    public void render(HubScreen.Frame f) {
        if (legacy.tab() != SkillsPage.Tab.MAP) {
            legacy.render(f);
            return;
        }
        legacy.visit(); // opens the map once per visit; the page below is what stays behind it
        Component chapter = Component.empty();
        for (int i = 0; i < f.view.races().size(); i++) {
            chapter = ((net.minecraft.network.chat.MutableComponent) chapter).append(i == 0 ? Component.empty() : Component.literal(" \u00b7 ")).append(PageKit.race(f.view.races().get(i)));
        }
        if (moon) {
            BookKit.moonHead(f, Component.translatable(PageKit.HUB + "page.skills"), chapter);
            f.detail(Detail.of(Component.translatable(KEY + "open_map")).body(Component.translatable(KEY + "map_blurb"))
                    .action("map", Component.translatable(KEY + "open_map"), true, true, SkillsPage::openMap).build());
            return;
        }
        HubTheme t = f.theme();
        Rect r = f.region(BookKit.MAIN);
        int y = BookKit.head(f, BookKit.MAIN, Component.translatable(PageKit.HUB + "page.skills"), Component.translatable(BOOK + "chapter", chapter));
        y = tabs(f, r, y);
        y = PageKit.wrapped(f, Component.translatable(KEY + "map_blurb"), r.x(), y, r.w(), t.ink()) + 6;
        BookKit.seal(f, "skillmap:open", Component.translatable(KEY + "open_map"), true, r.x(), y, SkillsPage::openMap, List.of(Component.translatable(KEY + "open_map")));
        f.end(y + BookKit.SEAL + 4);
        f.end(f.begin(BookKit.SIDE));
    }

    private int tabs(HubScreen.Frame f, Rect s, int y) {
        List<SkillsPage.Tab> shown = legacy.shownTabs();
        if (shown.size() < 2) {
            return y;
        }
        List<String> labels = new ArrayList<>();
        for (SkillsPage.Tab tab : shown) {
            labels.add(Component.translatable(KEY + "tab." + tab.name().toLowerCase(Locale.ROOT)).getString());
        }
        return moon ? BookKit.pillRow(f, labels, 0, s.x(), y, s.w(), i -> legacy.tab(shown.get(i)))
                : BookKit.filterRow(f, labels, 0, s.x(), y, s.w(), i -> legacy.tab(shown.get(i)));
    }
}
