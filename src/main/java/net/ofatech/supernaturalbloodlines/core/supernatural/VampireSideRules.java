package net.ofatech.supernaturalbloodlines.core.supernatural;

/**
 * R520-R523: a hybrid type (hybrid, Original hybrid, tribrid: Werewolves faction, R2) uses Vampirism's own vampire skill tree on its VampirePlayer skill handler,
 * next to its Werewolves tree. Vampirism computes a faction's skill points from that faction's level, which is 0 for every faction but the current one, so the
 * vampire handler of a hybrid is given a pool of its own here. Pure.
 */
public final class VampireSideRules {
    /** The tree a hybrid gets: Vampirism's vampire level tree; the Lord tree needs a vampire lord level. */
    public static final String TREE = "vampirism:vampire/level";

    /** The share of the current faction's skill-point income the vampire pool gets: all of it, so each of a hybrid's two trees is paid like a plain faction's tree. */
    public static final double SHARE = 1.0;

    private VampireSideRules() {
    }

    /** A hybrid type outside the vampire faction (inside it Vampirism's own handler is the real one). */
    public static boolean eligible(SupernaturalRace race, boolean inVampireFaction) {
        return SkillTreeViews.hybridType(race) && !inVampireFaction;
    }

    /** Whether the unlock hook takes a click over: a vampire skill sent by a player whose current faction is not the vampires. */
    public static boolean claims(boolean skillIsVampire, boolean inVampireFaction) {
        return skillIsVampire && !inVampireFaction;
    }

    /** The vampire pool: a share of the income of the player's current faction handler, rounded down, never above that income. */
    public static int points(int income, double factor) {
        if (income <= 0 || Double.isNaN(factor) || factor <= 0) {
            return 0;
        }
        return (int) Math.floor(income * Math.min(1.0, factor));
    }

    /** Whether the vampire handler holds state its owner has no right to: not eligible, not in the vampire faction, and it has trees or skills. */
    public static boolean shouldClear(boolean eligible, boolean inVampireFaction, boolean handlerHasState) {
        return !eligible && !inVampireFaction && handlerHasState;
    }
}
