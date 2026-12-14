package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.core.appearance.FormChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import org.junit.jupiter.api.Test;

/** What the gallery offers a Lizardman, from the real looks.json and the evolution tree the server really read for it (the GameTest RaceTreeGameTests logs it). */
class SlotOfferTest {
    /** Tensura's Lizardman tree: itself, Dragonewt, True Dragonewt and (by awakening) Divine Dragon. Races merged in by Mysticism would be added after these. */
    private static final List<String> LIZARDMAN_TREE = List.of("tensura:lizardman|lizardman", "tensura:dragonewt|evolved", "tensura:true_dragonewt|evolved", "tensura:divine_dragon|dragon");

    private static LookAssets.Looks looks() throws IOException {
        return LookAssets.parse(Files.readString(SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines/race_forms/looks.json"), StandardCharsets.UTF_8));
    }

    private static List<String> lizardmanPieces(LookAssets.Looks looks) {
        return SlotOffer.treePieces(LIZARDMAN_TREE, (race, family) -> LookAssets.piecesOf(looks, race, family), List.of());
    }

    @Test
    void theLizardmanTreeOffersHornsTailSkinWingsAndHead() throws IOException {
        List<String> tree = lizardmanPieces(looks());
        List<Slot> open = SlotOffer.openTabs(tree, FormChoices.EMPTY);
        assertTrue(open.containsAll(List.of(Slot.HORNS, Slot.TAIL, Slot.SKIN, Slot.WINGS, Slot.HEAD)), "open: " + open);
        assertEquals(List.of("horns_small", "horns_large", "gabiru_horns", "gabiru_horns_long", "gabiru_horns_curved", "souka_horns", "souka_horns_short", "souka_horns_swept"), SlotOffer.variants(Slot.HORNS, tree, List.of()));
        assertEquals(List.of("tail_lizard"), SlotOffer.variants(Slot.TAIL, tree, List.of()));
        assertEquals(List.of("wings_leather", "gabiru_wings", "gabiru_wings_small", "gabiru_wings_swept", "souka_wings", "souka_wings_small", "souka_wings_swept"), SlotOffer.variants(Slot.WINGS, tree, List.of()));
    }

    @Test
    void whatNoRaceOfTheTreeWearsIsLocked() throws IOException {
        List<Slot> open = SlotOffer.openTabs(lizardmanPieces(looks()), FormChoices.EMPTY);
        // Divine Dragon is a True Dragon (owner ruling): its human-form eyes and marks are offered too, so Eyes and Marks are open for the whole tree
        for (Slot locked : List.of(Slot.MOUTH, Slot.AURA)) {
            assertFalse(open.contains(locked), locked + " should be locked: " + open);
        }
        // the Dragonewt's human-form ear fins and scale skirt (owner 2026-12-14) open Ears and Lower body for its line
        List<String> tree = lizardmanPieces(looks());
        assertEquals(List.of("dnewt_fins_swept", "dnewt_fins_frilled", "dnewt_fins_short"), SlotOffer.variants(Slot.EARS, tree, List.of()));
        assertEquals(List.of("dnewt_skirt"), SlotOffer.variants(Slot.LOWER, tree, List.of()));
    }

    @Test
    void aLockedSlotStaysOpenForAPieceThePlayerStillWears() throws IOException {
        List<String> tree = lizardmanPieces(looks());
        FormChoices tusks = FormChoices.EMPTY.with(Slot.MOUTH, new SlotChoice(Optional.of(List.of("tusks")), -1, 0, 0, 100, false));
        assertTrue(SlotOffer.openTabs(tree, tusks).contains(Slot.MOUTH));
        assertEquals(List.of("tusks"), SlotOffer.variants(Slot.MOUTH, tree, SlotOffer.chosenIn(tusks, Slot.MOUTH)));
        assertEquals(SlotLooks.Kind.NONE, SlotLooks.tiles(List.of(), SlotOffer.variants(Slot.MOUTH, tree, List.of("tusks"))).get(1).kind(), "None is there to take it off");
    }

    @Test
    void aTrueFormDrawnAsABodyOfOursOffersNoPieceSlotButTheBodyOne() {
        List<Slot> open = List.of(Slot.BODY, Slot.HAIR, Slot.WINGS);
        assertEquals(List.of(Slot.BODY), SlotOffer.drawable(open, true));
        assertEquals(List.of(), SlotOffer.drawable(List.of(Slot.HAIR, Slot.WINGS), true), "a chimera or a golem: no slot is live");
        assertEquals(open, SlotOffer.drawable(open, false));
    }

    @Test
    void aTreeEntryIsReadAsRaceAndFamily() {
        assertEquals("tensura:dragonewt", SlotOffer.raceOf("tensura:dragonewt|evolved"));
        assertEquals("evolved", SlotOffer.familyOf("tensura:dragonewt|evolved"));
        assertEquals("", SlotOffer.familyOf("tensura:elf|"));
    }

    @Test
    void aTreeWithAnotherBranchOffersItsPieces() throws IOException {
        LookAssets.Looks looks = looks();
        List<String> wider = new java.util.ArrayList<>(LIZARDMAN_TREE);
        wider.add("tensura:elf|");
        List<String> pieces = SlotOffer.treePieces(wider, (race, family) -> LookAssets.piecesOf(looks, race, family), List.of());
        assertTrue(SlotOffer.open(Slot.EARS, pieces, List.of()), "the elf branch brings pointed ears");
    }
}
