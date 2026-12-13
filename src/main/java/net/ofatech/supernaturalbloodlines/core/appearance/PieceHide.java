package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;

/**
 * Which pieces of a race's look a player has chosen to hide (a tail, ears, horns, wings...). Cosmetic only, and only while the player is in a human-like form: the
 * true form always shows everything (owner pick). Pure.
 */
public final class PieceHide {
    /** The most pieces one player can hide; at least the whole catalogue. */
    public static final int MAX = 512;

    private PieceHide() {
    }

    /** Whether the hidden set applies to what is drawn in this form. */
    public static boolean applies(Form form) {
        return form == Form.HUMAN;
    }

    /** What a client may ask to hide: known piece names only, at most {@link #MAX}, in a fixed order. */
    public static Set<String> sanitize(Collection<String> names) {
        Set<String> out = new TreeSet<>();
        if (names == null) {
            return out;
        }
        for (String name : names) {
            if (name != null && PieceNames.ALL.contains(name) && out.size() < MAX) {
                out.add(name);
            }
        }
        return out;
    }

    /**
     * What a Human Form draws: the catches (pieces every human form keeps), plus, for a race whose true form is already a human body with pieces ({@code humanBodied}),
     * the true-form pieces the player chose to show (owner 2026-12-09). Hidden always wins. Nothing new shows unless chosen.
     */
    public static <T> List<T> humanFormPieces(List<T> truePieces, Function<T, String> name, Set<String> shown, Set<String> hidden, boolean humanBodied) {
        return truePieces.stream().filter(p -> {
            String n = name.apply(p);
            return !hidden.contains(n) && (PieceNames.CATCH.contains(n) || humanBodied && shown.contains(n));
        }).toList();
    }

    /** The pieces the Studio offers to toggle in Human Form: every true-form piece for a human-bodied race, else only the catches. */
    public static <T> List<T> offered(List<T> truePieces, Function<T, String> name, boolean humanBodied) {
        return humanBodied ? truePieces : truePieces.stream().filter(p -> PieceNames.CATCH.contains(name.apply(p))).toList();
    }

    /** The pieces left to draw: all of them in the true form, those not hidden in a human-like form. */
    public static <T> List<T> visible(List<T> pieces, Function<T, String> name, Set<String> hidden, Form form) {
        if (!applies(form) || hidden.isEmpty()) {
            return pieces;
        }
        return pieces.stream().filter(p -> !hidden.contains(name.apply(p))).toList();
    }
}
