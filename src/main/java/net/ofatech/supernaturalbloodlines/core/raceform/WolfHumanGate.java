package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.Set;

/**
 * Whether a player may take Werewolves' human wolf form. A race that is not human-like needs our Human Form for it (through its rite, skill or body, or by having it);
 * a human-like race, a family that looks human already and a family with no way to a human form at all are never refused. The wolf forms are not asked. Pure.
 */
public final class WolfHumanGate {
    private WolfHumanGate() {
    }

    /** @param family null when the race has no row in the family table */
    public static boolean allowed(boolean raceHumanLike, RaceFamily family, Set<String> unlocked, Set<String> ownedSkills, boolean golemBody) {
        if (raceHumanLike || family == null || family.unchanged() || !offersHumanForm(family)) {
            return true;
        }
        return FormRules.humanAvailable(family, FormRules.keepUnlocked(unlocked, family), ownedSkills, golemBody);
    }

    /** The family has a way to unlock the human form: a rite (its own or its slower one), a skill or a possessed body. */
    static boolean offersHumanForm(RaceFamily family) {
        return family.slow().isPresent() || family.route() instanceof FormRoute.Rite || family.route() instanceof FormRoute.Skill || family.route() instanceof FormRoute.Possession;
    }
}
