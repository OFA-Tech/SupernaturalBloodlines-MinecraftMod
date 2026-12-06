package net.ofatech.supernaturalbloodlines.core.supernatural;

import java.util.ArrayList;
import java.util.List;

/**
 * R500: which skill trees a player is offered from the Vampirism tree entry (the hub's Other mods badge, and Vampirism's own key). Vampirism's screen
 * and its skill handler belong to the player's one current faction, so a hybrid type (Werewolves faction, R2) sees only the werewolf skills there;
 * its vampire side is our own ladder skills ({@code S-VAM-*} in its tree file), bought with SP on the hub's Skills page. A player whose faction
 * is the vampire one has them in Vampirism's screen already, and a plain werewolf has none. Pure.
 */
public final class SkillTreeViews {
    public enum View {
        /** Vampirism's skill screen for the player's current faction (Vampirism or Werewolves). */
        FACTION,
        /** Our own vampire skills of a hybrid type's tree, on the hub's Skills page. */
        VAMPIRE_SIDE
    }

    private static final String VAMPIRE_SKILL = "S-VAM-";

    private SkillTreeViews() {
    }

    /** The races that are in the Werewolves faction with a vampire layer (R2): hybrid, Original hybrid and tribrid. */
    public static boolean hybridType(SupernaturalRace race) {
        return race == SupernaturalRace.HYBRID || race == SupernaturalRace.ORIGINAL_HYBRID || race == SupernaturalRace.TRIBRID;
    }

    /** The vampire skills a hybrid type's tree lists, in file order; empty for every other race. */
    public static List<SkillTree.Entry> vampireSide(SkillTable table, SupernaturalRace race) {
        if (!hybridType(race)) {
            return List.of();
        }
        return table.tree(race).entries().stream().filter(e -> e.skill().startsWith(VAMPIRE_SKILL)).toList();
    }

    public static List<View> of(SkillTable table, SupernaturalRace creature, boolean hasFaction) {
        List<View> out = new ArrayList<>();
        if (hasFaction) {
            out.add(View.FACTION);
        }
        if (!vampireSide(table, creature).isEmpty()) {
            out.add(View.VAMPIRE_SIDE);
        }
        return out;
    }
}
