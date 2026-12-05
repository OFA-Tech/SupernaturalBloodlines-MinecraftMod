package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.Map;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.HubLayout;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.OtherMods;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;

/**
 * The menus of other mods whose keys we hide (R355): a button for each one that is installed and works. The page is in the nav only while it has a button, so a
 * player without those mods never sees it. A button closes the hub and presses the hidden key on the next tick; the contextual actions are on the wheel.
 */
public final class OtherModsPage implements HubPageView {
    static final String KEY = PageKit.HUB + "other_mods.";
    private static final int BUTTON_W = 190;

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
        for (OtherMods.Button b : OtherMods.plan(OtherMods.installed(), Map.<String, String>of())) {
            Rect box = new Rect(r.x() + 4, y, Math.min(BUTTON_W, r.w() - 8), PageWidgets.H);
            Component tip = b.enabled() ? Component.translatable(b.entry().labelKey() + ".tip") : Component.translatable(b.why());
            PageWidgets.button(f, "stage:other_mods:" + b.entry().id(), box, Component.translatable(b.entry().labelKey()), b.enabled(), false, tip,
                    () -> OtherMods.open(b.entry().id()));
            y += PageWidgets.H + 3;
        }
        f.end(y + 2);
    }
}
