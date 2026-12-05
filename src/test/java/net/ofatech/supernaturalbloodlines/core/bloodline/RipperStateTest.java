package net.ofatech.supernaturalbloodlines.core.bloodline;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RipperStateTest {
    private static final RipperState FULL = new RipperState(true, true, true, true, 123L);

    @Test
    void codecRoundTripKeepsEveryField() {
        JsonElement json = RipperState.CODEC.encodeStart(JsonOps.INSTANCE, FULL).getOrThrow();
        assertEquals(FULL, RipperState.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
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
        BloodlineState old = BloodlineState.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"species\":\"AUGUSTINE\"}")).getOrThrow();
        assertEquals(RipperState.NONE, old.ripper());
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
        RipperState s = RipperState.NONE.withGene(true).withRolled(true).withAwake(true).withKnown(true).withAnimalSince(9L);
        assertEquals(new RipperState(true, true, true, true, 9L), s);
        assertEquals(new RipperState(true, true, false, true, 9L), s.withAwake(false));
    }
}
