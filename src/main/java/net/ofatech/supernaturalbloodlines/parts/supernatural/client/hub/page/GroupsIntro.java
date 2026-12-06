package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;

/**
 * What the Group tab says to someone with no group and no pack by nature: what a group is, one line for each kind that exists in this install (a pack
 * only with Werewolves, the others with Vampirism) and that the server has switched on, a line on hybrid groups while multi-type is on, and which kinds
 * the viewer fits.
 */
final class GroupsIntro {
    private static final String KEY = PageKit.HUB + "groups.";

    private GroupsIntro() {
    }

    /** The kinds of group this install has and the server has switched on, in the order the page names them. */
    static List<GroupType> types(boolean vampirism, boolean werewolves, GroupView server) {
        List<GroupType> out = new ArrayList<>();
        if (werewolves) {
            out.add(GroupType.PACK);
        }
        if (vampirism) {
            out.add(GroupType.CLAN);
            out.add(GroupType.COVEN);
            out.add(GroupType.BROTHERHOOD);
        }
        out.removeIf(type -> !server.enabled(type));
        return out;
    }

    /** Of the {@code shown} kinds, those the viewer's own kinds fit. */
    static List<GroupType> fits(GroupView v, List<GroupType> shown) {
        return shown.stream().filter(v.types()::has).toList();
    }

    /** Draws the explanation from {@code y} and returns the y under it. */
    static int render(HubScreen.Frame f, Rect r, int y, GroupView raw) {
        List<GroupType> shown = types(ModList.get().isLoaded("vampirism"), ModList.get().isLoaded("werewolves"), raw);
        y = PageKit.wrapped(f, Component.translatable(KEY + "intro"), r.x(), y + 4, r.w(), f.theme().ink()) + 3;
        for (GroupType type : shown) {
            y = PageKit.wrapped(f, Component.translatable(KEY + "type." + type.id()), r.x() + 4, y, r.w() - 4, f.theme().muted()) + 2;
        }
        if (raw.multi()) {
            y = PageKit.wrapped(f, Component.translatable(KEY + "multi"), r.x(), y + 2, r.w(), f.theme().ink()) + 3;
        }
        List<GroupType> fit = fits(raw, shown);
        if (!fit.isEmpty()) {
            MutableComponent names = Component.empty();
            for (int i = 0; i < fit.size(); i++) {
                names.append(i == 0 ? GroupLabels.noun(fit.get(i)) : Component.literal(", ").append(GroupLabels.noun(fit.get(i))));
            }
            y = PageKit.wrapped(f, Component.translatable(KEY + "fit", names).withStyle(ChatFormatting.BOLD), r.x(), y + 2, r.w(), f.theme().accent()) + 3;
        }
        return y;
    }
}
