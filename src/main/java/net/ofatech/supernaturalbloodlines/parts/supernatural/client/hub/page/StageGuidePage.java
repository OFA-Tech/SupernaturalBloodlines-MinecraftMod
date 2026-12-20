package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideChapters;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.theme.BloodMoonLayout;
import net.ofatech.supernaturalbloodlines.shared.hub.HubPage;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.Detail;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.LabelFit;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.KitDraw;

/**
 * The Guide for the Blood Moon and Tensura: a chapter list card (the first row says what you are) and a chapter card, with Previous and Next in the
 * theme's detail. The text is the same language-file chapters as the Grimoire's.
 */
public final class StageGuidePage implements HubPageView {
    private static final String KEY = PageKit.HUB + "guide.";
    private static final String BOOK = PageKit.HUB + "book.guide.";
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
        // the lists end above the floating bar of the Blood Moon (the cards do too); a theme whose detail is a pane at the side keeps nothing
        f.reserve(BookKit.MAIN, BloodMoonLayout.cardCut(f.region(BookKit.MAIN), f.layout().chrome().detail()));
        f.reserve(BookKit.SIDE, BloodMoonLayout.cardCut(f.region(BookKit.SIDE), f.layout().chrome().detail()));
        BookKit.moonHead(f, Component.translatable(KEY + "title"), Component.translatable(KEY + "subtitle"));
        Rect r = f.region(BookKit.MAIN);
        int y = f.begin(BookKit.MAIN);
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            boolean on = id.equals(chapter);
            Rect hit = new Rect(r.x(), y, r.w(), 15);
            boolean drawn = f.whole(y, 15) && y >= f.clipTop(); // a row half under the top edge is left to the scroll, like one at the foot
            if (drawn && on) {
                f.g.fill(hit.x(), hit.y(), hit.right(), hit.bottom(), (t.accent() & 0xFFFFFF) | 0x22000000);
                f.g.fill(hit.x(), hit.y(), hit.x() + 2, hit.bottom(), t.accent());
            }
            Component name = FactionGuideView.title(id);
            if (drawn) {
                f.g.drawString(f.font(), String.format("%02d", i + 1), r.x() + 6, y + 4, t.muted(), false);
                f.g.drawString(f.font(), net.ofatech.supernaturalbloodlines.shared.hub.kit.TextCache.cut(f.font(), name.getString(), r.w() - 34, f.font()::width), r.x() + 26, y + 4, on ? t.ink() : t.muted(), false);
                if (i > 0 && FactionGuideView.is(id) && !FactionGuideView.is(ids.get(i - 1))) {
                    f.g.fill(r.x(), y - 1, r.right(), y, t.muted());
                }
            }
            String target = "chapter:" + id;
            f.row(target, hit, name, drawn, f.font().width(name) <= r.w() - 34, () -> chapter = id);
            if (drawn && f.focused(target)) {
                KitDraw.focusRing(f.g, hit, t.focusColor());
            }
            y += 17;
        }
        f.end(y);

        Rect s = f.region(BookKit.SIDE);
        int at = ids.indexOf(chapter);
        f.shows(BookKit.SIDE, GuideLinks.shown(chapter));
        int sy = f.begin(BookKit.SIDE);
        sy = BookKit.caps(f, Component.translatable(BOOK + "chapter_of", at + 1, ids.size()), s.x(), sy, t.muted());
        sy = PageKit.title(f, FactionGuideView.title(chapter), s.x(), sy, s.w(), t.ink());
        t.drawRule(f.g, s.x(), sy + 2, s.w());
        if (FactionGuideView.is(chapter)) {
            sy = FactionGuideView.draw(f, chapter, s.x(), sy + 8, s.w());
        } else {
            sy = PageKit.wrapped(f, Component.translatable(GuideChapters.bodyKey(chapter)), s.x(), sy + 8, s.w(), t.ink());
            sy = GuideLinks.after(f, chapter, s, sy);
        }
        f.end(sy);

        String prev = at > 0 ? ids.get(at - 1) : null;
        String next = at < ids.size() - 1 ? ids.get(at + 1) : null;
        Detail.Builder d = Detail.of(FactionGuideView.title(chapter)).body(Component.translatable(BOOK + "updates"));
        d.action("prev", Component.translatable(BOOK + "previous"), false, prev != null, () -> chapter = prev);
        d.action("next", Component.translatable(BOOK + "next"), true, next != null, () -> chapter = next);
        f.detail(d.build());
    }
}
