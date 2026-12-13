package net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.codec.StreamCodec;
import org.junit.jupiter.api.Test;

/** The metal enum's codecs round-trip every value through its lower-case name. */
final class MetalTest {
    @Test
    void codecRoundTrips() {
        for (Metal m : Metal.values()) {
            var encoded = Metal.CODEC.encodeStart(JsonOps.INSTANCE, m).result();
            assertTrue(encoded.isPresent(), "encode failed for " + m);
            assertEquals(m.name().toLowerCase(), encoded.get().getAsString());
            var decoded = Metal.CODEC.parse(JsonOps.INSTANCE, encoded.get()).result();
            assertTrue(decoded.isPresent(), "decode failed for " + m);
            assertEquals(m, decoded.get());
        }
    }

    @Test
    void streamCodecRoundTrips() {
        StreamCodec<ByteBuf, Metal> sc = Metal.STREAM_CODEC;
        for (Metal m : Metal.values()) {
            ByteBuf buf = Unpooled.buffer();
            try {
                sc.encode(buf, m);
                assertEquals(m, sc.decode(buf));
            } finally {
                buf.release();
            }
        }
    }

    @Test
    void defaultForResurrectionIsNetherite() {
        assertEquals(Metal.NETHERITE, Metal.defaultForName("resurrection_ring"));
        assertEquals(Metal.SILVER, Metal.defaultForName("sun_ring"));
        assertEquals(Metal.SILVER, Metal.defaultForName("moon_ring"));
    }
}