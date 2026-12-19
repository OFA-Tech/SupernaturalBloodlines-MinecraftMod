package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;

/**
 * What a player's race offers in the gallery: the catalog pieces of a slot that appear anywhere in the race's evolution line (the family's look, its race overrides and
 * the "worn" pieces of every race in the line). A slot with none is locked, unless the player still has a piece chosen there (it stays until they pick None). Pure.
 */
public final class SlotOffer {
    private SlotOffer() {
    }

    /** The slots that have a tab: those with pieces in the catalog (Hair has none yet). Werewolves' human form has its own tabs on the Werewolves page. */
    public static List<Slot> tabs() {
        return Arrays.stream(Slot.values()).filter(s -> !s.wolf() && !SlotCatalog.pieces(s).isEmpty()).toList();
    }

    /** A tree entry {@code race|family}: the race id. */
    public static String raceOf(String entry) {
        int bar = entry.indexOf('|');
        return bar < 0 ? entry : entry.substring(0, bar);
    }

    /** A tree entry {@code race|family}: the family id (empty when none). */
    public static String familyOf(String entry) {
        int bar = entry.indexOf('|');
        return bar < 0 ? "" : entry.substring(bar + 1);
    }

    /**
     * Every catalog piece worn by any race of the tree (the entries {@code race|family}), once, in {@link PieceNames#ALL} order. {@code piecesOf} gives the pieces of
     * one race in its family; {@code extra} are pieces that count whatever the tree says (the family of the player's own race when the tree is not known).
     */
    public static List<String> treePieces(Collection<String> entries, java.util.function.BiFunction<String, String, List<String>> piecesOf, Collection<String> extra) {
        Set<String> named = new LinkedHashSet<>(extra);
        for (String entry : entries) {
            named.addAll(piecesOf.apply(raceOf(entry), familyOf(entry)));
            named.addAll(ShowLooks.pieces(raceOf(entry)));
        }
        return java.util.stream.Stream.concat(PieceNames.ALL.stream(), SlotCatalog.pieces(Slot.BODY).stream()).filter(named::contains).filter(p -> SlotCatalog.slotOf(p).isPresent()).toList();
    }

    /** The pieces a slot offers: the catalog's pieces of that slot that the line has, then any the player has chosen there that it has not, in catalog order. */
    public static List<String> variants(Slot slot, Collection<String> line, Collection<String> chosen) {
        if (slot == Slot.HAIR) {
            // the player's own hair can be recoloured whatever the race: every colour is offered, no race has one by default
            return SlotCatalog.pieces(slot);
        }
        List<String> out = new ArrayList<>();
        for (String piece : SlotCatalog.pieces(slot)) {
            if (line.contains(piece) || chosen.contains(piece)) {
                out.add(piece);
            }
        }
        return out;
    }

    /** Whether the slot can be opened: it offers a piece, or has a choice that draws something. */
    public static boolean open(Slot slot, Collection<String> line, Collection<String> chosen) {
        return !variants(slot, line, chosen).isEmpty();
    }

    /** The pieces a form's choices put in a slot (none for the race's own look or for "None"). */
    public static List<String> chosenIn(FormChoices choices, Slot slot) {
        return choices.of(slot).cleaned(slot).pieces().orElse(List.of());
    }

    /**
     * The slots whose choices are drawn: every slot with pieces in the catalog. A choice only gets made from what the tree offers (or is still there from before), and
     * a change of race clears it, so what is drawn never leaves the tree; the draw has no need to know the tree.
     */
    public static Set<Slot> drawn() {
        return Set.copyOf(tabs());
    }

    /**
     * What a true form drawn as a creature or a body of ours can really offer: the player's render is replaced, so no piece is drawn on it and only the Body slot (which swaps
     * the body) does anything. Every other slot would show tiles that change nothing, so it stays locked.
     */
    public static List<Slot> drawable(List<Slot> open, boolean bodyDrawn) {
        return bodyDrawn ? open.stream().filter(s -> s == Slot.BODY).toList() : open;
    }

    /** The slots of the gallery's tabs that are open, in the tabs' order. */
    public static List<Slot> openTabs(Collection<String> line, FormChoices choices) {
        return tabs().stream().filter(s -> open(s, line, chosenIn(choices, s))).toList();
    }
}
