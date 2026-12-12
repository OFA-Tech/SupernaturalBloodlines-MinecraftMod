package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowData;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import org.junit.jupiter.api.Test;

/** The show races are data: the file is consistent, and a race is added by a line of it. */
class ShowDataTest {
    @Test
    void everyPieceOfTheFileIsInTheCatalogAndEveryRaceNamesAKnownShowAndKnownPieces() {
        ShowData data = ShowData.get();
        data.pieces().forEach((name, piece) -> {
            assertTrue(PieceNames.ALL.contains(name), name + " is a piece");
            assertEquals(piece.slot(), SlotCatalog.slotOf(name).orElseThrow(), name + " is in the slot the file says");
        });
        data.shows().forEach((id, list) -> list.forEach(p -> assertTrue(data.pieces().containsKey(p) || SlotCatalog.slotOf(p).isPresent() || p.equals("storm_drake"),
                id + " lists " + p + ", which is no piece")));
        data.races().forEach((race, r) -> {
            for (Form form : Form.values()) {
                for (String p : r.of(form).set()) {
                    assertTrue(SlotCatalog.slotOf(p).isPresent(), race + " starts from " + p + ", which is in no slot");
                }
            }
        });
    }

    @Test
    void everyBodyOfTheFileIsAModelAndInTheBodySlot() {
        ShowData.get().bodies().forEach((family, b) -> b.names().forEach(n -> {
            assertTrue(PieceNames.MODELS.contains(n), n + " is a model");
            assertEquals(Slot.BODY, SlotCatalog.slotOf(n).orElseThrow(), n);
            assertTrue(PieceNames.BODY_VARIANTS.get(family).contains(n));
        }));
    }

    @Test
    void aRaceIsAddedByALineOfTheFile() {
        String extra = """
                {"dragons":[],"drake":{},"bodies":{},
                 "pieces":{"made_up_horns":{"slot":"HORNS","onTop":true,"palette":[1,2]}},
                 "shows":{"made_up":["made_up_horns"]},
                 "races":{"x:made_up_race":{"show":"made_up","defaults":{"TRUE":{"set":["made_up_horns"],"clear":["SKIN"]}}}}}
                """;
        ShowData data = ShowData.parse(extra);
        assertEquals(List.of("made_up_horns"), data.show("made_up"));
        assertEquals(List.of("made_up_horns"), data.race("x:made_up_race").orElseThrow().of(Form.TRUE).set());
        assertEquals(List.of(Slot.SKIN), data.race("x:made_up_race").orElseThrow().of(Form.TRUE).clear());
        assertEquals(List.of(), data.race("x:made_up_race").orElseThrow().of(Form.HUMAN).set());
        assertEquals(List.of(1, 2), data.pieces().get("made_up_horns").palette());
        assertTrue(data.race("x:other").isEmpty());
    }

    @Test
    void aRaceWithAnUnknownShowIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> ShowData.parse("""
                {"dragons":[],"drake":{},"bodies":{},"pieces":{},"shows":{},"races":{"a:b":{"show":"nope"}}}"""));
    }
}
