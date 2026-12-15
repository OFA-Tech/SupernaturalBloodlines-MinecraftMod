package net.ofatech.supernaturalbloodlines.parts.raceforms;

import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.raceform.Dims;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable.Resolved;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormDims;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRoute;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRules;
import net.ofatech.supernaturalbloodlines.core.raceform.FormState;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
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
        RaceTreeSync.sync(p);
        FormSizing.sync(p, before, after);
        net.ofatech.supernaturalbloodlines.parts.raceforms.net.FormNet.send(p, null, false);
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
        String familyId = family.family().id();
        if (current == Form.HUMAN) {
            return new FormView(familyId, current, Optional.of(FormDims.PLAYER));
        }
        var trueLooks = p.getData(AppearanceSaved.LOOKS).of(Form.TRUE);
        if (ShowLooks.drawsDrake(familyId, trueLooks)) {
            return new FormView(familyId, current, Optional.of(ShowLooks.DRAKE_DIMS));
        }
        var race = RaceAPI.getRaceFrom(p).getRace().orElseThrow();
        Optional<Dims> drawn = DrawnBox.of(familyId, race.getRaceId().toString(), trueLooks);
        if (drawn.isEmpty()) {
            return new FormView(familyId, current, family.family().dims());
        }
        Dims body = drawn.get();
        double liveScale = FormSizing.raceScale(p);
        float scale = switch (familyId) {
            // Use the race's standing height at each insect stage while keeping the body's proportions.
            case "ant", "wasp", "centipede" ->
                    (float) (FormDims.PLAYER.height() * liveScale * p.getAttributeValue(TensuraAttributes.HEIGHT_MULTIPLIER) / body.height());
            default -> {
                // The authored look already reflects the race stage; apply only changes beyond its baseline.
                var baseline = race.getRace().getAttributeModifiers().get(Attributes.SCALE);
                double base = Attributes.SCALE.value().getDefaultValue();
                double nominal = baseline == null ? base : switch (baseline.operation()) {
                    case ADD_VALUE -> base + baseline.amount();
                    case ADD_MULTIPLIED_BASE, ADD_MULTIPLIED_TOTAL -> base * (1 + baseline.amount());
                };
                yield (float) (liveScale / Attributes.SCALE.value().sanitizeValue(nominal));
            }
        };
        return new FormView(familyId, current, Optional.of(new Dims(body.width() * scale, body.height() * scale, body.eye() * scale)), scale);
    }

    /** What the player's Appearance page needs to know, read now. {@code reason} answers "switch to the other form now". */
    public record Status(boolean hasForms, String family, Form current, boolean humanAvailable, String route, String slow, String reason, long readyAt) {
    }

    public static Status status(ServerPlayer p) {
        Optional<Resolved> found = familyOf(p);
        if (found.isEmpty() || found.get().family().unchanged() || !RaceFormsConfig.enabled()) {
            return new Status(false, "", Form.TRUE, false, "none", "", FormRules.Switch.NO_FORM.name(), 0L);
        }
        var family = found.get().family();
        FormRules.Facts facts = facts(p, found.get());
        Form other = facts.current() == Form.TRUE ? Form.HUMAN : Form.TRUE;
        String route = switch (family.route()) {
            case FormRoute.Rite r -> "rite:" + r.riteId();
            case FormRoute.Skill s -> "skill:" + s.skillId();
            case FormRoute.Possession x -> "possession";
            case FormRoute.Evolution e -> "evolution:" + String.join(",", e.races());
            case FormRoute.None n -> "none";
        };
        long readyAt = state(p).switchedAt() == 0 ? 0 : state(p).switchedAt() + facts.cooldownTicks();
        return new Status(true, family.id(), facts.current(), FormRules.humanAvailable(family, facts.unlocked(), facts.ownedSkills(), facts.golemBody()), route,
                family.slow().map(FormRoute.Rite::riteId).orElse(""), FormRules.canSwitch(facts, other).name(), readyAt);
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
        return net.ofatech.supernaturalbloodlines.parts.raceforms.catches.MoonBoundCatch.lockedFor(p);
    }
}
