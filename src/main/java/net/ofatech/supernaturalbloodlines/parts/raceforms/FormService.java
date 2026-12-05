package net.ofatech.supernaturalbloodlines.parts.raceforms;

import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable.Resolved;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRoute;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRules;
import net.ofatech.supernaturalbloodlines.core.raceform.FormState;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * The server's judge of a player's form. Every decision goes through {@link FormRules}; this class reads the facts (the race, the saved
 * state, the clock), writes the state and keeps the synced view in step. A race with no row in the family table, or a family that
 * looks human already, has no view and no form, and changes nothing.
 */
public final class FormService {
    private FormService() {
    }

    /** The family of the player's current race, if the table has it. */
    public static Optional<Resolved> familyOf(ServerPlayer p) {
        return RaceAPI.getRaceFrom(p).getRace().flatMap(r -> FamilyTables.current().resolve(r.getRaceId().toString()));
    }

    public static FormView view(ServerPlayer p) {
        return p.getData(RaceFormSaved.VIEW);
    }

    public static FormState state(ServerPlayer p) {
        return p.getData(RaceFormSaved.STATE);
    }

    /** Opens a route for the player's family. False when the family does not have that route (nothing is kept). */
    public static boolean unlock(ServerPlayer p, String routeId) {
        FormState s = state(p);
        Set<String> next = new HashSet<>(s.humanUnlocked());
        next.add(routeId);
        p.setData(RaceFormSaved.STATE, s.withUnlocked(next));
        refresh(p);
        return state(p).humanUnlocked().contains(routeId);
    }

    public static void lock(ServerPlayer p, String routeId) {
        FormState s = state(p);
        if (s.humanUnlocked().contains(routeId)) {
            Set<String> next = new HashSet<>(s.humanUnlocked());
            next.remove(routeId);
            p.setData(RaceFormSaved.STATE, s.withUnlocked(next));
        }
        refresh(p);
    }

    /** Applies the switch when the rules say OK, and starts the cooldown. */
    public static FormRules.Switch switchTo(ServerPlayer p, Form target) {
        Optional<Resolved> family = familyOf(p);
        if (family.isEmpty()) {
            return RaceFormsConfig.enabled() ? FormRules.Switch.NO_FORM : FormRules.Switch.OFF;
        }
        FormRules.Switch result = FormRules.canSwitch(facts(p, family.get()), target);
        if (result == FormRules.Switch.OK) {
            p.setData(RaceFormSaved.STATE, state(p).withCurrent(target, p.level().getGameTime()));
            refresh(p);
        }
        return result;
    }

    /** Back to the true form with no cooldown: a full moon, a lost tree, a lost route. */
    public static void forceTrue(ServerPlayer p, String reason) {
        FormState s = state(p);
        if (s.current() != Form.TRUE) {
            SupernaturalBloodlines.LOGGER.debug("Race form of {} forced back to true: {}", p.getGameProfile().getName(), reason);
            p.setData(RaceFormSaved.STATE, s.withCurrent(Form.TRUE, s.switchedAt()));
        }
        refresh(p);
    }

    /**
     * Recomputes the family, drops the unlocks the family no longer has, returns to the true form when the human one is no longer available, and
     * rewrites the view. Safe to call at any time and as often as wanted. A race with no row leaves the saved state alone (its mod may only be
     * away) and has no view; the part off leaves it alone too.
     */
    public static void refresh(ServerPlayer p) {
        FormView before = view(p);
        FormView after = compute(p);
        if (!after.equals(before)) {
            p.setData(RaceFormSaved.VIEW, after);
        }
        HumanFormBonus.sync(p);
        FormSizing.sync(p, before, after);
    }

    private static FormView compute(ServerPlayer p) {
        if (!RaceFormsConfig.enabled()) {
            return FormView.NONE;
        }
        Optional<Resolved> found = familyOf(p);
        if (found.isEmpty() || found.get().family().unchanged()) {
            return FormView.NONE;
        }
        Resolved family = found.get();
        FormState s = state(p);
        Set<String> unlocked = FormRules.keepUnlocked(s.humanUnlocked(), family.family());
        boolean available = FormRules.humanAvailable(family.family(), unlocked, ownedSkills(p), golemBody(p));
        Form current = s.current();
        if (family.family().route() instanceof FormRoute.Possession) {
            current = available ? Form.HUMAN : Form.TRUE;
        } else if (current == Form.HUMAN && !available) {
            current = Form.TRUE;
        }
        FormState next = new FormState(current, s.switchedAt(), unlocked, s.anchor());
        if (!next.equals(s)) {
            p.setData(RaceFormSaved.STATE, next);
        }
        Optional<net.ofatech.supernaturalbloodlines.core.raceform.Dims> dims = current == Form.TRUE ? family.family().dims()
                : family.family().route() instanceof FormRoute.Rite r && r.riteId().equals("shrink") ? Optional.of(FormSizing.PLAYER) : Optional.empty();
        return new FormView(family.family().id(), current, dims);
    }

    private static FormRules.Facts facts(ServerPlayer p, Resolved family) {
        FormState s = state(p);
        long now = p.level().getGameTime();
        int cooldown = RaceFormsConfig.switchCooldownTicks();
        // 0 is "never switched" (a new player, an old save): without this a player at game time 100 would wait 500 ticks for a first switch
        long switchedAt = s.switchedAt() == 0 ? now - cooldown : s.switchedAt();
        return new FormRules.Facts(family.family(), s.current(), s.humanUnlocked(), ownedSkills(p), golemBody(p), now, switchedAt, cooldown, moonLocked(p),
                RaceFormsConfig.enabled());
    }

    private static Set<String> ownedSkills(ServerPlayer p) {
        return net.ofatech.supernaturalbloodlines.parts.raceforms.routes.SkillRoutes.owned(p);
    }

    private static boolean golemBody(ServerPlayer p) {
        return net.ofatech.supernaturalbloodlines.parts.raceforms.routes.PossessionRoute.inGolemBody(p);
    }

    private static boolean moonLocked(ServerPlayer p) {
        return false;
    }
}
