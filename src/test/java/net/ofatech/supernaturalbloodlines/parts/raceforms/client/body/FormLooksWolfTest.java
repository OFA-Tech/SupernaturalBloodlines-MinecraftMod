package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.appearance.FormChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanPieces;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.PieceRef;
import org.junit.jupiter.api.Test;

class FormLooksWolfTest {
    @Test
    void theWolfLayerKeepsTheRaceHornsAndTheirFit() {
        var horns = new PieceRef("horns_small", 0x805843);
        var hornFit = new SlotChoice(Optional.of(List.of(horns.name())), -1, 2, 0, 90, true);
        var race = new FormLooks.Entry(null, List.of(horns), Optional.empty(), 0f, new FormChoices(Map.of(Slot.HORNS, hornFit)));
        var ears = new PieceRef(WolfHumanPieces.EARS, -1);
        var claws = new PieceRef(WolfHumanPieces.CLAWS, -1);
        var look = FormLooks.withWolfPieces(Optional.of(race), List.of(ears, claws), FormChoices.EMPTY).orElseThrow();
        assertEquals(List.of(horns, ears, claws), look.pieces());
        assertEquals(hornFit, look.choices().of(Slot.HORNS));
        assertEquals(Optional.of(race), FormLooks.withWolfPieces(Optional.of(race), List.of(), FormChoices.EMPTY));
    }
}
