package net.ofatech.supernaturalbloodlines.core.mimicry;

import java.util.Optional;

/**
 * The rules of taking a form, as plain functions: whether it may be taken now, how the mist soaks a blow, and what the state becomes when a form is
 * taken, ended or its mist is spent. The cooldown runs from the moment the mist dissolved, not from the moment a form was taken.
 */
public final class MimicRules {
    public enum Assume { OK, OFF, NO_SKILL, UNKNOWN, MIST_UP, COOLDOWN }

    /**
     * @param on the part's setting is on
     * @param skill the player owns Predator or Gluttony
     * @param listed the form is in the player's list
     * @param mistUp a different form is held and its mist is still up: it must be returned from first, or the mist could be renewed for free
     * @param mistEndedAt game time the mist last dissolved, 0 for never
     */
    public record Facts(boolean on, boolean skill, boolean listed, boolean mistUp, long now, long mistEndedAt, int cooldown) {
    }

    public record Soak(double absorbed, double shieldLeft, double remaining) {
    }

    private MimicRules() {
    }

    public static Assume canAssume(Facts f) {
        if (!f.on()) {
            return Assume.OFF;
        }
        if (!f.skill()) {
            return Assume.NO_SKILL;
        }
        if (!f.listed()) {
            return Assume.UNKNOWN;
        }
        if (f.mistUp()) {
            return Assume.MIST_UP;
        }
        return ticksLeft(f.now(), f.mistEndedAt(), f.cooldown()) > 0 ? Assume.COOLDOWN : Assume.OK;
    }

    public static long ticksLeft(long now, long mistEndedAt, int cooldown) {
        return mistEndedAt == 0 ? 0 : Math.max(0, mistEndedAt + cooldown - now);
    }

    public static Soak soak(double shield, double damage) {
        double absorbed = Math.min(Math.max(shield, 0.0), Math.max(damage, 0.0));
        return new Soak(absorbed, shield - absorbed, damage - absorbed);
    }

    public static MimicState afterAssume(MimicState s, MimicKey form, double shield) {
        return new MimicState(Optional.of(form), Optional.of(form), shield, s.mistEndedAt());
    }

    /** The form ends: a mist that is still up dissolves now and the cooldown starts; one that is already gone leaves the clock as it was. */
    public static MimicState afterReturn(MimicState s, long now) {
        return new MimicState(Optional.empty(), s.last(), 0.0, s.shield() > 0 ? now : s.mistEndedAt());
    }

    /** The mist is spent but the form stays. */
    public static MimicState afterShieldGone(MimicState s, long now) {
        return s.withShield(0.0, now);
    }
}
