package net.ofatech.supernaturalbloodlines.core.bloodline;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RipperStateTest {
    private static final RipperState FULL = new RipperState(true, true, true, true, 123L);

    private static BloodlineState decode(String json) {
        return BloodlineState.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    @Test
    void codecRoundTripKeepsEveryField() {
        JsonElement json = RipperState.CODEC.encodeStart(JsonOps.INSTANCE, FULL).getOrThrow();
        assertEquals(FULL, RipperState.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        RipperState noSire = FULL.withSireRolled(false);
        assertEquals(noSire, RipperState.CODEC.parse(JsonOps.INSTANCE, RipperState.CODEC.encodeStart(JsonOps.INSTANCE, noSire).getOrThrow()).getOrThrow());
    }

    @Test
    void anEmptyTagDecodesToNone() {
        assertEquals(RipperState.NONE, RipperState.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).getOrThrow());
    }

    @Test
    void bloodlineStateRoundTripKeepsTheRipperAndAnOldSaveLoadsAsNone() {
        BloodlineState s = BloodlineState.NONE.toBuilder().ripper(new RipperState(true, true, true, true, 123L)).build();
        JsonElement json = BloodlineState.CODEC.encodeStart(JsonOps.INSTANCE, s).getOrThrow();
        assertEquals(s, BloodlineState.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        BloodlineState old = decode("{\"species\":\"AUGUSTINE\"}");
        assertEquals(RipperState.NONE, old.ripper());
        assertTrue(old.revealedGenes().isEmpty());
    }

    @Test
    void negativeAnimalSinceIsClamped() {
        assertEquals(0L, new RipperState(true, true, true, false, -5L).animalSince());
    }

    @Test
    void aNullRipperBecomesNone() {
        assertEquals(RipperState.NONE, BloodlineState.NONE.toBuilder().ripper(null).build().ripper());
    }

    @Test
    void withersChangeOnlyTheirField() {
        RipperState s = RipperState.NONE.withGene(true).withRolled(true).withAwake(true).withSireRolled(true).withAnimalSince(9L);
        assertEquals(new RipperState(true, true, true, true, 9L), s);
        assertEquals(new RipperState(true, true, false, true, 9L), s.withAwake(false));
    }

    /** A save from before the Ripper was a gene kept "known" inside the Ripper's data; that is now the discovered set, and nothing else. */
    @Test
    void aSavedKnownRipperIsDiscoveredNowAndTheFlagIsGone() {
        BloodlineState s = decode("{\"ripper\":{\"gene\":true,\"rolled\":true,\"awake\":true,\"known\":true,\"animal_since\":40}}");
        assertTrue(s.revealedGenes().contains(Genes.RIPPER), "a Ripper who knew stays one who knows");
        assertEquals(new RipperState(true, true, true, true, 40L), s.ripper(), "an old roll is never rolled again for the sire");
        JsonElement out = BloodlineState.CODEC.encodeStart(JsonOps.INSTANCE, s).getOrThrow();
        assertFalse(out.toString().contains("\"known\""), "the old flag is written no more: " + out);
        assertEquals(s, BloodlineState.CODEC.parse(JsonOps.INSTANCE, out).getOrThrow());
    }

    @Test
    void anOldRipperWhoDidNotKnowStaysUndiscoveredAndAnOldRollIsNotReRolledForTheSire() {
        BloodlineState rolledNo = decode("{\"ripper\":{\"gene\":false,\"rolled\":true}}");
        assertTrue(rolledNo.revealedGenes().isEmpty());
        assertTrue(rolledNo.ripper().sireRolled(), "a vampire already rolled keeps the roll");
        BloodlineState never = decode("{\"ripper\":{}}");
        assertFalse(never.ripper().rolled() || never.ripper().sireRolled(), "never rolled: rolled at the next login");
        BloodlineState alsoKnown = decode("{\"revealed_genes\":[\"werewolf\"],\"ripper\":{\"gene\":true,\"rolled\":true,\"known\":true}}");
        assertEquals(java.util.Set.of(Genes.WEREWOLF, Genes.RIPPER), alsoKnown.revealedGenes(), "folded into what was already known");
    }
}
