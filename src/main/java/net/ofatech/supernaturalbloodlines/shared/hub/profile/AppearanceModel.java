package net.ofatech.supernaturalbloodlines.shared.hub.profile;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormStatePayload;

/**
 * What the Appearance panel's Race form section shows, decided from what the server last said about the player's forms: one card per form, the true form
 * first, each with its state and, for a form that is not open, the route to it. Pure; the panel only draws it.
 */
public final class AppearanceModel {
    public enum State { CURRENT, AVAILABLE, LOCKED, COOLDOWN, MOON, GOLEM }

    /** @param routeKey the lang key suffix of the way to this form ({@code rite.moon_bound}, {@code skill.humanification}, {@code possession}, {@code evolution}, ...); empty for the true form */
    public record Card(Form form, State state, String routeKey, int secondsLeft) {
    }

    private AppearanceModel() {
    }

    public static List<Card> cards(FormStatePayload s) {
        return cards(s, s.cooldownLeft());
    }

    /** {@code cooldownTicks}: what is left now (the client counts down from the number it was sent). */
    public static List<Card> cards(FormStatePayload s, int cooldownTicks) {
        if (!s.hasForms()) {
            return List.of();
        }
        return List.of(card(s, Form.TRUE, cooldownTicks), card(s, Form.HUMAN, cooldownTicks));
    }

    private static Card card(FormStatePayload s, Form form, int cooldownTicks) {
        String route = form == Form.HUMAN ? routeKey(s) : "";
        if (form == s.current()) {
            return new Card(form, State.CURRENT, route, 0);
        }
        State state = switch (s.reason()) {
            case "OK" -> State.AVAILABLE;
            case "COOLDOWN" -> State.COOLDOWN;
            case "MOON" -> State.MOON;
            case "GOLEM" -> State.GOLEM;
            default -> State.LOCKED;
        };
        return new Card(form, state, route, state == State.COOLDOWN ? (cooldownTicks + 19) / 20 : 0);
    }

    static String routeKey(FormStatePayload s) {
        String route = s.route();
        if (route.startsWith("rite:")) {
            return "rite." + route.substring(5);
        }
        if (route.startsWith("skill:")) {
            return "skill." + route.substring(route.lastIndexOf(':') + 1);
        }
        if (route.startsWith("evolution")) {
            return s.slow().isEmpty() ? "evolution" : "evolution_slow";
        }
        return route.equals("possession") ? "possession" : "none";
    }
}
