package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.appearance.*;
import net.ofatech.supernaturalbloodlines.core.raceform.*;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.PieceModels;
import org.junit.jupiter.api.Test;

/** Batch 4E row 18: the angels. Only the Seraph has a confirmed feature (three pairs of white wings); Angel and Archangel have none, so they get nothing. */
class SeraphLooksTest {
    @Test
    void aSeraphStartsWithSixWingsAndKeepsTheRestOfItsLook() {
        for (String race : List.of("mysticism:seraph", "ascension:seraphim")) {
            var look = ShowLooks.reset(LookChoices.EMPTY, race, Form.TRUE).of(Form.TRUE);
            assertEquals(List.of("seraph_wings"), SlotOffer.chosenIn(look, Slot.WINGS), race);
            // the canon row is the six wings only: a new or Reset seraph drops the old halo, crown and flame aura (they stay offered as options)
            for (Slot slot : List.of(Slot.HEAD, Slot.AURA)) {
                assertTrue(look.of(slot).pieces().isPresent() && SlotOffer.chosenIn(look, slot).isEmpty(), race + " " + slot);
            }
        }
    }

    @Test
    void theWholeAngelTreeIsOfferedTheSixWingsButNoRankGetsANewDefault() {
        var tree = List.of("mysticism:lesser_angel|angel", "mysticism:greater_angel|angel", "mysticism:arch_angel|angel", "mysticism:cherub|angel", "mysticism:seraph|angel");
        var line = SlotOffer.treePieces(tree, (id, family) -> List.of(), List.of());
        assertEquals(List.of("seraph_wings", "seraph_wings_raised", "seraph_wings_folded"), SlotOffer.variants(Slot.WINGS, line, List.of()));
        for (String race : List.of("mysticism:lesser_angel", "mysticism:greater_angel", "mysticism:arch_angel", "ascension:angel", "ascension:archangel", "mysticism:cherub")) {
            assertTrue(ShowLooks.pieces(race).isEmpty() && ShowLooks.defaults(race, Form.TRUE).isEmpty(), race + ": no confirmed feature");
        }
    }

    @Test
    void sixWingsAreSixBonesOnTheBack() {
        for (String name : List.of("seraph_wings", "seraph_wings_raised", "seraph_wings_folded")) {
            var g = PieceModels.geometry(name);
            assertTrue(g.mounts().stream().allMatch(m -> m.attach().equals("body")), name);
            assertEquals(6, g.boneNames().stream().filter(b -> b.startsWith("wing_")).count(), name + ": three pairs");
        }
    }
}
