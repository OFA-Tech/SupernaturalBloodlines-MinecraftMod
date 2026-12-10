package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import org.junit.jupiter.api.Test;

class PieceHideTest {
    private static final List<String> PIECES = List.of("tail_fox", "beast_ears", "wolf_eyes", "wings_feathered");

    @Test
    void humanFormHides() {
        assertEquals(List.of("beast_ears", "wolf_eyes"), PieceHide.visible(PIECES, n -> n, Set.of("tail_fox", "wings_feathered"), Form.HUMAN));
    }

    @Test
    void defaultHumanFormShowsOnlyCatches() {
        assertEquals(List.of("wolf_eyes"), PieceHide.humanFormPieces(PIECES, n -> n, Set.of(), Set.of(), true));
    }

    @Test
    void shownPieceAppearsInHumanFormOfAHumanBodiedRace() {
        assertEquals(List.of("tail_fox", "wolf_eyes"), PieceHide.humanFormPieces(PIECES, n -> n, Set.of("tail_fox"), Set.of(), true));
    }

    @Test
    void hiddenBeatsShown() {
        assertEquals(List.of(), PieceHide.humanFormPieces(PIECES, n -> n, Set.of("tail_fox"), Set.of("tail_fox", "wolf_eyes"), true));
    }

    @Test
    void aCreatureBodiedRaceIgnoresShown() {
        assertEquals(List.of("wolf_eyes"), PieceHide.humanFormPieces(PIECES, n -> n, Set.of("tail_fox", "wings_feathered"), Set.of(), false));
    }

    @Test
    void offeredPiecesAreAllTrueFormPiecesOnlyForHumanBodiedRaces() {
        assertEquals(PIECES, PieceHide.offered(PIECES, n -> n, true));
        assertEquals(List.of("wolf_eyes"), PieceHide.offered(PIECES, n -> n, false));
    }

    @Test
    void trueFormIgnoresHidden() {
        assertEquals(PIECES, PieceHide.visible(PIECES, n -> n, Set.of("tail_fox", "beast_ears", "wolf_eyes", "wings_feathered"), Form.TRUE));
    }

    @Test
    void humanLikeAlwaysWornAreHideable() {
        assertTrue(PieceHide.applies(Form.HUMAN));
        assertFalse(PieceHide.applies(Form.TRUE));
        assertEquals(List.of(), PieceHide.visible(List.of("tail_fox"), n -> n, Set.of("tail_fox"), Form.HUMAN));
    }

    @Test
    void nothingHiddenChangesNothing() {
        assertEquals(PIECES, PieceHide.visible(PIECES, n -> n, Set.of(), Form.HUMAN));
    }

    @Test
    void sanitizeDropsUnknownAndCaps() {
        List<String> in = new ArrayList<>(PieceNames.ALL);
        in.add("not_a_piece");
        in.add("");
        in.add(null);
        Set<String> out = PieceHide.sanitize(in);
        assertFalse(out.contains("not_a_piece"));
        assertTrue(out.contains("tail_fox"));
        assertTrue(out.size() <= PieceHide.MAX);
        assertEquals(PieceNames.ALL.size() <= PieceHide.MAX ? PieceNames.ALL.size() : PieceHide.MAX, out.size());
    }

    @Test
    void theCapHoldsTheWholeCatalogue() {
        assertTrue(PieceNames.ALL.size() <= PieceHide.MAX, "a player could not hide every piece of a race");
    }
}
