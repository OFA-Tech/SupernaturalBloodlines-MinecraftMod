package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FormStateTest {
    private static FormState decode(String json) {
        return FormState.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    @Test
    void stateRoundTrips() {
        FormState s = new FormState(Form.HUMAN, 1234L, Set.of("rite:moon_bound", "rite:feast"),
                Optional.of(new FormState.Anchor("minecraft:overworld", 4, 70, -9)));
        var json = FormState.CODEC.encodeStart(JsonOps.INSTANCE, s).getOrThrow();
        assertEquals(s, FormState.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test
    void emptyCompoundLoadsAsNone() {
        assertEquals(FormState.NONE, decode("{}"));
        assertEquals(Form.TRUE, FormState.NONE.current());
        assertEquals(0L, FormState.NONE.switchedAt());
        assertTrue(FormState.NONE.humanUnlocked().isEmpty());
        assertTrue(FormState.NONE.anchor().isEmpty());
    }

    @Test
    void unknownFormNameLoadsAsTrue() {
        assertEquals(Form.TRUE, decode("{\"current\":\"werewolf\"}").current());
        assertEquals(Form.HUMAN, decode("{\"current\":\"human\"}").current());
    }

    @Test
    void aBrokenFieldFallsBackToItsDefault() {
        FormState s = decode("{\"switchedAt\":\"soon\",\"humanUnlocked\":[\"rite:feast\"]}");
        assertEquals(0L, s.switchedAt());
        assertEquals(Set.of("rite:feast"), s.humanUnlocked());
    }

    @Test
    void viewRoundTripsOverTheStream() {
        for (FormView v : new FormView[] {new FormView("wolf", Form.HUMAN, Optional.of(new Dims(0.6f, 0.85f, 0.7f))),
                new FormView("slime", Form.TRUE, Optional.of(new Dims(0.35f, 0.294f, 0.2499f)), 1.4f),
                new FormView("orc", Form.TRUE, Optional.empty())}) {
            ByteBuf buf = Unpooled.buffer();
            FormView.STREAM.encode(buf, v);
            assertEquals(v, FormView.STREAM.decode(buf));
            assertEquals(0, buf.readableBytes());
        }
    }

    @Test
    void viewRoundTripsThroughTheCodec() {
        FormView v = new FormView("slime", Form.TRUE, Optional.of(new Dims(0.35f, 0.294f, 0.2499f)), 1.4f);
        var json = FormView.CODEC.encodeStart(JsonOps.INSTANCE, v).getOrThrow();
        assertEquals(v, FormView.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        assertEquals(FormView.NONE, FormView.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow());
        json.getAsJsonObject().remove("bodyScale");
        assertEquals(new FormView(v.family(), v.form(), v.dims()), FormView.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test
    void viewNoneHasEmptyFamily() {
        assertEquals("", FormView.NONE.family());
        assertEquals(Form.TRUE, FormView.NONE.form());
        assertTrue(FormView.NONE.dims().isEmpty());
    }
}
