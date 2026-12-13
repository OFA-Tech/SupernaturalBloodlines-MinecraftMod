package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.Arrays;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.SourceTag;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.KitDraw;
import net.ofatech.supernaturalbloodlines.shared.species.TensuraEvolution;

/** The TEN tab's Tensura evolution rows, read-only, in every theme: each next evolution with its progress bar, then its requirements; what was not read says so. */
final class TensuraRows {
    private static final String KEY = PageKit.HUB + "quests.";

    private TensuraRows() {
    }

    static int render(HubScreen.Frame f, List<TensuraEvolution> rows, int x, int y, int w) {
        HubTheme t = f.theme();
        y = BookKit.caps(f, Component.translatable(KEY + "tensura"), x, y + 2, t.muted());
        for (TensuraEvolution evo : rows) {
            int tw = KitDraw.sourceTag(f.g, f.font(), t, SourceTag.TEN, x, y + 1);
            Component label = evo.isMore() ? text(evo.targetName())
                    : Component.translatable(KEY + TensuraEvolution.labelKey(evo), text(evo.targetName()), percent(evo.progress()));
            y = PageKit.wrapped(f, label, x + tw + 4, y + 2, w - tw - 4, evo.readable() ? t.ink() : t.muted()) + 1;
            if (evo.readable()) {
                t.drawBar(f.g, new Rect(x + tw + 4, y, w - tw - 4, 5), evo.progress());
                y += 8;
            }
            for (TensuraEvolution.RequirementLine req : evo.requirements()) {
                Component line = TensuraEvolution.isMore(req.text()) ? text(req.text())
                        : Component.translatable(KEY + (req.readable() ? "tensura_req" : "tensura_req_unread"), text(req.text()), percent(req.progress()));
                y = PageKit.wrapped(f, line, x + tw + 4, y, w - tw - 4, t.muted()) + 1;
            }
            y += 4;
        }
        return y;
    }

    /** Tensura's own text with its raw numbers tidied, or one of our keys ({@code #key:arg}) translated. */
    static Component text(String s) {
        if (!s.startsWith(TensuraEvolution.KEY)) {
            return Component.literal(TensuraEvolution.prettyNumbers(s));
        }
        String[] parts = s.substring(TensuraEvolution.KEY.length()).split(":");
        return Component.translatable(KEY + "tensura." + parts[0], (Object[]) Arrays.copyOfRange(parts, 1, parts.length));
    }

    private static String percent(float p) {
        return Math.round(p * 100) + "%";
    }
}
