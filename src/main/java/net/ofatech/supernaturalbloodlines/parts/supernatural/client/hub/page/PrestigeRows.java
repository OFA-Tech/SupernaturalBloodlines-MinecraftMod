package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.LabelFit;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.NumberText;
import net.ofatech.supernaturalbloodlines.shared.species.PrestigeQuests;

/**
 * Slime Throne Extras' prestige quests on the Quests page of every theme (under All and TEN), read-only: each of stextras' tabs under its own heading, one row per
 * quest with its count and bar, then a link to stextras' own Prestige screen. Nothing is drawn without stextras.
 */
final class PrestigeRows {
    private static final String KEY = PageKit.HUB + "quests.";
    private static final String PRESTIGE_SCREEN = "org.crypticdev.stextras.client.screen.STPrestigeScreens";
    /** How often the page asks stextras to resend the quests while it is shown, as stextras' own screen does when it opens. */
    private static final long REFRESH_MS = 10_000;
    private static long lastRefresh;

    private PrestigeRows() {
    }

    /** True when there is a section to draw (stextras is loaded and readable). */
    static boolean shown() {
        return PrestigeQuests.available();
    }

    static int render(HubScreen.Frame f, int x, int y, int w) {
        if (!shown()) {
            return y;
        }
        long now = System.currentTimeMillis();
        if (now - lastRefresh > REFRESH_MS) {
            lastRefresh = now;
            PrestigeQuests.requestRefresh();
        }
        HubTheme t = f.theme();
        y = BookKit.caps(f, Component.translatable(KEY + "prestige"), x, y + 2, w, t.muted());
        List<PrestigeQuests.Row> rows = PrestigeQuests.read();
        if (rows.isEmpty()) {
            y = PageKit.wrapped(f, Component.translatable(KEY + "prestige_none"), x, y, w, t.muted()) + 2;
        }
        PrestigeQuests.Category heading = null;
        for (PrestigeQuests.Row row : rows) {
            if (row.category() != heading) {
                heading = row.category();
                y = PageKit.wrapped(f, Component.translatable(heading.key()), x, y + 1, w, t.accent()) + 1;
            }
            String count = Component.translatable(KEY + "prestige_count", NumberText.grouped(row.progress()), NumberText.grouped(row.amount())).getString();
            int cw = f.font().width(count);
            int ix = x + 4;
            int iw = w - 4;
            if (f.whole(y, 15)) {
                String title = LabelFit.cut(row.title().getString(), iw - cw - 8, f.font()::width);
                f.g.drawString(f.font(), title, ix, y, row.done() ? t.good() : t.ink(), false);
                f.g.drawString(f.font(), count, ix + iw - cw, y, row.done() ? t.good() : t.muted(), false);
                t.drawBar(f.g, new Rect(ix, y + 10, iw, 4), row.progress() / (float) row.amount());
            }
            y += 18;
        }
        Component open = Component.translatable(KEY + "prestige_open");
        BookKit.link(f, "link:prestige", open, x, y + 1, List.of(open), ForeignScreens.opener(PrestigeQuests.MOD, PRESTIGE_SCREEN));
        return y + 16;
    }
}
