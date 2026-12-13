package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;

/** When a change of race wipes the gallery's choices, and what survives a wipe. Pure. */
public final class RaceChange {
    private RaceChange() {
    }

    /**
     * A player who had a race and now has another one outside its whole evolution tree ({@code treeOfBefore}: every branch to the end and the races merged into them)
     * starts again from the new race; an evolution inside the tree keeps everything. A first race (nothing before it) has nothing to wipe.
     */
    public static boolean wipes(String before, String after, Collection<String> treeOfBefore) {
        return before != null && after != null && !before.equals(after) && !treeOfBefore.contains(after);
    }

    /**
     * What a wipe keeps: every slot choice whose pieces the new tree still offers ({@code offered}, the pieces the slot offer works out for the new race's whole tree;
     * any Hair colour always is). A choice of no piece (the race's own look, None) goes back to the new race's own.
     */
    public static LookChoices kept(LookChoices now, Collection<String> offered) {
        Map<Form, FormChoices> out = new HashMap<>();
        now.forms().forEach((form, choices) -> {
            Map<Slot, SlotChoice> slots = new HashMap<>();
            choices.slots().forEach((slot, choice) -> {
                List<String> pieces = choice.pieces().orElse(List.of());
                if (!pieces.isEmpty() && SlotOffer.variants(slot, offered, List.of()).containsAll(pieces)) {
                    slots.put(slot, choice);
                }
            });
            if (!slots.isEmpty()) {
                out.put(form, new FormChoices(slots));
            }
        });
        return new LookChoices(out);
    }

    /** The hidden or shown pieces a wipe keeps: those the new tree still offers. */
    public static HiddenPieces kept(HiddenPieces now, Collection<String> offered) {
        Set<String> names = now.names().stream().filter(offered::contains).collect(Collectors.toUnmodifiableSet());
        return names.size() == now.names().size() ? now : new HiddenPieces(names);
    }

    /** {@code base} (the new race's defaults) with every kept choice laid over it, slot by slot. */
    public static LookChoices over(LookChoices base, LookChoices kept) {
        LookChoices out = base;
        for (var form : kept.forms().entrySet()) {
            for (var slot : form.getValue().slots().entrySet()) {
                out = out.with(form.getKey(), slot.getKey(), slot.getValue());
            }
        }
        return out;
    }
}
