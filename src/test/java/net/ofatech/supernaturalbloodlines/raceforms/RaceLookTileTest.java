package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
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

    /** Owner 2026-12-14: the Dragonewt's ear fins and scale skirt are options for its human form: no star, no default, a Reset gives neither, so no look changes. */
    @Test
    void aDragonewtsFinsAndSkirtAreOptionsAndNoDefault() {
        Map<Slot, List<String>> pieces = Map.of(Slot.EARS, List.of("dnewt_fins_swept", "dnewt_fins_frilled", "dnewt_fins_short"), Slot.LOWER, List.of("dnewt_skirt"));
        for (String race : List.of("tensura:dragonewt", "tensura:true_dragonewt")) {
            for (Form form : Form.values()) {
                pieces.forEach((slot, names) -> {
                    String star = ShowLooks.star(race, form, slot);
                    assertEquals("", star, race + " has a " + slot + " default");
                    assertEquals("", ShowLooks.showStar(race, slot, star, names), race + " stars a " + slot + " piece");
                    assertTrue(ShowLooks.reset(LookChoices.EMPTY, race, form).of(form).of(slot).pieces().orElse(List.of()).isEmpty(), race + " resets to a " + slot + " piece");
                });
            }
            assertTrue(ShowLooks.pieces(race).containsAll(pieces.values().stream().flatMap(List::stream).toList()), race + " is not offered them");
        }
    }

    /** Owner 2026-12-13: the dwarf beards are generic options, not a race default nor a character's feature: no star, no "Race look", and a Reset gives no beard. */
    @Test
    void aDwarfsBeardSlotHasNoStarAndResetGivesNoBeard() {
        List<String> beards = List.of("dwarf_beard_full", "dwarf_beard_braided", "dwarf_beard_short");
        for (String race : List.of("tensura:dwarf", "tensura:divine_dwarf", "tensurahorizons:runeforged_dwarf")) {
            for (Form form : Form.values()) {
                String star = ShowLooks.star(race, form, Slot.MOUTH);
                assertEquals("", star, race + " has a beard default");
                assertEquals("", ShowLooks.showStar(race, Slot.MOUTH, star, beards), race + " stars a beard");
                assertFalse(ShowLooks.resetsToNone(race, form, Slot.MOUTH), race + " clears the Mouth slot");
                assertTrue(ShowLooks.reset(LookChoices.EMPTY, race, form).of(form).of(Slot.MOUTH).pieces().orElse(List.of()).isEmpty(), race + " resets to a beard");
                var tiles = SlotLooks.raceTiles(Slot.MOUTH, false, star, false, List.of(), beards);
                assertTrue(tiles.stream().noneMatch(t -> t.kind() == Kind.RACE), "no Race look tile");
                assertFalse(SlotLooks.givesLook(tiles, star, false), "the tip must not claim a race look");
            }
        }
        beards.forEach(b -> assertFalse(ShowLooks.starred(b), b + " is starred"));
        // a show character's slot keeps its star: the first show piece of a slot with no default
        assertEquals("hinata_eyes", ShowLooks.showStar("tensura:human_saint", Slot.EYES, "", List.of("hinata_eyes", "hinata_eyes_sharp")));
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
