package net.ofatech.supernaturalbloodlines.shared.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import org.junit.jupiter.api.Test;

class FormStatePayloadTest {
    @Test
    void theStateRoundTripsOverTheWire() {
        for (FormStatePayload p : new FormStatePayload[] {FormStatePayload.NONE,
                new FormStatePayload(true, "wolf", Form.HUMAN, true, "rite:moon_bound", "second_shape", 599, "MOON")}) {
            ByteBuf buf = Unpooled.buffer();
            FormStatePayload.STREAM_CODEC.encode(buf, p);
            assertEquals(p, FormStatePayload.STREAM_CODEC.decode(buf));
            assertEquals(0, buf.readableBytes());
        }
    }

    @Test
    void theCountdownDoesNotCountAsAChange() {
        FormStatePayload a = new FormStatePayload(true, "slime", Form.TRUE, true, "rite:shed_skin", "", 599, "COOLDOWN");
        assertEquals(a.withoutCountdown(), new FormStatePayload(true, "slime", Form.TRUE, true, "rite:shed_skin", "", 100, "COOLDOWN").withoutCountdown());
    }

    @Test
    void theClientViewStartsEmptyAndCountsDown() {
        FormClientView.clear();
        assertEquals(FormStatePayload.NONE, FormClientView.get());
        FormClientView.set(new FormStatePayload(true, "slime", Form.TRUE, true, "rite:shed_skin", "", 100, "COOLDOWN"));
        int left = FormClientView.cooldownLeftTicks();
        assertEquals(true, left <= 100 && left > 90, "left " + left);
        FormClientView.clear();
    }
}
