package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.appearance.*;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotLooks.Kind;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotLooks.Tile;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import org.junit.jupiter.api.Test;

/** The starred "Race look" tile of a slot is exactly what "Reset to race default" gives there (4E round 2). */
class RaceLookTileTest {
    private static final Tile NONE = new Tile(Kind.NONE, "");

    @Test
    void aSlotTheDefaultsClearWithNothingInItResetsToNone() {
        assertTrue(ShowLooks.resetsToNone("mysticism:seraph", Form.TRUE, Slot.HEAD));
        assertTrue(ShowLooks.resetsToNone("mysticism:seraph", Form.TRUE, Slot.AURA));
        assertTrue(ShowLooks.resetsToNone("ascension:seraphim", Form.TRUE, Slot.HEAD));
        assertTrue(ShowLooks.resetsToNone("tensura:harpy", Form.HUMAN, Slot.TAIL));
        assertTrue(ShowLooks.resetsToNone("tensura:harpy_queen", Form.HUMAN, Slot.HEAD));
        assertTrue(ShowLooks.resetsToNone("tensura:kijin", Form.HUMAN, Slot.SKIN));
        assertTrue(ShowLooks.resetsToNone("mysticism:true_dragonoid", Form.TRUE, Slot.TAIL));
        assertTrue(ShowLooks.resetsToNone("tensura:human_saint", Form.HUMAN, Slot.HEAD));
    }

    @Test
    void aSlotTheDefaultsFillOrLeaveAloneIsNotNone() {
        assertFalse(ShowLooks.resetsToNone("mysticism:seraph", Form.TRUE, Slot.WINGS), "the default's own piece is there");
        assertFalse(ShowLooks.resetsToNone("mysticism:seraph", Form.TRUE, Slot.TAIL), "not cleared: the old look stays");
        assertFalse(ShowLooks.resetsToNone("mysticism:seraph", Form.HUMAN, Slot.HEAD), "the other form has no clear");
        assertFalse(ShowLooks.resetsToNone("tensura:lizardman", Form.TRUE, Slot.HEAD));
    }

    @Test
    void aSeraphsHeadStartsWithAStarredNoneAndOneHaloTile() {
        var tiles = SlotLooks.raceTiles(Slot.HEAD, false, "", true, List.of("halo", "crown"), List.of("halo", "crown"));
        assertEquals(NONE, tiles.getFirst(), "None is the race look: the first tile");
        assertEquals(1, tiles.stream().filter(t -> t.kind() == Kind.PIECE && t.piece().equals("halo")).count(), "one Halo tile, plain");
        assertTrue(tiles.stream().noneMatch(t -> t.kind() == Kind.RACE), "no tile claims the old look as the race's");
        assertEquals(1, tiles.stream().filter(t -> t.kind() == Kind.NONE).count());
    }

    @Test
    void aSlotTheDefaultsFillStartsWithTheirPieceAndTheOldLookIsNotARaceTile() {
        var tiles = SlotLooks.raceTiles(Slot.WINGS, false, "seraph_wings", false, List.of("wings_feathered"), List.of("wings_feathered", "seraph_wings", "seraph_wings_raised"));
        assertEquals(new Tile(Kind.PIECE, "seraph_wings"), tiles.getFirst());
        assertEquals(NONE, tiles.getLast());
        assertEquals(1, tiles.stream().filter(t -> t.piece().equals("seraph_wings")).count());
        assertTrue(tiles.stream().noneMatch(t -> t.kind() == Kind.RACE));
    }

    @Test
    void aSlotTheRaceHasNoLookInIsNotCalledTheRacesAndHasNoRaceLookTile() {
        // a Harpy Queen's Hair: nothing worn, nothing reset, so the first tile is only the first option
        var hair = SlotLooks.raceTiles(Slot.HAIR, false, "", false, List.of(), List.of("hair_gold", "hair_cream"));
        assertEquals(new Tile(Kind.PIECE, "hair_gold"), hair.getFirst());
        assertTrue(hair.stream().noneMatch(t -> t.kind() == Kind.RACE));
        assertFalse(SlotLooks.givesLook(hair, "", false), "the tip must not claim a race look here");
        assertFalse(ShowLooks.resetsToNone("tensura:harpy_queen", Form.HUMAN, Slot.HAIR));
        assertTrue(ShowLooks.defaults("tensura:harpy_queen", Form.HUMAN).stream().noneMatch(n -> SlotCatalog.slotOf(n).orElse(null) == Slot.HAIR));
    }

    @Test
    void theTipMayClaimARaceLookOnlyWhereTheRaceSetsClearsOrWearsOne() {
        assertTrue(SlotLooks.givesLook(SlotLooks.raceTiles(Slot.HEAD, false, "", true, List.of("halo"), List.of("halo", "crown")), "", true), "cleared: None is the race look");
        assertTrue(SlotLooks.givesLook(SlotLooks.raceTiles(Slot.WINGS, false, "seraph_wings", false, List.of(), List.of("seraph_wings")), "seraph_wings", false), "a default's piece");
        assertTrue(SlotLooks.givesLook(SlotLooks.raceTiles(Slot.HEAD, false, "", false, List.of("halo"), List.of("halo", "crown")), "", false), "the race's own look tile");
    }

    @Test
    void aRaceWithNoDefaultInTheSlotKeepsItsOwnLookTileFirst() {
        var tiles = SlotLooks.raceTiles(Slot.HEAD, false, "", false, List.of("halo"), List.of("halo", "crown"));
        assertEquals(new Tile(Kind.RACE, ""), tiles.getFirst());
        assertEquals(NONE, tiles.getLast());
    }
}
