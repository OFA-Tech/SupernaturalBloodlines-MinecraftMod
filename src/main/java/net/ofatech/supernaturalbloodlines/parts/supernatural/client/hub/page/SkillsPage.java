package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap.SkillMapScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.HubLayout;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.LabelFit;

/**
 * Skills (R527): the skill map is where every skill is bought now (ours, Vampirism's, Werewolves'), so this page opens it, once per visit; what is left here are the
 * two tabs that are not skills to buy: the action slots and the Rite of Mastery's choice. The map's Esc brings the player back to this page without opening the map again.
 */
public final class SkillsPage implements HubPageView {
    private static final String KEY = PageKit.HUB + "skills.";
    private static final long FRESH_NANOS = 300_000_000L;

    enum Tab { MAP, LOADOUT, MASTERY }

    private final LoadoutTab loadout = new LoadoutTab();
    private final MasteryTab mastery = new MasteryTab();
    private Tab tab = Tab.MAP;
    private long lastRender;

    /** Set when the skill map is closed: the page it returns to must not open it again at once. */
    private static volatile boolean mapJustClosed;

    public static void mapClosed() {
        mapJustClosed = true;
    }

    Tab tab() {
        return tab;
    }

    void tab(Tab next) {
        tab = next;
        loadout.reset();
    }

    /** True when entering the page afresh (it was not drawn a moment ago) and the map did not just close: then the map opens. */
    private boolean shouldOpenMap() {
        long now = System.nanoTime();
        boolean fresh = now - lastRender > FRESH_NANOS;
        lastRender = now;
        if (!fresh) {
            return false;
        }
        boolean closed = mapJustClosed;
        mapJustClosed = false;
        return !closed;
    }

    /** The books draw the page themselves: they only ask it to open the map when the visit is fresh. */
    void visit() {
        if (shouldOpenMap()) {
            openMap();
        }
    }

    static void openMap() {
        Minecraft mc = Minecraft.getInstance();
        if (SkillMapScreen.available()) {
            Screen parent = mc.screen;
            mc.tell(() -> mc.setScreen(new SkillMapScreen(parent, null)));
        }
    }

    @Override
    public void render(HubScreen.Frame f) {
        if (tab == Tab.LOADOUT && !LoadoutTab.available() || tab == Tab.MASTERY && !MasteryTab.available()) {
            tab = Tab.MAP;
        }
        if (tab == Tab.MAP) {
            visit();
        } else {
            lastRender = System.nanoTime();
        }
        Rect r = f.region(HubLayout.MAIN);
        int y = f.begin(HubLayout.MAIN);
        y = tabs(f, r, y);
        switch (tab) {
            case MAP -> map(f, r, y);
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

    private int tabs(HubScreen.Frame f, Rect r, int y) {
        int x = r.x();
        for (Tab t : shownTabs()) {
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

    private void map(HubScreen.Frame f, Rect r, int y) {
        y = PageKit.wrapped(f, Component.translatable(KEY + "map_blurb"), r.x(), y, r.w(), f.theme().ink());
        y = stamp(f, r, y, "skillmap:open", Component.translatable(KEY + "open_map"), SkillsPage::openMap);
        f.end(y);
        f.end(f.begin(HubLayout.SIDE));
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
