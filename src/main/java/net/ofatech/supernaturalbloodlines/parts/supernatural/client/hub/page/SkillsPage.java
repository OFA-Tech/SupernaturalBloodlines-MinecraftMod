package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap.EmbeddedMap;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap.NodeInfo;
import net.ofatech.supernaturalbloodlines.shared.hub.HubLayout;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.LabelFit;

/**
 * Skills (R527, R532): the skill map is where every skill is bought (ours, Vampirism's, Werewolves'), and it lives in this page: the map in the right region, the
 * chosen skill's details on the left, with a "Full screen" link for the standalone map. Next to it, in a tab row that every theme draws, the two tabs that are not
 * skills to buy: the action slots and the Rite of Mastery's choice. This is the shared view; the books ({@link BookSkillsPage}) lay the same parts out their own way.
 */
public final class SkillsPage implements HubPageView {
    private static final String KEY = PageKit.HUB + "skills.";

    enum Tab { MAP, LOADOUT, MASTERY }

    private final LoadoutTab loadout = new LoadoutTab();
    private final MasteryTab mastery = new MasteryTab();
    private final EmbeddedMap map = new EmbeddedMap();
    private final boolean pills;
    private Tab tab = Tab.MAP;

    public SkillsPage() {
        this(false);
    }

    /** @param pills draw the tab row as pills (the Blood Moon's and Tensura's look) instead of underlined words */
    SkillsPage(boolean pills) {
        this.pills = pills;
    }

    Tab tab() {
        return tab;
    }

    void tab(Tab next) {
        tab = next;
        loadout.reset();
    }

    EmbeddedMap map() {
        return map;
    }

    @Override
    public void render(HubScreen.Frame f) {
        if (tab == Tab.LOADOUT && !LoadoutTab.available() || tab == Tab.MASTERY && !MasteryTab.available()) {
            tab = Tab.MAP;
        }
        Rect r = f.region(HubLayout.MAIN);
        f.shows(HubLayout.MAIN, tab); // another tab starts at its top
        int y = f.begin(HubLayout.MAIN);
        y = tabs(f, r, y);
        switch (tab) {
            case MAP -> mapTab(f, r, y);
            case LOADOUT -> loadout.render(f, r, y);
            case MASTERY -> mastery.render(f, r, y);
        }
    }

    List<Tab> shownTabs() {
        List<Tab> shown = new ArrayList<>(List.of(Tab.MAP));
        if (LoadoutTab.available()) {
            shown.add(Tab.LOADOUT);
        }
        if (MasteryTab.available()) {
            shown.add(Tab.MASTERY);
        }
        return shown;
    }

    /** The tab row: Skill map, Slots, Mastery (the last two only when they exist). Every theme's Skills page draws it, on the map and on the other tabs alike. */
    int tabs(HubScreen.Frame f, Rect r, int y) {
        List<Tab> shown = shownTabs();
        if (pills) {
            List<String> labels = new ArrayList<>();
            for (Tab t : shown) {
                labels.add(Component.translatable(KEY + "tab." + t.name().toLowerCase(Locale.ROOT)).getString());
            }
            return BookKit.pillRow(f, labels, Math.max(0, shown.indexOf(tab)), r.x(), y, r.w(), i -> tab(shown.get(i)));
        }
        int x = r.x();
        for (Tab t : shown) {
            Component full = Component.translatable(KEY + "tab." + t.name().toLowerCase(Locale.ROOT));
            int room = r.right() - x;
            if (room < 12) {
                break;
            }
            Component label = Component.literal(LabelFit.cut(full.getString(), room, f.font()::width));
            int w = f.font().width(label);
            Rect hit = new Rect(x - 1, y - 1, w + 2, 11);
            int color = t == tab ? f.theme().accent() : f.theme().muted();
            f.g.drawString(f.font(), label, x, y, color, false);
            if (t == tab) {
                f.g.fill(x, y + 9, x + w, y + 10, color);
            }
            String id = "skilltab:" + t.name();
            f.target(id, hit, List.of(full), () -> tab(t));
            if (f.focused(id)) {
                f.theme().drawFocus(f.g, hit);
            }
            x += w + 8;
        }
        f.theme().drawRule(f.g, r.x(), y + 13, r.w());
        return y + 17;
    }

    /** The map tab: the chosen skill's details and its buttons on the left, the map on the right. */
    private void mapTab(HubScreen.Frame f, Rect r, int y) {
        y = details(f, map, r, y);
        var info = map.info();
        if (info.isPresent() && info.get().status().state() != net.ofatech.supernaturalbloodlines.core.skillmap.NodeState.OWNED) {
            y = BookKit.button(f, "skillmap:unlock", info.get().unlockLabel(), true, info.get().unlockEnabled(), r.x(), y + 2, r.w(), List.of(info.get().unlockLabel()), map::unlock);
        }
        y = BookKit.button(f, "skillmap:full", Component.translatable(KEY + "full_screen"), false, true, r.x(), y + 2, r.w(), List.of(Component.translatable(KEY + "full_screen")), EmbeddedMap::openFullScreen);
        f.end(y);
        f.end(f.begin(HubLayout.SIDE));
        map.draw(f.g, f.font(), f.region(HubLayout.SIDE), f.mouseX, f.mouseY, f.theme().kit());
    }

    /**
     * The chosen skill's text in the theme's colours: name, state, kind and source, description, what it needs, what it costs and what the player has, and the notes.
     * With none chosen, a line saying what to do. Returns the y under it. Shared by the Grimoire's left page and the shared view.
     */
    static int details(HubScreen.Frame f, EmbeddedMap map, Rect r, int y) {
        HubTheme t = f.theme();
        var opt = map.info();
        if (opt.isEmpty()) {
            return PageKit.wrapped(f, Component.translatable(KEY + "map_pick"), r.x(), y, r.w(), t.muted()) + 4;
        }
        NodeInfo i = opt.get();
        y = PageKit.wrapped(f, Component.literal(i.node().title()).withStyle(net.minecraft.ChatFormatting.BOLD), r.x(), y, r.w(), t.ink());
        int stateColor = switch (i.stateRole()) {
            case NodeInfo.GOOD -> t.good();
            case NodeInfo.ACCENT -> t.accent();
            default -> t.muted();
        };
        y = PageKit.wrapped(f, i.state(), r.x(), y, r.w(), stateColor);
        y = PageKit.wrapped(f, i.kindLine(), r.x(), y, r.w(), t.muted()) + 3;
        y = PageKit.wrapped(f, i.description().isEmpty() ? Component.translatable("supernaturalbloodlines.skillmap.panel.no_description") : Component.literal(i.description()), r.x(), y, r.w(),
                t.ink()) + 3;
        if (i.cost() != null) {
            y = PageKit.wrapped(f, i.cost(), r.x(), y, r.w(), i.affordable() ? t.good() : t.accent()) + 2;
        }
        for (Component c : i.needs()) {
            y = PageKit.wrapped(f, c, r.x(), y, r.w(), t.muted());
        }
        for (Component c : i.notes()) {
            y = PageKit.wrapped(f, c, r.x(), y, r.w(), t.muted());
        }
        return y + 4;
    }

    @Override
    public boolean keyPressed(int key, int modifiers) {
        return tab == Tab.MAP && modifiers == 0 && map.keyPressed(key);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        return tab == Tab.MAP && map.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        return tab == Tab.MAP && map.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, double dx, double dy, int button) {
        return tab == Tab.MAP && map.mouseDragged(mx, my, dx, dy, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dy) {
        return tab == Tab.MAP && map.mouseScrolled(mx, my, dy);
    }

    /** A wax stamp with its word under it, centred on the page; the server checks what it sends. Returns the y under it. */
    static int stamp(HubScreen.Frame f, Rect r, int y, String id, Component word, Runnable action) {
        Rect s = new Rect(r.x() + (r.w() - HubTheme.STAMP) / 2, y + 6, HubTheme.STAMP, HubTheme.STAMP);
        f.theme().drawStamp(f.g, s.x(), s.y(), f.hovered(s) || f.focused(id));
        f.target(id, s, List.of(word), action);
        if (f.focused(id)) {
            f.theme().drawFocus(f.g, s);
        }
        return PageKit.centered(f, word, r, s.bottom() + 3, f.theme().accent());
    }
}
