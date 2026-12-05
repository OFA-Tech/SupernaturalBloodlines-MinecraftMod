package net.ofatech.supernaturalbloodlines.core.copied;

/** When analysing or eating a creature may teach a skill. Pure: the part reads the facts (the roll is a number in [0,1)). */
public final class CopyRules {
    public enum Copy { OK, OFF, NO_GATE, TRIED, CAP, NO_CANDIDATE, FAILED, NO_MAGICULE }

    /** @param gate the player owns Predator or Gluttony and has an analysis skill on; @param tried this creature type was already rolled for on this route */
    public record Facts(boolean on, boolean gate, boolean tried, int copied, int max, boolean anyCandidate, double roll, double chance, double magicule, double cost) {
    }

    private CopyRules() {
    }

    public static Copy decide(Facts f) {
        if (!f.on()) {
            return Copy.OFF;
        }
        if (!f.gate()) {
            return Copy.NO_GATE;
        }
        if (f.tried()) {
            return Copy.TRIED;
        }
        if (f.copied() >= f.max()) {
            return Copy.CAP;
        }
        if (!f.anyCandidate()) {
            return Copy.NO_CANDIDATE;
        }
        if (f.roll() >= f.chance()) {
            return Copy.FAILED;
        }
        return f.magicule() < f.cost() ? Copy.NO_MAGICULE : Copy.OK;
    }

    /** Resistance and common skills are always candidates; the rest only on their setting; racial (intrinsic) skills and anything unknown never. */
    public static boolean allowed(String type, boolean extra, boolean unique, boolean ultimate) {
        return switch (type) {
            case "resistance", "common" -> true;
            case "extra" -> extra;
            case "unique" -> unique;
            case "ultimate" -> ultimate;
            default -> false;
        };
    }
}
