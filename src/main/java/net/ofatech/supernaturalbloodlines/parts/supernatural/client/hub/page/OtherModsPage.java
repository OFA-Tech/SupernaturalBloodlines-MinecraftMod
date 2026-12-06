package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.HubLayout;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.OtherMods;
import net.ofatech.supernaturalbloodlines.shared.hub.OtherModsGrid;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.Icons;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.Shapes;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.TextCache;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.KitDraw;

/**
 * The menus of other mods (R355). The left page says what this is and which menus there are; the right page holds the badges, one tile for each menu (its
 * colour icon over its short name and its mod's name), with the full name and tip in the tooltip. A badge is there only while its mod is installed and
 * its opener works; one whose mod cannot open the menu right now is greyed and says why. The page is in the nav only while it has a badge. A badge opens the
 * mod's screen itself (or asks the mod's server side for it); the contextual actions are on the wheel.
 */
public final class OtherModsPage implements HubPageView {
    static final String KEY = PageKit.HUB + "other_mods.";
    private static final float DIM = 0.45f;

    @Override
    public void render(HubScreen.Frame f) {
        List<OtherMods.Button> buttons = OtherMods.groups(OtherMods.buttons()).values().stream().flatMap(List::stream).toList();
        describe(f, buttons);
        badges(f, buttons);
    }

    private static void describe(HubScreen.Frame f, List<OtherMods.Button> buttons) {
        HubTheme t = f.theme();
        Rect r = f.region(HubLayout.MAIN);
        int y = f.begin(HubLayout.MAIN);
        y = PageKit.title(f, Component.translatable(KEY + "title"), r.x(), y, r.w(), t.accent());
        t.drawRule(f.g, r.x(), y + 2, r.w());
        y += 6;
        y = PageKit.wrapped(f, Component.translatable(KEY + "note"), r.x(), y, r.w(), t.muted());
        y = PageKit.wrapped(f, Component.translatable(KEY + "legend"), r.x(), y + 3, r.w(), t.muted());
        y = PageKit.wrapped(f, Component.translatable(KEY + "wheel_note"), r.x(), y + 3, r.w(), t.muted()) + 5;
        for (var group : OtherMods.groups(buttons).entrySet()) {
            Component mod = Component.translatableWithFallback(OtherMods.modKey(group.getKey()), group.getKey());
            if (f.whole(y, 10)) {
                f.g.drawString(f.font(), mod, r.x(), y, t.ink(), false);
            }
            String menus = group.getValue().stream().map(b -> Component.translatable(b.entry().labelKey() + ".short").getString()).collect(Collectors.joining(", "));
            y = PageKit.wrapped(f, Component.literal(menus), r.x() + 4, y + 11, r.w() - 4, t.muted()) + 3;
        }
        f.end(y + 2);
    }

    private static void badges(HubScreen.Frame f, List<OtherMods.Button> buttons) {
        HubTheme t = f.theme();
        Rect r = f.region(HubLayout.SIDE);
        int y = f.begin(HubLayout.SIDE);
        for (int i = 0; i < buttons.size(); i++) {
            badge(f, t, OtherModsGrid.cell(r.x(), y, r.w(), i), buttons.get(i));
        }
        f.end(y + OtherModsGrid.height(r.w(), buttons.size()) + 2);
    }

    private static void badge(HubScreen.Frame f, HubTheme t, Rect cell, OtherMods.Button b) {
        String id = "stage:other_mods:" + b.entry().id();
        boolean hot = b.enabled() && (f.hovered(cell) || f.focused(id));
        Component mod = Component.translatableWithFallback(OtherMods.modKey(b.entry().mod()), b.entry().mod());
        Component full = Component.translatable(b.entry().labelKey());
        Component shortName = Component.translatable(b.entry().labelKey() + ".short");
        if (f.whole(cell.y(), cell.h())) {
            Rect icon = OtherModsGrid.icon(cell);
            int ring = !b.enabled() ? t.muted() : hot ? t.focusColor() : t.accent();
            KitDraw.shape(f.g, Shapes.Shape.ROUND, icon.x() - 2, icon.y() - 2, OtherModsGrid.PLATE, ring);
            drawIcon(f, b, icon, t);
            int ink = b.enabled() ? t.ink() : t.muted();
            line(f, shortName.getString(), cell, icon.bottom() + 5, ink);
            line(f, mod.getString(), cell, icon.bottom() + 15, t.muted());
        }
        List<Component> tip = new ArrayList<>();
        tip.add(mod.copy().append(": ").append(full));
        tip.add(b.enabled() ? Component.translatable(b.entry().labelKey() + ".tip") : Component.translatable(b.why()));
        f.target(id, cell, tip, b.enabled() ? () -> OtherMods.open(b.entry().id()) : null);
        if (f.whole(cell.y(), cell.h()) && f.focused(id)) {
            KitDraw.focusRing(f.g, cell, t.focusColor());
        }
    }

    private static void line(HubScreen.Frame f, String text, Rect cell, int y, int color) {
        String cut = TextCache.cut(f.font(), text, cell.w(), f.font()::width);
        f.g.drawString(f.font(), cut, cell.x() + (cell.w() - f.font().width(cut)) / 2, y, color, false);
    }

    /** The colour badge, greyed while it cannot open; an entry with no art of ours gets the kit's puzzle piece. */
    private static void drawIcon(HubScreen.Frame f, OtherMods.Button b, Rect icon, HubTheme t) {
        String path = OtherMods.iconPath(b.entry().id());
        if (path == null) {
            KitDraw.icon(f.g, Icons.PUZZLE, icon.x() + 4, icon.y() + 4, 16, b.enabled() ? t.ink() : t.muted());
            return;
        }
        if (!b.enabled()) {
            f.g.setColor(DIM, DIM, DIM, 1f);
        }
        f.g.blit(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, path), icon.x(), icon.y(), 0, 0, OtherModsGrid.ICON, OtherModsGrid.ICON,
                OtherModsGrid.ICON, OtherModsGrid.ICON);
        f.g.setColor(1f, 1f, 1f, 1f);
    }
}
