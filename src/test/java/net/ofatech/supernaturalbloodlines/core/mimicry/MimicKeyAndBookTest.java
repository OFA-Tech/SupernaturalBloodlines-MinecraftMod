package net.ofatech.supernaturalbloodlines.core.mimicry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.raceform.Dims;
import org.junit.jupiter.api.Test;

class MimicKeyAndBookTest {
    private static MimicKey key(String text) {
        return MimicKey.parse(text).orElseThrow();
    }

    @Test
    void keyRoundTripsTypeAndVariant() {
        MimicKey k = key("minecraft:villager#profession=minecraft:smith");
        assertEquals("minecraft:villager", k.type().toString());
        assertEquals("profession=minecraft:smith", k.variant());
        assertEquals("minecraft:villager#profession=minecraft:smith", k.text());
    }

    @Test
    void plainTypeHasNoHash() {
        assertEquals("minecraft:zombie", key("minecraft:zombie").text());
        assertEquals("", key("minecraft:zombie").variant());
    }

    @Test
    void badTextIsRejected() {
        assertTrue(MimicKey.parse("").isEmpty());
        assertTrue(MimicKey.parse("#x").isEmpty());
        assertTrue(MimicKey.parse("minecraft:zom bie").isEmpty());
        assertTrue(MimicKey.parse("minecraft:zombie#a b").isEmpty());
        assertTrue(MimicKey.parse("Not A Type").isEmpty());
        assertTrue(MimicKey.parse("minecraft:zombie#" + "x".repeat(80)).isEmpty());
    }

    @Test
    void keyStreamRoundTrips() {
        ByteBuf buf = Unpooled.buffer();
        MimicKey.STREAM.encode(buf, key("minecraft:villager#baby=1,profession=minecraft:smith"));
        assertEquals(key("minecraft:villager#baby=1,profession=minecraft:smith"), MimicKey.STREAM.decode(buf));
    }

    @Test
    void neitherSetAloneIsMimicable() {
        MimicBook onlyEaten = MimicBook.NONE.withAbsorbed(key("minecraft:zombie"), 10);
        MimicBook onlySeen = MimicBook.NONE.withAnalysed(key("minecraft:zombie"), 10);
        assertTrue(onlyEaten.mimicable().isEmpty());
        assertTrue(onlySeen.mimicable().isEmpty());
    }

    @Test
    void bothSetsGiveAFormInEitherOrder() {
        MimicKey z = key("minecraft:zombie");
        assertEquals(List.of(z), MimicBook.NONE.withAbsorbed(z, 10).withAnalysed(z, 10).mimicable());
        assertEquals(List.of(z), MimicBook.NONE.withAnalysed(z, 10).withAbsorbed(z, 10).mimicable());
    }

    @Test
    void aVariantIsADifferentForm() {
        MimicKey plain = key("minecraft:villager");
        MimicKey smith = key("minecraft:villager#profession=minecraft:smith");
        MimicBook b = MimicBook.NONE.withAbsorbed(plain, 10).withAnalysed(plain, 10).withAbsorbed(smith, 10);
        assertEquals(List.of(plain), b.mimicable());
        assertEquals(2, b.absorbed().size());
    }

    @Test
    void mimicableIsSortedByText() {
        MimicBook b = MimicBook.NONE;
        for (String t : List.of("minecraft:spider", "minecraft:cow", "minecraft:bat")) {
            b = b.withAbsorbed(key(t), 10).withAnalysed(key(t), 10);
        }
        assertEquals(List.of("minecraft:bat", "minecraft:cow", "minecraft:spider"), b.mimicable().stream().map(MimicKey::text).toList());
    }

    @Test
    void capRefusesTheFormThatWouldPassIt() {
        MimicBook b = MimicBook.NONE;
        for (String t : List.of("minecraft:a", "minecraft:b")) {
            b = b.withAbsorbed(key(t), 2).withAnalysed(key(t), 2);
        }
        assertEquals(2, b.mimicable().size());
        MimicBook withC = b.withAbsorbed(key("minecraft:c"), 2);
        assertEquals(3, withC.absorbed().size());
        assertSame(withC, withC.withAnalysed(key("minecraft:c"), 2), "analysing c would make a third form past the cap of two");
        assertEquals(2, withC.withAnalysed(key("minecraft:c"), 2).mimicable().size());
    }

    @Test
    void aSetStopsGrowingAtTwiceTheCap() {
        MimicBook b = MimicBook.NONE;
        for (int i = 0; i < 6; i++) {
            b = b.withAbsorbed(key("minecraft:t" + i), 2);
        }
        assertEquals(4, b.absorbed().size());
    }

    @Test
    void anExistingKeyIsNotAddedTwice() {
        MimicBook b = MimicBook.NONE.withAbsorbed(key("minecraft:cow"), 5);
        assertSame(b, b.withAbsorbed(key("minecraft:cow"), 5));
    }

    @Test
    void bookCodecRoundTripsAndEmptyLoadsAsNone() {
        MimicBook b = MimicBook.NONE.withAbsorbed(key("minecraft:cow"), 5).withAnalysed(key("minecraft:pig#baby=1"), 5);
        var json = MimicBook.CODEC.encodeStart(JsonOps.INSTANCE, b).getOrThrow();
        assertEquals(b, MimicBook.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        assertEquals(MimicBook.NONE, MimicBook.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).getOrThrow());
    }

    @Test
    void aDamagedKeyInTheBookIsSkippedNotFatal() {
        var json = JsonParser.parseString("{\"absorbed\":[\"minecraft:cow\",\"not a key\"],\"analysed\":[\"minecraft:cow\"]}");
        MimicBook b = MimicBook.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(Set.of(key("minecraft:cow")), b.absorbed());
        assertEquals(List.of(key("minecraft:cow")), b.mimicable());
    }

    @Test
    void viewAndStateRoundTrip() {
        MimicView v = new MimicView(Optional.of(key("minecraft:bat")), Optional.of(new Dims(0.5f, 0.9f, 0.45f)), false);
        var json = MimicView.CODEC.encodeStart(JsonOps.INSTANCE, v).getOrThrow();
        assertEquals(v, MimicView.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        ByteBuf buf = Unpooled.buffer();
        MimicView.STREAM.encode(buf, v);
        assertEquals(v, MimicView.STREAM.decode(buf));
        assertFalse(MimicView.NONE.active());
        assertTrue(v.active());
        MimicState s = new MimicState(Optional.of(key("minecraft:bat")), Optional.of(key("minecraft:cow")), 6.5, 1234L);
        var sj = MimicState.CODEC.encodeStart(JsonOps.INSTANCE, s).getOrThrow();
        assertEquals(s, MimicState.CODEC.parse(JsonOps.INSTANCE, sj).getOrThrow());
        assertEquals(MimicState.NONE, MimicState.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).getOrThrow());
    }
}
