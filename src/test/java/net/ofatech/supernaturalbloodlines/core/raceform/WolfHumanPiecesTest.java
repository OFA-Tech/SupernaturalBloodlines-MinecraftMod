package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.appearance.FormChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.appearance.WolfFur;
import org.junit.jupiter.api.Test;

class WolfHumanPiecesTest {
    private static SlotChoice pick(String... pieces) {
        return new SlotChoice(Optional.of(List.of(pieces)), -1, 0, 0, 100, false, -1);
    }

    private static List<String> names(List<WolfHumanPieces.Piece> pieces) {
        return pieces.stream().map(WolfHumanPieces.Piece::name).toList();
    }

    /** Rule 1869: with no choice, a werewolf in human form wears ears and claws in the colours of the Werewolves preset it had (its ears-and-claws texture). */
    @Test
    void theDefaultIsEarsAndClawsInTheSkinsColours() {
        int[] ears = {0x301A10, 0x161A1A, 0x390202};
        int[] claws = {0x131519, 0x0F1212, 0x131519};
        for (int skin = 0; skin < ears.length; skin++) {
            List<WolfHumanPieces.Piece> drawn = WolfHumanPieces.pieces(skin, WolfFur.UNSET, FormChoices.EMPTY, false);
            assertEquals(List.of(new WolfHumanPieces.Piece("werewolf_ears", ears[skin]), new WolfHumanPieces.Piece("werewolf_claws", claws[skin])), drawn, "skin " + skin);
        }
        assertTrue(WolfHumanPieces.earColour(7) == WolfHumanPieces.earColour(2) && WolfHumanPieces.earColour(-1) == WolfHumanPieces.earColour(0), "an odd skin number is the nearest skin");
    }

    /** The Ears colour tab (a custom colour) recolours both, as it recoloured Werewolves' whole texture. */
    @Test
    void theEarsColourRecoloursEarsAndClaws() {
        List<WolfHumanPieces.Piece> drawn = WolfHumanPieces.pieces(1, 0x8844CC, FormChoices.EMPTY, false);
        assertTrue(drawn.stream().allMatch(p -> Tint.rgb(p.tint()) == 0x8844CC && Tint.custom(p.tint())), drawn.toString());
    }

    @Test
    void aWolfChoiceInASlotReplacesThatSlotOnly() {
        FormChoices human = new FormChoices(Map.of(Slot.CLAWS, pick("werewolf_claws_long"), Slot.MOUTH, pick("werewolf_fangs"), Slot.HEAD, pick("werewolf_brow"),
                Slot.MARKS, pick("werewolf_sideburns")));
        List<String> drawn = names(WolfHumanPieces.pieces(0, WolfFur.UNSET, human, false));
        assertEquals(List.of("werewolf_ears", "werewolf_claws_long", "werewolf_fangs", "werewolf_brow", "werewolf_sideburns").stream().sorted().toList(), drawn.stream().sorted().toList());
        assertEquals(List.of(), names(WolfHumanPieces.pieces(0, WolfFur.UNSET, new FormChoices(Map.of(Slot.EARS, pick(), Slot.CLAWS, pick())), false)), "None hides them");
    }

    /** The race's own pick in a shared slot (an elf's ears) is not a werewolf piece: the werewolf default stands there, and no race piece is drawn on the wolf. */
    @Test
    void aRacePickInASharedSlotLeavesTheWolfDefault() {
        FormChoices human = new FormChoices(Map.of(Slot.EARS, pick("elf_ears_long"), Slot.CLAWS, pick("wolf_claws_long")));
        assertEquals(List.of("werewolf_ears", "werewolf_claws"), names(WolfHumanPieces.pieces(0, WolfFur.UNSET, human, false)));
    }

    /** One fang set: a vampire kind's fangs are Vampirism's, so ours are never drawn on it. */
    @Test
    void aVampireKindNeverWearsOurFangs() {
        FormChoices human = new FormChoices(Map.of(Slot.MOUTH, pick("werewolf_fangs")));
        assertTrue(!names(WolfHumanPieces.pieces(0, WolfFur.UNSET, human, true)).contains("werewolf_fangs"));
        assertTrue(!WolfHumanPieces.offered(Slot.MOUTH, true).contains("werewolf_fangs") && WolfHumanPieces.offered(Slot.MOUTH, false).contains("werewolf_fangs"));
    }

    /** Out of Werewolves' human form a werewolf choice means nothing: the slot is the race's own again, every other choice is kept. */
    @Test
    void outOfTheWolfFormAWolfChoiceIsTheRaceDefault() {
        SlotChoice horns = pick("horns_small");
        FormChoices human = new FormChoices(Map.of(Slot.EARS, pick("werewolf_ears_pointed"), Slot.HORNS, horns));
        FormChoices race = WolfHumanPieces.withoutWolf(human);
        assertEquals(SlotChoice.DEFAULT, race.of(Slot.EARS));
        assertEquals(horns, race.of(Slot.HORNS));
        assertEquals(FormChoices.EMPTY, WolfHumanPieces.withoutWolf(FormChoices.EMPTY));
    }

    /** Every werewolf piece is in the show data with its slot; the Teen Wolf features are starred options, never a default (rule 1869, owner 2026-12-12). */
    @Test
    void aMixedChoiceDoesNotLeakWolfPiecesOntoTheRace() {
        SlotChoice mixed = pick("werewolf_ears_pointed", "elf_ears_long").withTint(SlotChoice.custom(0x8D592B));
        FormChoices human = new FormChoices(Map.of(Slot.EARS, mixed));
        assertEquals(pick("elf_ears_long").withTint(mixed.tint()), WolfHumanPieces.withoutWolf(human).of(Slot.EARS));
    }

    @Test
    void thePiecesAreSlottedAndTheShowFeaturesStarred() {
        for (Slot slot : WolfHumanPieces.SLOTS) {
            for (String n : WolfHumanPieces.offered(slot, false)) {
                assertEquals(Optional.of(slot), SlotCatalog.slotOf(n), n);
                assertTrue(PieceNames.ALL.contains(n), n);
            }
        }
        for (String n : List.of("werewolf_ears_pointed", "werewolf_fangs", "werewolf_brow", "werewolf_sideburns")) {
            assertTrue(ShowLooks.starred(n), n + " is a Teen Wolf feature: starred");
            assertTrue(!WolfHumanPieces.DEFAULTS.contains(n), n + " is never a default");
        }
        assertTrue(!ShowLooks.starred("werewolf_ears") && !ShowLooks.starred("werewolf_claws"));
    }
}
