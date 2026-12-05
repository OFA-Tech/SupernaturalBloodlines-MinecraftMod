package net.ofatech.supernaturalbloodlines.core.mimicry;

/** Which body a tracked player is drawn with: a Mimicry form wins over the race form; an invisible player, or one another mod draws, gets none of ours. */
public final class BodyChoice {
    public enum Choice { MIMIC, RACE, NONE }

    private BodyChoice() {
    }

    /**
     * @param hidden the player is invisible (and not in Tensura's spiritual form, which the race form stands in for)
     * @param aside another mod shows the player (a Werewolves form, Vampirism's Disguise)
     */
    public static Choice decide(MimicView mimic, boolean hidden, boolean aside) {
        if (hidden || (aside && mimic.active())) {
            return Choice.NONE;
        }
        return mimic.active() ? Choice.MIMIC : Choice.RACE;
    }
}
