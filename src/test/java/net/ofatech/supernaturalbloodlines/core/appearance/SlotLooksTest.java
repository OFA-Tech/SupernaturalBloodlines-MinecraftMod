package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.raceform.Tint;
import org.junit.jupiter.api.Test;

class SlotLooksTest {
    private record P(String name, int tint) {
    }

    private static final List<P> ALL_ORC = List.of(new P("tusks", -1), new P("horns_large", 0x2a2036));

    private static List<P> resolve(List<P> today, FormChoices choices, Set<Slot> offered) {
        return SlotLooks.resolve(today, ALL_ORC, P::name, P::tint, P::new, choices, offered);
    }

    private static FormChoices choice(Slot slot, SlotChoice c) {
        return FormChoices.EMPTY.with(slot, c);
    }

    private static SlotChoice pieces(int tint, String... names) {
        return new SlotChoice(Optional.of(List.of(names)), tint, 0, 0, 100, false);
    }

    @Test
    void legacyHiddenAndShownUnchangedWithNoChoices() {
        List<P> today = List.of(new P("tusks", -1));
        assertEquals(today, resolve(today, FormChoices.EMPTY, Set.of(Slot.MOUTH)));
    }

    @Test
    void noneRemovesTheSlot() {
        assertEquals(List.of(), resolve(List.of(new P("tusks", -1)), choice(Slot.MOUTH, pieces(-1)), Set.of(Slot.MOUTH)));
    }

    @Test
    void explicitPieceReplacesAndTakesRaceTint() {
        assertEquals(List.of(new P("horns_large", 0x2a2036)), resolve(List.of(new P("horns_small", -1)), choice(Slot.HORNS, pieces(-1, "horns_large")), Set.of(Slot.HORNS)));
    }

    @Test
    void paletteTintOverridesRaceTint() {
        assertEquals(List.of(new P("horns_large", 0x8E1B22)), resolve(List.of(new P("horns_small", -1)), choice(Slot.HORNS, pieces(3, "horns_large")), Set.of(Slot.HORNS)));
    }

    @Test
    void pieceTheRaceDoesNotHaveIsUntinted() {
        assertEquals(List.of(new P("horns_curved", Tint.NONE)), resolve(List.of(), choice(Slot.HORNS, pieces(-1, "horns_curved")), Set.of(Slot.HORNS)));
    }

    @Test
    void defaultChoiceWithTintRecoloursTodaysPieces() {
        SlotChoice recolour = new SlotChoice(Optional.empty(), 2, 0, 0, 100, false);
        assertEquals(List.of(new P("tusks", 0x2B2B33)), resolve(List.of(new P("tusks", -1)), choice(Slot.MOUTH, recolour), Set.of(Slot.MOUTH)));
    }

    @Test
    void choiceForSlotNotOfferedIsIgnored() {
        List<P> today = List.of(new P("tusks", -1));
        assertEquals(today, resolve(today, choice(Slot.HORNS, pieces(-1, "horns_curved")), Set.of(Slot.MOUTH)));
    }

    @Test
    void otherSlotsAndPiecesWithoutSlotStayAndExplicitPiecesComeLast() {
        List<P> today = List.of(new P("tusks", -1), new P("horns_small", -1), new P("not_a_piece", 5));
        assertEquals(List.of(new P("tusks", -1), new P("not_a_piece", 5), new P("horns_small", Tint.NONE), new P("horns_large", 0x2a2036)),
                resolve(today, choice(Slot.HORNS, pieces(-1, "horns_large", "horns_small")), Set.of(Slot.MOUTH, Slot.HORNS)));
    }

    @Test
    void humanFormOffersEverySlotWithPieces() {
        Set<Slot> every = EnumSet.allOf(Slot.class);
        every.remove(Slot.HAIR);
        assertEquals(every, SlotLooks.offered(true, false));
        assertEquals(every, SlotLooks.offered(true, true));
    }

    @Test
    void trueFormWithPiecesOffersEverySlotWithPieces() {
        assertEquals(SlotLooks.offered(true, true), SlotLooks.offered(false, true));
        assertTrue(SlotLooks.offered(false, true).contains(Slot.HORNS));
    }

    @Test
    void trueFormWithBodyOffersNone() {
        assertEquals(Set.of(), SlotLooks.offered(false, false));
    }

    @Test
    void aChoiceInASlotTheRaceHasNoPiecesIsWornInHumanForm() {
        assertEquals(List.of(new P("horns_curved", Tint.NONE)), resolve(List.of(), choice(Slot.HORNS, pieces(-1, "horns_curved")), SlotLooks.offered(true, false)));
    }

    @Test
    void tilesStartWithRaceAndEndWithNone() {
        var t = SlotLooks.tiles(Slot.HORNS, List.of("horns_large"));
        assertEquals(SlotLooks.Kind.RACE, t.get(0).kind());
        assertEquals(SlotLooks.Kind.NONE, t.get(t.size() - 1).kind());
        assertEquals(6, t.size());
        assertEquals(SlotLooks.Kind.PIECE, SlotLooks.tiles(Slot.HORNS, List.of()).get(0).kind());
    }

    @Test
    void choiceForKeepsFit() {
        SlotChoice current = new SlotChoice(Optional.empty(), 4, 3, -2, 120, true);
        assertEquals(new SlotChoice(Optional.of(List.of("horns_large")), 4, 3, -2, 120, true), SlotLooks.choiceFor(new SlotLooks.Tile(SlotLooks.Kind.PIECE, "horns_large"), current));
        assertEquals(new SlotChoice(Optional.of(List.of()), 4, 3, -2, 120, true), SlotLooks.choiceFor(new SlotLooks.Tile(SlotLooks.Kind.NONE, ""), current));
        assertEquals(current, SlotLooks.choiceFor(new SlotLooks.Tile(SlotLooks.Kind.RACE, ""), new SlotChoice(Optional.of(List.of("tusks")), 4, 3, -2, 120, true)));
    }
}
