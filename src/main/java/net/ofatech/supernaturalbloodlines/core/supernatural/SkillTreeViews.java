package net.ofatech.supernaturalbloodlines.core.supernatural;

import java.util.ArrayList;
import java.util.List;

/**
 * R500, changed by R520: which skill trees a player is offered from the Vampirism tree entry (the hub's Other mods badge, and Vampirism's own key). Both open
 * Vampirism's own screen: the player's current faction's tree, and, for a hybrid type (Werewolves faction, R2), the real vampire tree on its VampirePlayer
 * handler ({@link VampireSideRules}). Everyone else has one tree, and a plain werewolf has no vampire skills. Pure.
 */
public final class SkillTreeViews {
    public enum View {
        /** Vampirism's skill screen for the player's current faction (Vampirism or Werewolves). */
        FACTION,
        /** Vampirism's skill screen for the vampire side of a hybrid type (its VampirePlayer handler). */
        VAMPIRE_SIDE
    }

    private SkillTreeViews() {
    }

    /** The races that are in the Werewolves faction with a vampire layer (R2): hybrid, Original hybrid and tribrid. */
    public static boolean hybridType(SupernaturalRace race) {
        return race == SupernaturalRace.HYBRID || race == SupernaturalRace.ORIGINAL_HYBRID || race == SupernaturalRace.TRIBRID;
    }

    public static List<View> of(SupernaturalRace creature, boolean hasFaction) {
        List<View> out = new ArrayList<>();
        if (hasFaction) {
            out.add(View.FACTION);
        }
        if (hybridType(creature)) {
            out.add(View.VAMPIRE_SIDE);
        }
        return out;
    }
}
