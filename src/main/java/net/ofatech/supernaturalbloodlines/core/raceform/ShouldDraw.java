package net.ofatech.supernaturalbloodlines.core.raceform;

/** The one decision of whether this mod draws a player's form, and what it gives way to. */
public final class ShouldDraw {
    private ShouldDraw() {
    }

    /**
     * @param rendersItself another mod draws these races (Kumodesu's taratects)
     * @param werewolfTransformed Werewolves shows the player in a werewolf form
     * @param disguised Vampirism's Disguise is showing
     * @param formIsTrue the player is in true form (the creature or the family's pieces)
     * @param humanForm the player is in human form (only the catch pieces are drawn)
     */
    public static boolean decide(boolean rendersItself, boolean werewolfTransformed, boolean disguised, boolean formIsTrue, boolean humanForm) {
        if (rendersItself || werewolfTransformed || disguised) {
            return false;
        }
        return formIsTrue || humanForm;
    }
}
