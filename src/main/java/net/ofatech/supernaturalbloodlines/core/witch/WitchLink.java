package net.ofatech.supernaturalbloodlines.core.witch;

import org.jetbrains.annotations.Nullable;

/** R878: the rules of a magic link between two witches: the pooled mana (the caster's first), the power, who may start one and when it ends. No game classes. */
public final class WitchLink {
    public static final int DURATION_TICKS = 60 * 20;
    public static final int COOLDOWN_TICKS = 5 * 60 * 20;
    public static final double START_RANGE = 8.0;
    public static final double HOLD_RANGE = 16.0;
    public static final double POWER = 1.10;

    /** The two pools after a cast. */
    public record Pools(double caster, double partner) {
    }

    private WitchLink() {
    }

    /** The two pools together can pay {@code cost}. */
    public static boolean has(double caster, double partner, double cost) {
        return caster + partner >= cost;
    }

    /**
     * The pools after paying {@code cost}: the caster's pool first, then the partner's for what is left. Null when the two together cannot pay (nothing is taken); a
     * cost of 0 or less takes nothing.
     */
    @Nullable
    public static Pools take(double caster, double partner, double cost) {
        if (cost <= 0) {
            return new Pools(caster, partner);
        }
        if (!has(caster, partner, cost)) {
            return null;
        }
        double fromCaster = Math.min(caster, cost);
        return new Pools(caster - fromCaster, Math.max(0.0, partner - (cost - fromCaster)));
    }

    /** The factor on a spell's power for each of the two while they are linked. */
    public static double power(boolean linked) {
        return linked ? POWER : 1.0;
    }

    /** Whether a link may start: the target is a witch kind who sneaks (agrees), within {@link #START_RANGE} blocks, and is not the caster. */
    public static boolean canStart(double distance, boolean partnerSneaking, boolean partnerIsWitchKind, boolean self) {
        return !self && partnerSneaking && partnerIsWitchKind && distance >= 0 && distance <= START_RANGE;
    }

    /** Whether a link still holds: both live, within {@link #HOLD_RANGE} (NaN for another dimension), and ticks left. */
    public static boolean holds(double distance, long ticksLeft, boolean casterAlive, boolean partnerAlive) {
        return casterAlive && partnerAlive && ticksLeft > 0 && distance <= HOLD_RANGE;
    }
}
