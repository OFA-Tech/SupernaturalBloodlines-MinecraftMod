package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import org.junit.jupiter.api.Test;

class LookChoicesTest {
    private static final SlotChoice NONE = new SlotChoice(Optional.of(List.of()), -1, 0, 0, 100, false);

    @Test
    void codecRoundTrip() {
        LookChoices c = LookChoices.EMPTY.with(Form.HUMAN, Slot.HORNS, new SlotChoice(Optional.of(List.of("horns_curved")), 2, 1, -1, 110, true));
        var json = LookChoices.CODEC.encodeStart(JsonOps.INSTANCE, c).getOrThrow();
        assertEquals(c, LookChoices.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test
    void noneIsAnEmptyListAndDiffersFromDefault() {
        assertFalse(NONE.isDefault());
        assertTrue(SlotChoice.DEFAULT.isDefault());
    }

    @Test
    void choosingDefaultRemovesTheEntry() {
        LookChoices c = LookChoices.EMPTY.with(Form.TRUE, Slot.TAIL, NONE).with(Form.TRUE, Slot.TAIL, SlotChoice.DEFAULT);
        assertTrue(c.isEmpty());
    }

    @Test
    void sanitizeDropsEverythingOutOfCatalog() {
        SlotChoice raw = new SlotChoice(Optional.of(List.of("tail_fox", "horns_small", "horns_small", "horns_large", "horns_curved", "horn_single", "x")), 99, 1000, -1000, 5, true);
        SlotChoice c = raw.cleaned(Slot.HORNS);
        assertEquals(Optional.of(List.of("horns_small", "horns_large", "horns_curved", "horn_single")), c.pieces());
        assertEquals(-1, c.tint());
        assertEquals(8, c.up());
        assertEquals(-8, c.forward());
        assertEquals(50, c.size());
        assertFalse(new SlotChoice(Optional.empty(), -1, 0, 0, 100, true).cleaned(Slot.AURA).hideArmour());
    }

    @Test
    void resetClearsOneFormOnly() {
        LookChoices c = LookChoices.EMPTY.with(Form.HUMAN, Slot.EARS, NONE).with(Form.TRUE, Slot.EARS, NONE).reset(Form.HUMAN);
        assertTrue(c.of(Form.HUMAN).slots().isEmpty());
        assertEquals(NONE, c.of(Form.TRUE).of(Slot.EARS));
    }

    @Test
    void streamRoundTrip() {
        LookChoices c = LookChoices.EMPTY.with(Form.HUMAN, Slot.HORNS, new SlotChoice(Optional.of(List.of("horns_curved")), 2, 1, -1, 110, true))
                .with(Form.TRUE, Slot.TAIL, NONE).with(Form.TRUE, Slot.SKIN, new SlotChoice(Optional.empty(), 7, 0, 0, 100, false));
        ByteBuf buf = Unpooled.buffer();
        LookChoices.STREAM.encode(buf, c);
        assertEquals(c, LookChoices.STREAM.decode(buf));
    }

    @Test
    void dataFromDiskIsCleanedAndUnknownKeysDropped() {
        JsonObject slot = new JsonObject();
        slot.addProperty("tint", 99);
        slot.addProperty("size", 1000);
        JsonObject human = new JsonObject();
        human.add("horns", slot);
        human.add("nonsense", slot);
        JsonObject forms = new JsonObject();
        forms.add("human", human);
        forms.add("elsewhere", human);
        LookChoices c = LookChoices.CODEC.parse(JsonOps.INSTANCE, forms).getOrThrow();
        assertEquals(new SlotChoice(Optional.empty(), -1, 0, 0, 150, false), c.of(Form.HUMAN).of(Slot.HORNS));
        assertEquals(1, c.of(Form.HUMAN).slots().size());
        assertTrue(c.of(Form.TRUE).slots().isEmpty());
    }
}
