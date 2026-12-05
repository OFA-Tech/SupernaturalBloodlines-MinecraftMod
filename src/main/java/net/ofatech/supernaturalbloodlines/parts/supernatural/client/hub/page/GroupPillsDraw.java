package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.GroupClient;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.LabelFit;

/** Draws the pill row of a group with several types, in whatever theme the page is in. Plain hub buttons: they send no command. */
final class GroupPillsDraw {
    private static final int GAP = 3;

    private GroupPillsDraw() {
    }

    /** @return the y under the row; {@code y} itself for a group of one type, so its page is as it was */
    static int render(HubScreen.Frame f, Rect r, int y) {
        GroupView raw = GroupLabels.rawView();
        List<GroupType> pills = GroupPills.pills(raw);
        if (pills.isEmpty()) {
            return y;
        }
        HubTheme t = f.theme();
        GroupType selected = GroupPills.selection(raw, GroupClient.selected());
        int h = PageKit.LINE + 4;
        List<Integer> wanted = new ArrayList<>();
        for (GroupType type : pills) {
            wanted.add(f.font().width(GroupLabels.noun(type)) + 10);
        }
        List<Integer> widths = GroupPills.widths(wanted, r.w(), GAP);
        int x = r.x();
        for (int i = 0; i < pills.size(); i++) {
            GroupType type = pills.get(i);
            Rect pr = new Rect(x, y + 2, widths.get(i), h);
            boolean on = type == selected;
            boolean dim = GroupPills.dimmed(raw, type);
            int fill = on ? (t.accent() & 0xFFFFFF) | 0x66000000 : (t.paper() & 0xFFFFFF) | 0x44000000;
            f.g.fill(pr.x(), pr.y(), pr.right(), pr.bottom(), fill);
            Component noun = GroupLabels.noun(type);
            String label = LabelFit.cut(noun.getString(), pr.w() - 6, f.font()::width);
            f.g.drawString(f.font(), label, pr.x() + (pr.w() - f.font().width(label)) / 2, pr.y() + 3, dim ? t.muted() : t.ink(), false);
            String id = "pill:" + type.id();
            f.target(id, pr, List.of(noun), () -> GroupClient.select(type));
            if (f.focused(id)) {
                t.drawFocus(f.g, pr);
            }
            x += pr.w() + GAP;
        }
        return y + h + 6;
    }

    /** The one plain line a viewer gets on the page of a type they do not fit. */
    static int unfitLine(HubScreen.Frame f, Rect r, int y) {
        GroupType type = GroupPills.selection(GroupLabels.rawView(), GroupClient.selected());
        return PageKit.wrapped(f, Component.translatable(PageKit.HUB + "group.not_fit." + type.id()), r.x(), y, r.w(), f.theme().muted());
    }
}