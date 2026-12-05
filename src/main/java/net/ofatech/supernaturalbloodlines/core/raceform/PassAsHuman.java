package net.ofatech.supernaturalbloodlines.core.raceform;

import net.ofatech.supernaturalbloodlines.core.mimicry.MimicView;

/** What people see, as against what the body is: the race check stays for biology. */
public final class PassAsHuman {
    private PassAsHuman() {
    }

    public static boolean looksHuman(boolean raceHumanLike, Form form) {
        return raceHumanLike || form == Form.HUMAN;
    }

    /** While a Mimicry form is assumed the answer is the form's own: a villager looks human, a zombie does not, whatever the race. */
    public static boolean looksHuman(boolean raceHumanLike, Form form, MimicView mimic) {
        return mimic.active() ? mimic.human() : looksHuman(raceHumanLike, form);
    }
}
