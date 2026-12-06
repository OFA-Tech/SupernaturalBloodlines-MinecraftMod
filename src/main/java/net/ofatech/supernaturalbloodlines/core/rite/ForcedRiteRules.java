package net.ofatech.supernaturalbloodlines.core.rite;

import java.util.Set;

/**
 * Forced rites (R516): a rite that asks the one on the centre to sneak can be worked on someone who cannot resist. Which rites, who cannot resist,
 * and what the force costs. Pure.
 */
public final class ForcedRiteRules {
    /** The blood rites: their target may also be an NPC Original (a creature can be forced, but only to give blood). */
    public static final Set<String> BLOOD_RITES = Set.of("original_blood", "hybrid_blood");
    /** Every rite that asks consent today (a rite is its path). */
    public static final Set<String> RITES = Set.of("original_blood", "hybrid_blood", "rite_of_lineage_awaken", "rite_of_kindred_magic",
            "rite_of_the_drained_vessel", "rite_of_the_moonblood", "rite_of_the_old_blood");

    private ForcedRiteRules() {
    }

    public static boolean forcible(String rite) {
        return RITES.contains(rite);
    }

    public static boolean bloodRite(String rite) {
        return BLOOD_RITES.contains(rite);
    }

    /** Down (ours or Vampirism's dying state), desiccated, inside a closed Mountain Ash ring, or at or under {@code limit} of their health (as R208). */
    public static boolean helpless(boolean downed, boolean desiccated, boolean ringed, double healthFraction, double limit) {
        return downed || desiccated || ringed || healthFraction <= limit;
    }

    /** Whether the rite is forced: the switch is on, the target is someone else who does not sneak, and cannot resist. */
    public static boolean mayForce(boolean enabled, boolean casterIsTarget, boolean sneaking, boolean helpless) {
        return enabled && !casterIsTarget && !sneaking && helpless;
    }

    /** The altar cost of a forced rite. */
    public static int cost(int base, double multiplier) {
        return base <= 0 ? base : (int) Math.ceil(base * multiplier - 1e-9);
    }
}
