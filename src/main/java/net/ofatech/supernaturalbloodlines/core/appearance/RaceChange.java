package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanPieces;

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
     * any Hair colour always is). A choice of no piece (the race's own look, None) goes back to the new race's own, except the Custom colours of the player's own eyes.
     */
    public static LookChoices kept(LookChoices now, Collection<String> offered) {
        return kept(now, offered, false);
    }

    public static LookChoices kept(LookChoices now, Collection<String> offered, boolean werewolf) {
        Map<Form, FormChoices> out = new HashMap<>();
        now.forms().forEach((form, choices) -> {
            Map<Slot, SlotChoice> slots = new HashMap<>();
            choices.slots().forEach((slot, choice) -> {
                List<String> pieces = choice.pieces().orElse(List.of());
                // Natural (#1925) and the Glow (flare) box belong to no race: every tree offers them
                List<String> tree = new java.util.ArrayList<>(slot == Slot.EYES ? NaturalEyes.offer(SlotOffer.variants(slot, offered, List.of())) : SlotOffer.variants(slot, offered, List.of()));
                if (slot == Slot.EYES) {
                    tree.add(NaturalEyes.FLARE);
                }
                if (werewolf && form == Form.HUMAN) {
                    // Werewolves itself can switch the player's race on entering or leaving a form.
                    tree.addAll(WolfHumanPieces.offered(slot, false));
                }
                if (!pieces.isEmpty() && tree.containsAll(pieces)) {
                    slots.put(slot, choice);
                } else if (ownEyeColours(slot, choice)) {
                    // the colours of the player's own eyes (a Custom iris or sclera, no piece) belong to no race: kept like a hair colour
                    slots.put(slot, choice);
                }
            });
            if (!slots.isEmpty()) {
                out.put(form, new FormChoices(slots));
            }
        });
        return new LookChoices(out);
    }

    /** An Eyes choice of the race's own look (no piece list, not None) that colours the eyes with a Custom iris or sclera. */
    private static boolean ownEyeColours(Slot slot, SlotChoice choice) {
        return slot == Slot.EYES && choice.pieces().isEmpty() && (SlotChoice.isCustom(choice.tint()) || SlotChoice.isCustom(choice.sclera()));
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
