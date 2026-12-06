package net.ofatech.supernaturalbloodlines.core.race;

import net.ofatech.supernaturalbloodlines.core.race.RaceKindTable.Kind;
import org.jetbrains.annotations.Nullable;

/**
 * What a race pick gives (R348): never lowers anything, never turns a hunter, a vampire or a werewolf into something else, never maps a change of
 * ours. The wolf result is an Omega by birth and nothing more; the rank is the pack rules' business. Pure.
 */
public final class MapRules {
    /** What the player holds now: no faction, one of the two the mapping can give, the hunters, or another faction. */
    public enum Holds { NOTHING, VAMPIRE, WEREWOLF, HUNTER, OTHER }

    public enum Do { NONE, MAKE_GHOUL, MAKE_WEREWOLF, JOIN_OR_RAISE_VAMPIRE }

    /** The master switch and one for each kind; a kind off is never mapped. */
    public record Switches(boolean enabled, boolean ghoul, boolean wolves, boolean beastfolk, boolean bloodfiend) {
        boolean allows(Kind kind) {
            return enabled && switch (kind) {
                case GHOUL -> ghoul;
                case WOLF -> wolves;
                case BEASTFOLK -> beastfolk;
                case BLOODFIEND -> bloodfiend;
            };
        }
    }

    /**
     * {@code speciesBlocks}: the player has a species that is neither none nor a witch or a siphoner (those two may still be wolves, R350).
     * {@code ours}: the change is inside one of our own guards.
     */
    public record Facts(Kind kind, Switches switches, Holds holds, boolean speciesBlocks, boolean ghoul, boolean ours) {
    }

    private MapRules() {
    }

    public static Do decide(Facts f) {
        if (f.ours() || !f.switches().allows(f.kind())) {
            return Do.NONE;
        }
        return switch (f.kind()) {
            case GHOUL -> f.holds() == Holds.NOTHING && !f.speciesBlocks() && !f.ghoul() ? Do.MAKE_GHOUL : Do.NONE;
            case WOLF, BEASTFOLK -> f.holds() == Holds.NOTHING && !f.speciesBlocks() && !f.ghoul() ? Do.MAKE_WEREWOLF : Do.NONE;
            case BLOODFIEND -> !f.ghoul() && (f.holds() == Holds.VAMPIRE || f.holds() == Holds.NOTHING && !f.speciesBlocks()) ? Do.JOIN_OR_RAISE_VAMPIRE : Do.NONE;
        };
    }

    /** The level after a floor: never below the current one; {@code floor} below zero (or above the maximum) is the maximum; at least 1. */
    public static int levelAfter(int current, int floor, int max) {
        int wanted = floor < 0 ? max : Math.min(floor, max);
        return Math.max(1, Math.max(current, wanted));
    }

    /** The login pass is due when the race has not been seen before or is not the one last mapped. */
    public static boolean loginDue(String current, @Nullable String lastMapped) {
        return lastMapped == null || !lastMapped.equals(current);
    }
}
