package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride;
import net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride.Spec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class PreviewOverrideTest {
    private final UUID id = UUID.randomUUID();
    private final FormView real = new FormView("wolf", Form.TRUE, Optional.empty());

    @AfterEach
    void reset() {
        PreviewOverride.clearAll();
    }

    @Test
    void noOverrideIsTheTruth() {
        assertEquals(real, PreviewOverride.view(id, real));
        assertEquals(Optional.empty(), PreviewOverride.race(id));
    }

    @Test
    void aFormOverrideKeepsTheRealFamily() {
        PreviewOverride.set(id, Spec.form(Form.HUMAN));
        assertEquals(new FormView("wolf", Form.HUMAN, Optional.empty()), PreviewOverride.view(id, real));
    }

    @Test
    void aFamilyOverrideReplacesTheRealOne() {
        PreviewOverride.set(id, new Spec(Optional.of("fox"), Optional.of("tensura:kitsune"), Optional.of(Form.TRUE)));
        assertEquals(new FormView("fox", Form.TRUE, Optional.empty()), PreviewOverride.view(id, FormView.NONE));
        assertEquals(Optional.of("tensura:kitsune"), PreviewOverride.race(id));
    }

    @Test
    void anEmptyFamilyDrawsTheHumanLikeRace() {
        PreviewOverride.set(id, new Spec(Optional.of(""), Optional.of("tensura:elf"), Optional.empty()));
        assertEquals(FormView.NONE, PreviewOverride.view(id, real));
    }

    @Test
    void anotherPlayerIsNotAffected() {
        PreviewOverride.set(id, Spec.form(Form.HUMAN));
        assertEquals(real, PreviewOverride.view(UUID.randomUUID(), real));
    }

    @Test
    void hoverOverridesOneSlotThenClears() {
        LookChoices saved = LookChoices.EMPTY.with(Form.HUMAN, Slot.EARS, new SlotChoice(Optional.of(List.of()), -1, 0, 0, 100, false));
        SlotChoice horns = new SlotChoice(Optional.of(List.of("horns_curved")), -1, 0, 0, 100, false);
        PreviewOverride.hover(id, Form.HUMAN, Slot.HORNS, horns);
        FormChoices shown = PreviewOverride.choices(id, Form.HUMAN, saved);
        assertEquals(horns, shown.of(Slot.HORNS));
        assertEquals(saved.of(Form.HUMAN).of(Slot.EARS), shown.of(Slot.EARS));
        assertEquals(saved.of(Form.TRUE), PreviewOverride.choices(id, Form.TRUE, saved));
        PreviewOverride.clearHover(id);
        FormChoices after = PreviewOverride.choices(id, Form.HUMAN, saved);
        assertEquals(SlotChoice.DEFAULT, after.of(Slot.HORNS));
        assertEquals(saved.of(Form.HUMAN), after);
    }

    @Test
    void clearingRestoresTheTruth() {
        PreviewOverride.set(id, Spec.form(Form.HUMAN));
        PreviewOverride.clear(id);
        assertEquals(real, PreviewOverride.view(id, real));
    }
}
