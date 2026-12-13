package net.ofatech.supernaturalbloodlines.core.rite;

import java.util.EnumSet;
import java.util.Set;

/**
 * Tensura races of other addons that count as one of our kinds for the rites (spec section 9, plan 19d D2). Ascension's five Bloodfiends are vampires;
 * A wolf race adds no kind by itself: a pick that worked gives the Werewolves faction (RaceMapper), and the one werewolf rule is {@link RiteKinds#isWerewolf}. Pure.
 */
public final class RaceLinks {
    // Ascension bloodfiends and their Tensura kept stages (race merge redirects ascension:* -> tensura:vampire*/ghoul)
    public static final Set<String> VAMPIRE_RACES = Set.of("ascension:fledgling_bloodfiend", "ascension:kindred_bloodfiend", "ascension:blood_noble",
            "ascension:elder_bloodfiend", "ascension:progenitor_bloodfiend",
            "tensura:ghoul", "tensura:vampire", "tensura:vampire_overcomer", "tensura:vampire_lord", "tensura:divine_vampire");

    private RaceLinks() {
    }

    public static boolean isVampire(String raceId) {
        return raceId != null && VAMPIRE_RACES.contains(raceId);
    }

    /** The kinds a Tensura race adds; empty for every race that is not linked. */
    public static Set<RiteKind> kindsOfRace(String raceId) {
        Set<RiteKind> out = EnumSet.noneOf(RiteKind.class);
        if (isVampire(raceId)) {
            out.add(RiteKind.VAMPIRE);
        }
        return out;
    }
}
