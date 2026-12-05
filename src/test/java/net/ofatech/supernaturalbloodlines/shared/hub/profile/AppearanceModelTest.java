package net.ofatech.supernaturalbloodlines.shared.hub.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.shared.hub.profile.AppearanceModel.Card;
import net.ofatech.supernaturalbloodlines.shared.hub.profile.AppearanceModel.State;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormStatePayload;
import org.junit.jupiter.api.Test;

class AppearanceModelTest {
    private static FormStatePayload state(Form current, boolean humanAvailable, String route, String slow, int cooldown, String reason) {
        return new FormStatePayload(true, "wolf", current, humanAvailable, route, slow, cooldown, reason);
    }

    @Test
    void currentCardIsMarked() {
        List<Card> cards = AppearanceModel.cards(state(Form.TRUE, true, "rite:moon_bound", "", 0, "OK"));
        assertEquals(List.of(Form.TRUE, Form.HUMAN), cards.stream().map(Card::form).toList());
        assertEquals(State.CURRENT, cards.get(0).state());
        assertEquals(State.AVAILABLE, cards.get(1).state());
        List<Card> human = AppearanceModel.cards(state(Form.HUMAN, true, "rite:moon_bound", "", 0, "OK"));
        assertEquals(State.AVAILABLE, human.get(0).state());
        assertEquals(State.CURRENT, human.get(1).state());
    }

    @Test
    void lockedHumanShowsItsRoute() {
        assertEquals("rite.moon_bound", AppearanceModel.cards(state(Form.TRUE, false, "rite:moon_bound", "", 0, "LOCKED")).get(1).routeKey());
        assertEquals(State.LOCKED, AppearanceModel.cards(state(Form.TRUE, false, "rite:moon_bound", "", 0, "LOCKED")).get(1).state());
        assertEquals("skill.beast_transformation", AppearanceModel.cards(state(Form.TRUE, false, "skill:tensura:beast_transformation", "", 0, "LOCKED")).get(1).routeKey());
        assertEquals("skill.humanification", AppearanceModel.cards(state(Form.TRUE, false, "skill:tensura_kumodesu:humanification", "", 0, "LOCKED")).get(1).routeKey());
        assertEquals("evolution", AppearanceModel.cards(state(Form.TRUE, false, "evolution:tensura:hobgoblin", "", 0, "NO_FORM")).get(1).routeKey());
        assertEquals("evolution_slow", AppearanceModel.cards(state(Form.TRUE, false, "evolution:tensura:hobgoblin", "second_shape", 0, "LOCKED")).get(1).routeKey());
        assertEquals("", AppearanceModel.cards(state(Form.TRUE, false, "rite:moon_bound", "", 0, "LOCKED")).get(0).routeKey(), "the true form needs no route");
    }

    @Test
    void cooldownShowsSecondsLeft() {
        Card human = AppearanceModel.cards(state(Form.TRUE, true, "rite:feast", "", 300, "COOLDOWN")).get(1);
        assertEquals(State.COOLDOWN, human.state());
        assertEquals(15, human.secondsLeft());
        assertEquals(1, AppearanceModel.cards(state(Form.TRUE, true, "rite:feast", "", 1, "COOLDOWN"), 1).get(1).secondsLeft(), "a tick left is a second");
        assertEquals(0, AppearanceModel.cards(state(Form.TRUE, true, "rite:feast", "", 300, "OK")).get(1).secondsLeft());
    }

    @Test
    void moonShowsMoon() {
        assertEquals(State.MOON, AppearanceModel.cards(state(Form.TRUE, true, "rite:moon_bound", "", 0, "MOON")).get(1).state());
    }

    @Test
    void golemFamilyShowsGolem() {
        List<Card> cards = AppearanceModel.cards(state(Form.TRUE, false, "possession", "", 0, "GOLEM"));
        assertEquals(State.GOLEM, cards.get(1).state());
        assertEquals("possession", cards.get(1).routeKey());
    }

    @Test
    void noFormsMeansNoCards() {
        assertTrue(AppearanceModel.cards(FormStatePayload.NONE).isEmpty());
    }

    @Test
    void theClientCountdownReplacesTheSentOne() {
        assertEquals(5, AppearanceModel.cards(state(Form.TRUE, true, "rite:feast", "", 600, "COOLDOWN"), 100).get(1).secondsLeft());
    }
}
