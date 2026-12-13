package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LookPresetTest {
    private static LookPreset full() {
        return new LookPreset("Night out", Set.of("tail_fox", "beast_ears"), Optional.of(new LookPreset.Vampire(2, 5, true)),
                Map.of("BEAST", new LookPreset.Wolf(1, 3, false), "HUMAN", new LookPreset.Wolf(0, 2, true)), Optional.of("baby=1"));
    }

    @Test
    void roundTripsThroughCodec() {
        var json = LookPreset.CODEC.encodeStart(JsonOps.INSTANCE, full()).getOrThrow();
        assertEquals(full(), LookPreset.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test
    void theFaceFitRidesInAPresetAndAnOldPresetWithoutOneIsAuto() {
        FaceFit fit = new FaceFit(1, -1, 2, 0, 3, 1, -2, 1);
        LookPreset withFace = new LookPreset("Low eyes", Set.of(), Optional.empty(), Map.of(), Optional.empty(), fit);
        var json = LookPreset.CODEC.encodeStart(JsonOps.INSTANCE, withFace).getOrThrow();
        assertEquals(withFace, LookPreset.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        assertEquals(fit, LookPreset.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().face());
        var old = new com.google.gson.JsonObject();
        old.addProperty("name", "Old");
        old.add("hidden", new com.google.gson.JsonArray());
        assertEquals(FaceFit.AUTO, LookPreset.CODEC.parse(JsonOps.INSTANCE, old).getOrThrow().face(), "a look saved before Face fit existed is automatic");
        assertEquals(FaceFit.AUTO, full().face());
    }

    @Test
    void theFaceFitIsCleanedAndOnlyAppliedWithThePiecesPart() {
        LookPreset wild = new LookPreset("x", Set.of(), Optional.empty(), Map.of(), Optional.empty(), new FaceFit(99, 0, 9, 0, 0, -99, 0, 0));
        assertEquals(new FaceFit(3, 0, 2, 0, 0, -3, 0, 0), wild.sanitized().face());
        assertEquals(wild.face(), wild.allowing(true, false, false, false).face());
        assertEquals(FaceFit.AUTO, wild.allowing(false, true, true, true).face(), "the pieces part is off: nothing of the face is applied");
    }

    @Test
    void aBookRoundTripsAndKeepsEmptySlots() {
        PresetBook book = PresetBook.EMPTY.with(1, full());
        var json = PresetBook.CODEC.encodeStart(JsonOps.INSTANCE, book).getOrThrow();
        PresetBook back = PresetBook.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(book, back);
        assertTrue(back.slot(0).isEmpty());
        assertEquals(full(), back.slot(1));
        assertEquals(PresetBook.SLOTS, back.slots().size());
    }

    @Test
    void aBookOfTheWrongLengthIsMended() {
        var json = PresetBook.CODEC.encodeStart(JsonOps.INSTANCE, PresetBook.EMPTY).getOrThrow();
        assertEquals(PresetBook.SLOTS, PresetBook.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().slots().size());
        assertEquals(PresetBook.SLOTS, new PresetBook(java.util.List.of(full())).slots().size());
        assertEquals(PresetBook.SLOTS, new PresetBook(java.util.Collections.nCopies(9, full())).slots().size());
    }

    @Test
    void oldPresetJsonWithoutLooksParses() {
        var old = new com.google.gson.JsonObject();
        old.addProperty("name", "a");
        var hidden = new com.google.gson.JsonArray();
        hidden.add("tail_fox");
        old.add("hidden", hidden);
        LookPreset p = LookPreset.CODEC.parse(JsonOps.INSTANCE, old).getOrThrow();
        assertEquals(LookChoices.EMPTY, p.looks());
        assertEquals(Set.of("tail_fox"), p.hidden());
    }

    @Test
    void looksRideInAPresetAndAreDroppedWithThePiecesPartOff() {
        LookChoices looks = LookChoices.EMPTY.with(net.ofatech.supernaturalbloodlines.core.raceform.Form.HUMAN, Slot.HORNS,
                new SlotChoice(Optional.of(java.util.List.of("horns_curved")), 2, 1, -1, 120, false));
        LookPreset p = new LookPreset("x", Set.of(), Optional.empty(), Map.of(), Optional.empty(), FaceFit.AUTO, looks);
        var json = LookPreset.CODEC.encodeStart(JsonOps.INSTANCE, p).getOrThrow();
        assertEquals(p, LookPreset.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        assertEquals(looks, p.allowing(true, false, false, false).looks());
        assertEquals(LookChoices.EMPTY, p.allowing(false, true, true, true).looks());
    }

    @Test
    void bookOfThreeBecomesTen() {
        assertEquals(10, new PresetBook(java.util.List.of(LookPreset.EMPTY, LookPreset.EMPTY, LookPreset.EMPTY)).slots().size());
        assertEquals(10, PresetBook.SLOTS);
    }

    @Test
    void nameIsClippedAndTrimmed() {
        assertEquals(LookPreset.MAX_NAME, LookPreset.cleanName("x".repeat(80)).length());
        assertEquals("a b", LookPreset.cleanName("  a b  "));
        assertEquals("", LookPreset.cleanName(null));
    }

    @Test
    void aSlotOutOfRangeIsRefused() {
        assertFalse(PresetBook.EMPTY.valid(-1));
        assertFalse(PresetBook.EMPTY.valid(PresetBook.SLOTS));
        assertTrue(PresetBook.EMPTY.valid(PresetBook.SLOTS - 1));
        assertEquals(PresetBook.EMPTY, PresetBook.EMPTY.with(PresetBook.SLOTS, full()));
    }

    @Test
    void applySkipsWhatTheModsLack() {
        LookPreset p = full().allowing(true, false, false, false);
        assertEquals(Set.of("tail_fox", "beast_ears"), p.hidden());
        assertTrue(p.vampire().isEmpty());
        assertTrue(p.wolf().isEmpty());
        assertTrue(p.mimicVariant().isEmpty());
        LookPreset q = full().allowing(false, true, true, true);
        assertTrue(q.hidden().isEmpty());
        assertTrue(q.vampire().isPresent());
        assertEquals(2, q.wolf().size());
        assertEquals(Optional.of("baby=1"), q.mimicVariant());
    }

    @Test
    void furRoundTripsAndOldPresetsWithoutItParseAsEmpty() {
        WolfFur fur = new WolfFur(0x8B4513, 0xA0522D, 0xD2691E);
        LookPreset withFur = new LookPreset("Furry", Set.of(), Optional.empty(), Map.of("BEAST", new LookPreset.Wolf(1, 2, false)),
                Optional.empty(), FaceFit.AUTO, LookChoices.EMPTY, Optional.of(fur));
        var json = LookPreset.CODEC.encodeStart(JsonOps.INSTANCE, withFur).getOrThrow();
        assertEquals(withFur, LookPreset.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        assertEquals(fur, LookPreset.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().fur().orElseThrow());
        var old = new com.google.gson.JsonObject();
        old.addProperty("name", "NoFur");
        old.add("hidden", new com.google.gson.JsonArray());
        assertTrue(LookPreset.CODEC.parse(JsonOps.INSTANCE, old).getOrThrow().fur().isEmpty(),
                "a look saved before fur existed has no fur");
    }

    @Test
    void furIsDroppedWhenWerewolvesIsOff() {
        WolfFur fur = new WolfFur(0x8B4513, 0xA0522D, 0xD2691E);
        LookPreset p = new LookPreset("x", Set.of(), Optional.empty(), Map.of(), Optional.empty(), FaceFit.AUTO, LookChoices.EMPTY, Optional.of(fur));
        assertTrue(p.allowing(true, true, true, true).fur().isPresent());
        assertTrue(p.allowing(true, true, false, true).fur().isEmpty(), "werewolves off: fur is dropped");
    }

    @Test
    void aClientCannotSmuggleUnknownPiecesOrCrazyNumbers() {
        LookPreset p = new LookPreset("x", Set.of("tail_fox", "evil"), Optional.of(new LookPreset.Vampire(-4, 9999, true)),
                Map.of("NONE", new LookPreset.Wolf(1, 1, true), "BEAST", new LookPreset.Wolf(-1, 99999, true)), Optional.empty());
        LookPreset clean = p.sanitized();
        assertEquals(Set.of("tail_fox"), clean.hidden());
        assertEquals(0, clean.vampire().get().fang());
        assertTrue(clean.vampire().get().eye() <= LookPreset.MAX_TYPE);
        assertEquals(Set.of("BEAST"), clean.wolf().keySet());
        assertEquals(0, clean.wolf().get("BEAST").skin());
    }
}
