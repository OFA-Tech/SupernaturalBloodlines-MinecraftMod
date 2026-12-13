package net.ofatech.supernaturalbloodlines.core.rite;

import java.util.EnumSet;
import java.util.Set;

/**
 * Tensura races of other addons that count as one of our kinds for the rites (spec section 9, plan 19d D2). Ascension's five Bloodfiends are vampires;
 * A wolf race adds no kind by itself: a pick that worked gives the Werewolves faction (RaceMapper), and the one werewolf rule is {@link RiteKinds#isWerewolf}. Pure.
 */
public final class RaceLinks {
    public static final Set<String> VAMPIRE_RACES = Set.of("ascension:fledgling_bloodfiend", "ascension:kindred_bloodfiend", "ascension:blood_noble",
            "ascension:elder_bloodfiend", "ascension:progenitor_bloodfiend");

    private RaceLinks() {
    }

    public static boolean isVampire(String raceId) {
        return raceId != null && VAMPIRE_RACES.contains(raceId);
    }

    // Tensura vampire line races that count as vampires for rites after race merge redirects Ascension bloodfiends onto them.
    // Not in VAMPIRE_RACES (that set is specifically Ascension addon races); this is our own Tensura line recognition.
    private static final Set<String> TENSURA_VAMPIRE_LINE = Set.of("tensura:ghoul", "tensura:vampire",
            "tensura:vampire_overcomer", "tensura:vampire_lord", "tensura:divine_vampire");

    /** The kinds a Tensura race adds; empty for every race that is not linked. */
    public static Set<RiteKind> kindsOfRace(String raceId) {
        Set<RiteKind> out = EnumSet.noneOf(RiteKind.class);
        if (isVampire(raceId) || (raceId != null && TENSURA_VAMPIRE_LINE.contains(raceId))) {
            out.add(RiteKind.VAMPIRE);
        }
        return out;
    }
}
