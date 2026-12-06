package net.ofatech.supernaturalbloodlines.core.hud;

import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * The execution modes of a multi-mode Tensura skill (Predator: Predation, Analysis, Stomach, Mimicry, Isolation) and the one a slot is on now, as the player reads
 * them while the mode key is held. The names are Tensura's own ({@code TensuraSkill.getModeName}); which mode comes next is Tensura's too ({@code nextMode} is
 * overridden per skill), so nothing here steps. Pure.
 */
public record ModeList(List<String> names, int current) {
    private static final String SEP = " \u00b7 ";

    public ModeList {
        names = List.copyOf(names);
    }

    /** @return null for a skill with fewer than two modes (nothing to show); a mode outside the list is clamped */
    @Nullable
    public static ModeList of(List<String> names, int current) {
        if (names.size() < 2) {
            return null;
        }
        return new ModeList(names, Math.max(0, Math.min(current, names.size() - 1)));
    }

    public int count() {
        return names.size();
    }

    public String currentName() {
        return names.get(current);
    }

    /** "2/5 Analysis": for the label beside the slot, where there is a line's room. */
    public String compact() {
        return (current + 1) + "/" + count() + " " + currentName();
    }

    /** "Predation . [Analysis] . Stomach": every mode, the current one in brackets, for the column's panel. */
    public String full() {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) {
                out.append(SEP);
            }
            out.append(i == current ? "[" + names.get(i) + "]" : names.get(i));
        }
        return out.toString();
    }
}
