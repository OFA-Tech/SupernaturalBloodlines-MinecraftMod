package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideChapters;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.HubLayout;
import net.ofatech.supernaturalbloodlines.shared.hub.HubPage;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;

/** The Guide: the chapters about what you are (your creature, your magic) and how the hub and the game around it work. Left the list, right the chapter. */
public final class GuidePage implements HubPageView {
    private static final String KEY = PageKit.HUB + "guide.";
    private String chapter;

    @Override
    public void render(HubScreen.Frame f) {
        HubPage.Context c = f.view.context();
        List<String> ids = FactionGuideView.withFactions(GuideChapters.forRaces(c.creature(), c.magic(), c.werewolves(), c.enchanted(), c.loadout(), net.ofatech.supernaturalbloodlines.core.EnabledParts.isEnabled("bosses")));
        chapter = GuideLinks.chapterOr(chapter);
        if (chapter == null || !ids.contains(chapter)) {
            chapter = ids.get(0);
        }
        HubTheme t = f.theme();
        Rect r = f.region(HubLayout.MAIN);
        int y = f.begin(HubLayout.MAIN);
        y = PageKit.title(f, Component.translatable(KEY + "title"), r.x(), y, r.w(), t.ink());
        y = PageKit.wrapped(f, Component.translatable(KEY + "subtitle"), r.x(), y, r.w(), t.muted());
        t.drawRule(f.g, r.x(), y + 2, r.w());
        y += 8;
        for (String id : ids) {
            Component name = FactionGuideView.title(id);
            boolean on = id.equals(chapter);
            Rect hit = new Rect(r.x(), y - 1, r.w(), PageKit.LINE + 1);
            boolean drawn = f.whole(y - 1, PageKit.LINE + 1) && y - 1 >= f.clipTop();
            if (drawn) {
                f.g.drawString(f.font(), on ? Component.literal("\u203a ").append(name) : name, r.x() + (on ? 0 : 6), y, on ? t.accent() : FactionGuideView.color(id, t.ink(), t), false);
            }
            String target = "chapter:" + id;
            f.row(target, hit, name, drawn, (on ? f.font().width(Component.literal("\u203a ").append(name)) : f.font().width(name) + 6) <= r.w(), () -> chapter = id);
            if (drawn && f.focused(target)) {
                t.drawFocus(f.g, hit);
            }
            y += PageKit.LINE + 2;
        }
        f.end(y);

        Rect s = f.region(HubLayout.SIDE);
        f.shows(HubLayout.SIDE, GuideLinks.shown(chapter));
        int sy = f.begin(HubLayout.SIDE);
        sy = PageKit.title(f, FactionGuideView.title(chapter), s.x(), sy, s.w(), t.accent());
        t.drawRule(f.g, s.x(), sy + 2, s.w());
        if (FactionGuideView.is(chapter)) {
            sy = FactionGuideView.draw(f, chapter, s.x(), sy + 6, s.w());
        } else {
            sy = PageKit.wrapped(f, Component.translatable(GuideChapters.bodyKey(chapter)), s.x(), sy + 6, s.w(), t.ink());
            sy = GuideLinks.after(f, chapter, s, sy);
        }
        f.end(sy);
    }
}
