package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.Contrast;
import net.ofatech.supernaturalbloodlines.shared.hub.HubLayout;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.OtherMods;
import net.ofatech.supernaturalbloodlines.shared.hub.OtherModsGrid;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.Shapes;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.TextCache;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.KitDraw;

/**
 * The menus of other mods (R355), as round badges in a grid, a group for each mod: the mod's letter on its colour (the look of the hub's old E, T and V
 * seals) with the menu's short name beside it, and its full name and tip in the tooltip. A badge is there only while its mod is installed and its opener
 * works; one whose mod cannot open the menu right now is greyed and says why. The page is in the nav only while it has a badge. A badge opens the mod's
 * screen itself (or asks the mod's server side for it); the contextual actions are on the wheel.
 */
public final class OtherModsPage implements HubPageView {
    static final String KEY = PageKit.HUB + "other_mods.";
    private static final int GROUP_GAP = 6;

    @Override
    public void render(HubScreen.Frame f) {
        HubTheme t = f.theme();
        Rect r = f.region(HubLayout.MAIN);
        int y = f.begin(HubLayout.MAIN);
        y = PageKit.title(f, Component.translatable(KEY + "title"), r.x(), y, r.w(), t.accent());
        t.drawRule(f.g, r.x(), y + 2, r.w());
        y += 6;
        y = PageKit.wrapped(f, Component.translatable(KEY + "note"), r.x(), y, r.w(), t.muted());
        y = PageKit.wrapped(f, Component.translatable(KEY + "wheel_note"), r.x(), y + 2, r.w(), t.muted()) + 4;
        for (var group : OtherMods.groups(OtherMods.buttons()).entrySet()) {
            Component mod = Component.translatableWithFallback(OtherMods.modKey(group.getKey()), group.getKey());
            if (f.whole(y, 10)) {
                f.g.drawString(f.font(), mod, r.x(), y, t.ink(), false);
            }
            y += 12;
            List<OtherMods.Button> badges = group.getValue();
            for (int i = 0; i < badges.size(); i++) {
                badge(f, t, OtherModsGrid.cell(r.x(), y, r.w(), i), group.getKey(), badges.get(i), mod);
            }
            y += OtherModsGrid.height(r.w(), badges.size()) + GROUP_GAP;
        }
        f.end(y + 2);
    }

    private static void badge(HubScreen.Frame f, HubTheme t, Rect cell, String mod, OtherMods.Button b, Component modName) {
        String id = "stage:other_mods:" + b.entry().id();
        OtherMods.Badge look = OtherMods.badge(mod);
        boolean hot = b.enabled() && (f.hovered(cell) || f.focused(id));
        Component full = Component.translatable(b.entry().labelKey());
        Component shortName = Component.translatable(b.entry().labelKey() + ".short");
        if (f.whole(cell.y(), cell.h())) {
            int ring = b.enabled() ? t.accent() : t.muted();
            int face = !b.enabled() ? t.muted() : hot ? lighten(look.color()) : look.color();
            int d = OtherModsGrid.BADGE;
            int by = cell.y() + (cell.h() - d) / 2;
            KitDraw.shape(f.g, Shapes.Shape.ROUND, cell.x(), by, d, ring);
            KitDraw.shape(f.g, Shapes.Shape.ROUND, cell.x() + 2, by + 2, d - 4, face);
            String letter = look.letter();
            f.g.drawString(f.font(), letter, cell.x() + (d - f.font().width(letter)) / 2 + 1, by + (d - 8) / 2 + 1, Contrast.bestText(face), false);
            String name = TextCache.cut(f.font(), shortName.getString(), cell.w() - d - 6, f.font()::width);
            f.g.drawString(f.font(), name, cell.x() + d + 4, cell.y() + (cell.h() - 8) / 2, b.enabled() ? t.ink() : t.muted(), false);
        }
        List<Component> tip = new ArrayList<>();
        tip.add(modName.copy().append(": ").append(full));
        tip.add(b.enabled() ? Component.translatable(b.entry().labelKey() + ".tip") : Component.translatable(b.why()));
        f.target(id, cell, tip, b.enabled() ? () -> OtherMods.open(b.entry().id()) : null);
        if (f.whole(cell.y(), cell.h()) && f.focused(id)) {
            KitDraw.focusRing(f.g, cell, t.focusColor());
        }
    }

    private static int lighten(int argb) {
        int r = Math.min(255, ((argb >> 16) & 0xFF) + 28);
        int g = Math.min(255, ((argb >> 8) & 0xFF) + 28);
        int b = Math.min(255, (argb & 0xFF) + 28);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
