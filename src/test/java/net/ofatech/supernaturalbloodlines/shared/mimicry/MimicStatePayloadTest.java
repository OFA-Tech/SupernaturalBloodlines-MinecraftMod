package net.ofatech.supernaturalbloodlines.shared.mimicry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class MimicStatePayloadTest {
    private static MimicStatePayload sample() {
        return new MimicStatePayload(true, Optional.of("minecraft:villager#profession=minecraft:smith"), 7, 120, "COOLDOWN", true, List.of("minecraft:bat", "minecraft:zombie"));
    }

    @Test
    void roundTripsOnTheWire() {
        ByteBuf buf = Unpooled.buffer();
        MimicStatePayload.STREAM_CODEC.encode(buf, sample());
        assertEquals(sample(), MimicStatePayload.STREAM_CODEC.decode(buf));
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void theNoneStateRoundTripsAndHoldsNothing() {
        ByteBuf buf = Unpooled.buffer();
        MimicStatePayload.STREAM_CODEC.encode(buf, MimicStatePayload.NONE);
        MimicStatePayload back = MimicStatePayload.STREAM_CODEC.decode(buf);
        assertFalse(back.available());
        assertTrue(back.forms().isEmpty() && back.current().isEmpty());
    }

    @Test
    void steadyIgnoresTheCountdownAndTheOpenRequest() {
        MimicStatePayload a = sample();
        MimicStatePayload b = new MimicStatePayload(true, a.current(), 7, 5, "COOLDOWN", false, a.forms());
        assertEquals(a.steady(), b.steady());
    }

    @Test
    void clientViewCountsDownAndOpensOnRequest() {
        MimicClientView.clear();
        assertEquals(MimicStatePayload.NONE, MimicClientView.get());
        AtomicInteger opened = new AtomicInteger();
        MimicClientView.installOpener(opened::incrementAndGet);
        MimicClientView.set(new MimicStatePayload(true, Optional.empty(), 0, 100, "COOLDOWN", false, List.of()));
        assertEquals(0, opened.get());
        int left = MimicClientView.cooldownLeftTicks();
        assertTrue(left <= 100 && left > 90, "counted down from the number it was sent: " + left);
        MimicClientView.set(sample());
        assertEquals(1, opened.get());
        List<String> sent = new ArrayList<>();
        MimicClientView.installSender(sent::add);
        MimicClientView.request("minecraft:bat");
        MimicClientView.request("");
        assertEquals(List.of("minecraft:bat", ""), sent);
        MimicClientView.installOpener(null);
        MimicClientView.installSender(null);
        MimicClientView.clear();
    }
}
