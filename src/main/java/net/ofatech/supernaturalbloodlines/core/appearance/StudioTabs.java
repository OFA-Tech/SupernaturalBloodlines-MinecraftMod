package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Which tabs the Appearance Studio shows a player: one per form they own, and only for a mod or part that is there. Pure; the screen draws what this says.
 */
public final class StudioTabs {
    public enum Kind { HUMAN, TRUE, WEREWOLF, MIMICRY, VAMPIRE, FACE }

    /** The Werewolves forms a tab can be for, in the order they are shown (the names of {@code WerewolfForm}). */
    public static final List<String> WOLF_FORMS = List.of("HUMAN", "BEAST", "BEAST4L", "SURVIVALIST");

    /** @param arg the Werewolves form name for a WEREWOLF tab, empty for the others */
    public record Tab(Kind kind, String arg) {
    }

    /** What the player has: race forms, the Werewolves forms they can take, a Mimicry form or more, a vampire type. */
    public record Owned(boolean raceForms, Set<String> wolfForms, boolean mimicry, boolean vampire) {
    }

    /** Which sections are there at all: the raceForms part (the form tabs and the Face fit), the mimicry part, Vampirism, Werewolves. */
    public record Gates(boolean raceForms, boolean mimicry, boolean vampirism, boolean werewolves) {
    }

    private StudioTabs() {
    }

    public static List<Tab> of(Owned o, Gates g) {
        List<Tab> out = new ArrayList<>();
        if (g.raceForms() && o.raceForms()) {
            out.add(new Tab(Kind.HUMAN, ""));
            out.add(new Tab(Kind.TRUE, ""));
        }
        if (g.werewolves()) {
            for (String form : WOLF_FORMS) {
                if (o.wolfForms().contains(form)) {
                    out.add(new Tab(Kind.WEREWOLF, form));
                }
            }
        }
        if (g.mimicry() && o.mimicry()) {
            out.add(new Tab(Kind.MIMICRY, ""));
        }
        if (g.vampirism() && o.vampire()) {
            out.add(new Tab(Kind.VAMPIRE, ""));
        }
        if (g.raceForms()) {
            // everyone has a face: the Face fit (and the saved looks under the tabs) is there for a plain human too
            out.add(new Tab(Kind.FACE, ""));
        }
        return out;
    }

    /**
     * A race with no forms of its own that still wears pieces somewhere in its tree gets one Human tab (its one body), so the gallery can reach them; with forms, or
     * with nothing to wear, the tabs are left as they are.
     */
    public static List<Tab> withHumanIfFormless(List<Tab> tabs, boolean hasForms, boolean treeHasPieces) {
        if (hasForms || !treeHasPieces || tabs.stream().anyMatch(t -> t.kind() == Kind.HUMAN)) {
            return tabs;
        }
        List<Tab> out = new ArrayList<>(tabs);
        out.add(0, new Tab(Kind.HUMAN, ""));
        return out;
    }

    /**
     * Whether the Werewolves group hides its Human wolf form: the player's race has forms, the way to its human form is a rite, a skill or a body (or a slower rite), and
     * that form is not open. The client's view of the same rule the server enforces ({@code WolfHumanGate}); a human-like race has no forms here and is never hidden.
     */
    public static boolean wolfHumanLocked(boolean hasForms, boolean humanAvailable, String route, String slow) {
        boolean way = !slow.isEmpty() || route.startsWith("rite:") || route.startsWith("skill:") || route.equals("possession");
        return hasForms && way && !humanAvailable;
    }

    /** The Profile offers the studio button to a player with at least one tab. */
    public static boolean hasStudio(Owned o, Gates g) {
        return !of(o, g).isEmpty();
    }
}
