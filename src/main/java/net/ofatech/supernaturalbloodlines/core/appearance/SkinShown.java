package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;

/**
 * Whether a player is drawn now as something other than their own skin, from what the server stores and every client is sent (race, form view, saved looks): the
 * client draw ({@code FormLooks}) and SkinRestorer's /skin guard on the server both read it, so they agree. Pure.
 */
public final class SkinShown {
    private SkinShown() {
    }

    /**
     * True for a family's true form (its creature copy, its body of ours, a body picked in its Body slot, the drake, or its pieces), Werewolves' beast form, and a race
     * with no forms drawn as a one-form body picked in its Body slot (the Dragonewt's draconic body, the race's reset look).
     */
    public static boolean replaced(String race, FormView view, LookChoices saved, boolean wolfTransformed) {
        if (wolfTransformed || !view.family().isEmpty() && view.form() == Form.TRUE) {
            return true;
        }
        return oneFormBody(race, saved.of(Form.HUMAN)).isPresent();
    }

    /** The one-form body a race with no forms is drawn as, from its (human-form) choices: the first chosen one its show lists. */
    public static Optional<String> oneFormBody(String race, FormChoices choices) {
        return ShowLooks.oneFormBody(race, SlotOffer.chosenIn(choices, Slot.BODY));
    }
}
