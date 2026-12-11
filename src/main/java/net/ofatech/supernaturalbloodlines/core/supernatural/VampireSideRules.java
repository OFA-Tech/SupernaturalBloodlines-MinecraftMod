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

    /** R524: the Vampirism actions a hybrid type can use: they need no vampire level, no sun and no blood bar. */
    private static final java.util.Set<String> USABLE = java.util.Set.of("vampirism:regen", "vampirism:vampire_rage", "vampirism:vampire_invisibility",
            "vampirism:hissing", "vampirism:freeze", "vampirism:dark_blood_projectile", "vampirism:teleport");

    /** R524: the vampire actions a hybrid type does not get, with the reason (a lang-free key; the docs carry the words). */
    private static final java.util.Map<String, String> EXCLUDED = java.util.Map.ofEntries(
            java.util.Map.entry("vampirism:sunscreen", "sun: a hybrid does not burn"),
            java.util.Map.entry("vampirism:half_invulnerable", "its blood price is paid in the vampire's own damage hook, which a hybrid never reaches (it would be free)"),
            java.util.Map.entry("vampirism:bat", "bat form needs the vampire's sun, garlic and flight state; it is not in the skill tree"),
            java.util.Map.entry("vampirism:summon_bat", "it needs bat form or a refinement"),
            java.util.Map.entry("vampirism:disguise_vampire", "it hides the vampire faction, which a hybrid is not in"),
            java.util.Map.entry("vampirism:jump_boost", "the client needs the vampire's synced attribute state"),
            java.util.Map.entry("vampirism:infect", "it spreads Vampirism's infection; our own bite turns people"));

    /** R606: the highest vampire side level, a real vampire's top level. */
    public static final int MAX_LEVEL = 14;

    /**
     * R606: different vampire tasks that count for one side level. A real vampire's 14 levels are three Altar of Inspiration rituals (blood only) and ten Altar of
     * Infusion rituals (pure blood, hearts and a book); a hybrid has no infusion, so its level is the altar's rituals (one level each, the blood climbing as
     * Vampirism's does) plus half the tasks it finished. Vampirism has nine vampire tasks a hybrid can take besides the four minion tasks (13), so the tasks give at
     * most 6 levels and the altar the other 8: a full climb is about 14 rituals, as a real vampire's.
     */
    public static final int TASKS_PER_LEVEL = 2;

    /** R612: the ids the ladder's {@code level} steps read for the side level and for the vampire tasks completed (they are not Vampirism factions). */
    public static final String SIDE_LEVEL_ID = "supernaturalbloodlines:vampire_side";
    public static final String TASKS_DONE_ID = "supernaturalbloodlines:vampire_tasks";

    private VampireSideRules() {
    }

    /** R606: the side level from the rituals done at the Altar of Inspiration and the different vampire tasks completed, 0 to {@link #MAX_LEVEL}. */
    public static int level(int altarRituals, int tasksDone) {
        return Math.min(MAX_LEVEL, Math.max(0, altarRituals) + Math.max(0, tasksDone) / TASKS_PER_LEVEL);
    }

    /** R607: whether the altar can raise a side level (the top level is the top). */
    public static boolean altarCanRaise(int level) {
        return level >= 0 && level < MAX_LEVEL;
    }

    /**
     * R607: the blood, in millibuckets, the Altar of Inspiration asks to raise the side level from {@code level} to the next. Vampirism's own table is 40, 70 and 100
     * (in hundreds of mB) for its levels 2, 3 and 4; a hybrid starts at level 0, so the first ritual asks as level 2 does and every level from 4 on as level 4 does.
     */
    public static int altarBloodMb(int level) {
        int target = Math.max(0, level) + 1;
        return (target <= 2 ? 40 : target == 3 ? 70 : 100) * 100;
    }

    /** R524: whether a hybrid type may use this Vampirism action (by registry id). */
    public static boolean actionUsable(String actionId) {
        return USABLE.contains(actionId);
    }

    /** R524: why a vampire action is left out for a hybrid type, null for a usable action or one that is not a vampire action at all. */
    public static String exclusionReason(String actionId) {
        return EXCLUDED.get(actionId);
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
