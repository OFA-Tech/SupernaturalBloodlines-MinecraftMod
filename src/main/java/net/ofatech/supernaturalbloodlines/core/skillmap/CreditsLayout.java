package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.List;

/**
 * How the credits strip is drawn: with the names of the kinds ("Vampire 3") only when every entry fits the width, otherwise as an icon and a number per kind
 * (the name is then in a tooltip). Never drops a kind: the result always has one width per input entry. Pure.
 */
public final class CreditsLayout {
    private CreditsLayout() {
    }

    public enum Mode { NAMES, COMPACT }

    /** @param widths the width of each entry in the chosen mode, in the input order */
    public record Result(Mode mode, List<Integer> widths) {
    }

    public static Result choose(int maxW, int gap, List<Integer> named, List<Integer> compact) {
        if (named.size() != compact.size()) {
            throw new IllegalArgumentException("one named and one compact width per kind");
        }
        long total = 0;
        for (int w : named) {
            total += w;
        }
        total += (long) gap * Math.max(0, named.size() - 1);
        return total <= maxW ? new Result(Mode.NAMES, List.copyOf(named)) : new Result(Mode.COMPACT, List.copyOf(compact));
    }
}
