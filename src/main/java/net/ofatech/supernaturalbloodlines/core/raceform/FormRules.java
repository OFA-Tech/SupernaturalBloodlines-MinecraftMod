package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.HashSet;
import java.util.Set;

/** The switch rule: what a form change needs, in one place. Pure; the server is the only judge. */
public final class FormRules {
    public enum Switch { OK, SAME, LOCKED, COOLDOWN, MOON, GOLEM, NO_FORM, OFF }

    public record Facts(RaceFamily family, Form current, Set<String> unlocked, Set<String> ownedSkills, boolean golemBody,
                        long now, long switchedAt, int cooldownTicks, boolean moonLocked, boolean enabled) {
    }

    private FormRules() {
    }

    public static Switch canSwitch(Facts f, Form target) {
        if (!f.enabled()) {
            return Switch.OFF;
        }
        FormRoute route = f.family().route();
        boolean slow = f.family().slow().isPresent();
        if (f.family().unchanged() || (route instanceof FormRoute.None) || (route instanceof FormRoute.Evolution && !slow)) {
            return Switch.NO_FORM;
        }
        if (route instanceof FormRoute.Possession) {
            return Switch.GOLEM;
        }
        if (f.current() == target) {
            return Switch.SAME;
        }
        if (target == Form.HUMAN) {
            if (f.moonLocked()) {
                return Switch.MOON;
            }
            if (!humanAvailable(f.family(), f.unlocked(), f.ownedSkills(), f.golemBody())) {
                return Switch.LOCKED;
            }
        }
        if (cooldownLeft(f.now(), f.switchedAt(), f.cooldownTicks()) > 0) {
            return Switch.COOLDOWN;
        }
        return Switch.OK;
    }

    public static long cooldownLeft(long now, long switchedAt, int cooldownTicks) {
        return Math.max(0, switchedAt + cooldownTicks - now);
    }

    public static boolean humanAvailable(RaceFamily family, Set<String> unlocked, Set<String> ownedSkills, boolean golemBody) {
        if (family.unchanged()) {
            return false;
        }
        if (family.slow().isPresent() && unlocked.contains(family.slow().get().routeId())) {
            return true;
        }
        return switch (family.route()) {
            case FormRoute.Rite r -> unlocked.contains(r.routeId());
            case FormRoute.Skill s -> ownedSkills.contains(s.skillId());
            case FormRoute.Possession p -> golemBody;
            case FormRoute.Evolution e -> false;
            case FormRoute.None n -> false;
        };
    }

    /** The unlocks that still mean something for the family the player now belongs to. */
    public static Set<String> keepUnlocked(Set<String> unlocked, RaceFamily family) {
        Set<String> valid = new HashSet<>();
        if (family.route() instanceof FormRoute.Rite r) {
            valid.add(r.routeId());
        }
        family.slow().ifPresent(r -> valid.add(r.routeId()));
        Set<String> kept = new HashSet<>(unlocked);
        kept.retainAll(valid);
        return Set.copyOf(kept);
    }
}
