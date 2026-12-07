package net.ofatech.supernaturalbloodlines.core.rite;

import java.util.EnumSet;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;

/** What a player is, as far as rites care: the kinds that follow from their species, their faction and a wolf lineage. Pure. */
public final class RiteKinds {
    private RiteKinds() {
    }

    /** As {@link #of(Species, boolean, boolean, boolean)}, plus what the player's Tensura race adds ({@link RaceLinks}; empty or null: nothing). */
    public static Set<RiteKind> of(Species species, String tensuraRace, boolean vampire, boolean werewolf, boolean hunter) {
        Set<RiteKind> out = of(species, vampire, werewolf, hunter);
        out.addAll(RaceLinks.kindsOfRace(tensuraRace));
        return out;
    }

    /**
     * The one answer to "is this player a werewolf" for the book and for casting (R359): in the Werewolves faction, or a wolf lineage (bitten or born), or a
     * hybrid type by species. A Tensura race adds nothing: a wolf pick that worked is in the faction, and one that was refused is not.
     */
    public static boolean isWerewolf(Species species, boolean inWerewolfFaction, boolean wolfLineage) {
        return inWerewolfFaction || wolfLineage || species.hybridType();
    }

    /**
     * @param vampire     the Vampirism vampire faction
     * @param werewolf    the Werewolves faction, or a wolf lineage (bitten, born)
     * @param hunter      the Vampirism hunter faction
     */
    public static Set<RiteKind> of(Species species, boolean vampire, boolean werewolf, boolean hunter) {
        Set<RiteKind> out = EnumSet.noneOf(RiteKind.class);
        if (vampire) {
            out.add(RiteKind.VAMPIRE);
        }
        if (isWerewolf(species, werewolf, false)) {
            out.add(RiteKind.WEREWOLF);
        }
        if (hunter) {
            out.add(RiteKind.HUNTER);
        }
        switch (species) {
            case ORIGINAL -> {
                out.add(RiteKind.ORIGINAL);
                out.add(RiteKind.VAMPIRE);
            }
            case ORIGINAL_HYBRID -> {
                out.add(RiteKind.ORIGINAL);
                out.add(RiteKind.HYBRID);
                out.add(RiteKind.VAMPIRE);
                out.add(RiteKind.WEREWOLF);
            }
            case HYBRID -> {
                out.add(RiteKind.HYBRID);
                out.add(RiteKind.WEREWOLF);
            }
            case TRIBRID -> {
                out.add(RiteKind.TRIBRID);
                out.add(RiteKind.HYBRID);
                out.add(RiteKind.WEREWOLF);
            }
            case HERETIC -> {
                // a heretic is a siphoner who turned: still a witch-type caster (R610), so it keeps the siphoner's rites
                out.add(RiteKind.VAMPIRE);
                out.add(RiteKind.SIPHONER);
            }
            case AUGUSTINE -> out.add(RiteKind.VAMPIRE);
            case WITCH -> out.add(RiteKind.WITCH);
            case SIPHONER -> out.add(RiteKind.SIPHONER);
            case HUNTER_OF_THE_FIVE -> out.add(RiteKind.HUNTER);
            default -> {
            }
        }
        return out;
    }
}
