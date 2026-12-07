package net.ofatech.supernaturalbloodlines.core.restart;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** When a sealed power comes back: the player has earned it again the way the game normally earns it. Pure. */
public final class UnsealRules {
    private static final String K = "supernaturalbloodlines.restart.need.";

    private UnsealRules() {
    }

    /**
     * What is true of the player now.
     *
     * @param maxEp          maximum EP (Tensura), 0 without it
     * @param maxMagicule    maximum magicule, the number Tensura's own learning check reads
     * @param raceIntrinsic  skill ids the player's present race grants (its intrinsic list)
     * @param heldTensura    Tensura skill ids the player holds
     * @param factionId      the Vampirism-family faction id, empty for none
     * @param factionLevel   the level in it
     * @param rungs          highest rung per {@code SupernaturalRace} id since the restart
     * @param raceSince      the {@code SupernaturalRace} ids the player has been since the restart
     * @param knownRites     rite names the player knows
     */
    public record Facts(double maxEp, double maxMagicule, Set<String> raceIntrinsic, Set<String> heldTensura, String factionId, int factionLevel,
                        Map<String, Integer> rungs, Set<String> raceSince, Set<String> knownRites) {
    }

    /** What a sealed power waits for, as a lang key and its arguments (for {@code restart status}). */
    public record Need(String key, List<String> args) {
    }

    public static boolean met(Sealed s, Facts f) {
        return switch (s.system()) {
            case Sealed.TENSURA -> f.heldTensura().contains(s.id()) || (s.raceOwned()
                    ? f.raceIntrinsic().contains(s.id())
                    : s.cost() >= 0 ? f.maxMagicule() > s.cost() : f.maxEp() >= s.ep());
            case Sealed.FACTION -> s.faction().equals(f.factionId()) && f.factionLevel() >= s.level();
            case Sealed.HUB_SKILL -> f.raceSince().contains(s.faction()) && f.rungs().getOrDefault(s.faction(), 0) >= s.level();
            case Sealed.RITE -> f.knownRites().contains(s.id());
            case Sealed.MASTERY -> f.heldTensura().contains(s.id());
            default -> false;
        };
    }

    /** The sealed powers that are due now, in the order they were sealed. */
    public static List<Sealed> due(SealedState st, Facts f) {
        return st.powers().stream().filter(p -> met(p, f)).toList();
    }

    public static Need need(Sealed s) {
        return switch (s.system()) {
            case Sealed.TENSURA -> s.raceOwned() ? new Need(K + "race_skill", List.of())
                    : s.cost() >= 0 ? new Need(K + "magicule", List.of(format(s.cost()))) : new Need(K + "ep", List.of(format(s.ep())));
            case Sealed.FACTION -> new Need(K + "faction", List.of(s.faction(), Integer.toString(s.level())));
            case Sealed.HUB_SKILL -> new Need(K + "rung", List.of(s.faction(), Integer.toString(s.level())));
            case Sealed.RITE -> new Need(K + "rite", List.of());
            case Sealed.MASTERY -> new Need(K + "mastery", List.of(s.id()));
            default -> new Need(K + "admin", List.of());
        };
    }

    private static String format(double v) {
        return v == Math.rint(v) ? Long.toString((long) v) : String.format(java.util.Locale.ROOT, "%.1f", v);
    }
}
