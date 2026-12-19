package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.appearance.FormChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer;
import net.ofatech.supernaturalbloodlines.core.appearance.WolfFur;
import org.junit.jupiter.api.Test;

class WolfHumanPiecesTest {
    private static SlotChoice pick(String... pieces) {
        return new SlotChoice(Optional.of(List.of(pieces)), -1, 0, 0, 100, false, -1);
    }

    private static List<String> names(List<WolfHumanPieces.Piece> pieces) {
        return pieces.stream().map(WolfHumanPieces.Piece::name).toList();
    }

    /** Rule 1869 and the owner (2026-12-18): with no choice a werewolf in human form wears Werewolves' own ears and claws, drawn with Werewolves' texture of its preset. */
    @Test
    void theDefaultIsWerewolvesOwnEarsAndClaws() {
        for (int skin = 0; skin < 3; skin++) {
            assertEquals(List.of(new WolfHumanPieces.Piece("werewolves_ears", Tint.NONE), new WolfHumanPieces.Piece("werewolves_claws", Tint.NONE)),
                    WolfHumanPieces.pieces(skin, WolfFur.UNSET, FormChoices.EMPTY, false), "skin " + skin);
        }
        assertEquals(List.of("werewolves_ears", "werewolves_claws"), WolfHumanPieces.DEFAULTS);
        assertTrue(WolfHumanPieces.skinIndex(7) == 2 && WolfHumanPieces.skinIndex(-1) == 0, "an odd skin number is the nearest skin");
    }

    /** The Ears colour (Werewolves' presets and Custom) colours whichever ears and claws are worn: a Custom colour all of them, a preset our shapes in its colours. */
    @Test
    void theColourGoesOnWhicheverShapeIsWorn() {
        assertTrue(WolfHumanPieces.pieces(1, 0x8844CC, FormChoices.EMPTY, false).stream().allMatch(p -> Tint.rgb(p.tint()) == 0x8844CC && Tint.custom(p.tint())));
        FormChoices ours = new FormChoices(Map.of(Slot.WOLF_EARS, pick("werewolf_ears"), Slot.WOLF_CLAWS, pick("werewolf_claws_long"), Slot.WOLF_MARKS, pick("werewolf_sideburns")));
        assertEquals(List.of(new WolfHumanPieces.Piece("werewolf_ears", 0x390202), new WolfHumanPieces.Piece("werewolf_claws_long", 0x131519),
                new WolfHumanPieces.Piece("werewolf_sideburns", 0x390202)), WolfHumanPieces.pieces(2, WolfFur.UNSET, ours, false));
        assertTrue(WolfHumanPieces.pieces(0, 0x123456, ours, false).stream().allMatch(p -> Tint.custom(p.tint()) && Tint.rgb(p.tint()) == 0x123456));
    }

    @Test
    void eachWolfSlotIsItsOwnChoiceAndNoneHidesIt() {
        FormChoices human = new FormChoices(Map.of(Slot.WOLF_CLAWS, pick("werewolf_claws_rough"), Slot.WOLF_MOUTH, pick("werewolf_fangs"), Slot.WOLF_HEAD, pick("werewolf_brow")));
        assertEquals(List.of("werewolves_ears", "werewolf_claws_rough", "werewolf_fangs", "werewolf_brow"), names(WolfHumanPieces.pieces(0, WolfFur.UNSET, human, false)));
        assertEquals(List.of(), names(WolfHumanPieces.pieces(0, WolfFur.UNSET, new FormChoices(Map.of(Slot.WOLF_EARS, pick(), Slot.WOLF_CLAWS, pick())), false)));
    }

    /** The race's own Ears, Claws, Mouth, Head and Marks never reach the wolf, and the wolf's never reach the race (the owner: wolf tiles on the Werewolves tab only). */
    @Test
    void theRacesSlotsAndTheWolfsAreApart() {
        FormChoices human = new FormChoices(Map.of(Slot.EARS, pick("elf_ears_long"), Slot.CLAWS, pick("wolf_claws_long"), Slot.MOUTH, pick()));
        assertEquals(List.of("werewolves_ears", "werewolves_claws"), names(WolfHumanPieces.pieces(0, WolfFur.UNSET, human, false)));
        assertTrue(SlotOffer.tabs().stream().noneMatch(Slot::wolf), "Your race has no wolf slot tab");
        for (Slot s : Slot.values()) {
            if (!s.wolf()) {
                assertTrue(SlotCatalog.pieces(s).stream().noneMatch(WolfHumanPieces.ALL::contains), s + " offers a werewolf piece");
            }
        }
    }

    /** One fang set: a vampire kind's fangs are Vampirism's, so ours are never offered or drawn on it, and it has no Fangs tab. */
    @Test
    void aVampireKindNeverWearsOurFangs() {
        FormChoices human = new FormChoices(Map.of(Slot.WOLF_MOUTH, pick("werewolf_fangs")));
        assertTrue(!names(WolfHumanPieces.pieces(0, WolfFur.UNSET, human, true)).contains("werewolf_fangs"));
        assertEquals(List.of(Slot.WOLF_EARS, Slot.WOLF_CLAWS, Slot.WOLF_HEAD, Slot.WOLF_MARKS), WolfHumanPieces.tabs(true));
        assertEquals(WolfHumanPieces.TABS, WolfHumanPieces.tabs(false));
    }

    /** The Werewolves tab's tiles per slot: Werewolves' originals first (the default), ours after, each once. */
    @Test
    void theTilesOfEachSlot() {
        assertEquals(List.of("werewolves_ears", "werewolf_ears", "werewolf_ears_pointed"), WolfHumanPieces.offered(Slot.WOLF_EARS, false));
        assertEquals(List.of("werewolves_claws", "werewolf_claws", "werewolf_claws_long", "werewolf_claws_rough"), WolfHumanPieces.offered(Slot.WOLF_CLAWS, false));
        assertEquals(List.of("werewolf_fangs"), WolfHumanPieces.offered(Slot.WOLF_MOUTH, false));
        assertEquals(List.of("werewolf_brow"), WolfHumanPieces.offered(Slot.WOLF_HEAD, false));
        assertEquals(List.of("werewolf_sideburns"), WolfHumanPieces.offered(Slot.WOLF_MARKS, false));
        assertEquals(List.of(), WolfHumanPieces.offered(Slot.EARS, false), "a race slot offers no werewolf piece");
        assertEquals(Optional.of("werewolves_ears"), WolfHumanPieces.worn(Slot.WOLF_EARS, SlotChoice.DEFAULT, false));
        assertEquals(Optional.empty(), WolfHumanPieces.worn(Slot.WOLF_HEAD, SlotChoice.DEFAULT, false));
    }

    /** Looks saved by this branch's first build (werewolf pieces in the race's slots) move to the wolf slots on load; the race slot goes back to the race's own. */
    @Test
    void savedPicksFromTheFirstBuildMoveToTheWolfSlots() {
        int tint = SlotChoice.custom(0x886644);
        String saved = "{\"ears\":{\"pieces\":[\"werewolf_ears_pointed\"],\"tint\":" + tint + ",\"up\":2},"
                + "\"claws\":{\"pieces\":[\"werewolf_claws_long\",\"wolf_claws\"]},\"horns\":{\"pieces\":[\"horns_small\"]}}";
        FormChoices read = FormChoices.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(saved)).getOrThrow();
        assertEquals(new SlotChoice(Optional.of(List.of("werewolf_ears_pointed")), tint, 2, 0, 100, false), read.of(Slot.WOLF_EARS));
        assertEquals(new WolfHumanPieces.Piece("werewolf_ears_pointed", tint), WolfHumanPieces.pieces(0, WolfFur.UNSET, read, false).getFirst());
        assertEquals(SlotChoice.DEFAULT, read.of(Slot.EARS));
        assertEquals(pick("werewolf_claws_long"), read.of(Slot.WOLF_CLAWS));
        assertEquals(List.of("wolf_claws"), read.of(Slot.CLAWS).pieces().orElseThrow());
        assertEquals(pick("horns_small"), read.of(Slot.HORNS));
        FormChoices again = FormChoices.CODEC.parse(JsonOps.INSTANCE, FormChoices.CODEC.encodeStart(JsonOps.INSTANCE, read).getOrThrow()).getOrThrow();
        assertEquals(read, again, "a saved look of the wolf slots reads back the same");
    }

    @Test
    void thePiecesAreSlottedAndTheShowFeaturesStarred() {
        for (Slot slot : WolfHumanPieces.TABS) {
            assertTrue(slot.wolf());
            for (String n : WolfHumanPieces.offered(slot, false)) {
                assertEquals(Optional.of(slot), SlotCatalog.slotOf(n), n);
                assertTrue(PieceNames.ALL.contains(n), n);
            }
        }
        for (String n : List.of("werewolf_ears_pointed", "werewolf_fangs", "werewolf_brow", "werewolf_sideburns")) {
            assertTrue(ShowLooks.starred(n), n + " is a Teen Wolf feature: starred");
            assertTrue(!WolfHumanPieces.DEFAULTS.contains(n), n + " is never a default");
        }
        assertTrue(WolfHumanPieces.DEFAULTS.stream().noneMatch(ShowLooks::starred));
    }
}
