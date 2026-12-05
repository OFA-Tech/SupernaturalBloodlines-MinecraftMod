package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.ArrayList;
import java.util.List;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupView;

/** The pill row of a group with several types, as data: which pills, which is selected, which is dimmed, how wide. No fonts, no drawing. */
public final class GroupPills {
    private GroupPills() {
    }

    /** One pill per type, the main first; none for a viewer in no group or a group of one type (its page is as it always was). */
    public static List<GroupType> pills(GroupView raw) {
        return raw.hasGroup() && raw.types().multi() ? raw.types().ordered() : List.of();
    }

    /** The asked type while it is in the set, else the main. */
    public static GroupType selection(GroupView raw, GroupType requested) {
        return requested != null && raw.types().has(requested) ? requested : raw.type();
    }

    /** A pill for a type the viewer does not fit. */
    public static boolean dimmed(GroupView raw, GroupType type) {
        return !raw.fits(type);
    }

    /** The selected type is one the viewer does not fit: the page says so in a line and shows no perk numbers. */
    public static boolean unfit(GroupView raw, GroupType requested) {
        return !pills(raw).isEmpty() && dimmed(raw, selection(raw, requested));
    }

    /** The types the Group tab's tooltip lists: every type of a mixed group, nothing for a viewer in no group or a group of one type. */
    public static List<GroupType> tooltipTypes(GroupView raw) {
        return pills(raw);
    }

    /** Pill widths that fit {@code avail} with {@code gap} between them: as wanted, or all shrunk to an equal share. */
    public static List<Integer> widths(List<Integer> wanted, int avail, int gap) {
        int total = gap * Math.max(0, wanted.size() - 1);
        for (int w : wanted) {
            total += w;
        }
        List<Integer> out = new ArrayList<>(wanted);
        if (total <= avail || wanted.isEmpty()) {
            return out;
        }
        int each = Math.max(1, (avail - gap * (wanted.size() - 1)) / wanted.size());
        out.replaceAll(w -> Math.min(w, each));
        return out;
    }
}