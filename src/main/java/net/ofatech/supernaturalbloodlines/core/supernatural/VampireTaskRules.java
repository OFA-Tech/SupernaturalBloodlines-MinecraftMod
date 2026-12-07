package net.ofatech.supernaturalbloodlines.core.supernatural;

import java.util.Collection;
import java.util.Set;

/**
 * R600-R605: a hybrid type (R520) takes Vampirism's vampire tasks at a vampire task master, through its {@code VampirePlayer} task manager. Pure.
 */
public final class VampireTaskRules {
    /**
     * The requirement ids (a stat's or an entity's id) that need vampire-only state, so a hybrid is not offered the task (R602): infecting creatures needs the
     * {@code infect} action, which a hybrid does not have (R524), and the two village stats are won through a totem of the player's own faction.
     */
    public static final Set<String> HIDDEN_REQUIREMENTS = Set.of("vampirism:infected_creatures", "vampirism:capture_village", "vampirism:win_village_capture");

    /** The skill points each different vampire task completed pays into the vampire pool (R601). */
    private static final int POINTS_PER_TASK = 1;

    private VampireTaskRules() {
    }

    /** Whether a task with these requirement ids is kept from a hybrid (R602). */
    public static boolean hidden(Collection<String> requirementIds) {
        return requirementIds.stream().anyMatch(HIDDEN_REQUIREMENTS::contains);
    }

    /** R601: the extra vampire points for this many different vampire tasks completed (a repeat of one adds nothing); never negative. */
    public static int points(int distinctCompleted) {
        return Math.max(0, distinctCompleted) * POINTS_PER_TASK;
    }

    /** R603: whether a task packet goes to the VampirePlayer's manager: an eligible hybrid with a vampire board open; every other packet is Vampirism's. */
    public static boolean routes(boolean eligible, boolean vampireBoardOpen) {
        return eligible && vampireBoardOpen;
    }

    /** The vampire pool: the R521 copy of the current faction's income plus the task points; a bad saved value never takes points away. */
    public static int pool(int copy, int taskPoints) {
        return copy + Math.max(0, taskPoints);
    }
}
