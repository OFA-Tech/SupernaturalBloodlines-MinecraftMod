package net.ofatech.supernaturalbloodlines.core.bloodline;

import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Lineage;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalRace;

/**
 * What becomes of a pack rank when its holder is not a werewolf: a rank (Omega, Beta, Alpha) is wiped, a True Alpha's stays dormant and is not shown.
 * Pure.
 */
public final class WolfRankRules {
    private WolfRankRules() {
    }

    /** The races that have a pack by nature: a werewolf or a hybrid type. */
    public static boolean wolfType(SupernaturalRace race) {
        return race == SupernaturalRace.WEREWOLF || race == SupernaturalRace.HYBRID || race == SupernaturalRace.ORIGINAL_HYBRID || race == SupernaturalRace.TRIBRID;
    }

    /**
     * A wolf layer left behind by a player who is no werewolf now and has no species of the wolf kind (a hybrid type, an Original or a Heretic keeps the
     * layer by its own rules): the rules of leaving the werewolves apply to it. A True Alpha is never stale, the rank is theirs while dormant.
     */
    public static boolean stale(WolfState wolf, Species species, boolean werewolfNow) {
        boolean plain = species == Species.NONE || species == Species.WITCH || species == Species.SIPHONER;
        return !werewolfNow && plain && wolf.rank() != Rank.TRUE_ALPHA && (wolf.lineage() != Lineage.NONE || wolf.rank() != Rank.NONE);
    }

    /** The rank the hub shows: the stored one only while the player is of a wolf type, so a dormant rank is never drawn beside another kind. */
    public static Rank shown(WolfState wolf, SupernaturalRace creature) {
        return wolfType(creature) ? wolf.rank() : Rank.NONE;
    }
}
