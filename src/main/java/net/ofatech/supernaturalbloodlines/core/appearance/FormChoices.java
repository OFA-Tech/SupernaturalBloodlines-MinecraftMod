package net.ofatech.supernaturalbloodlines.core.appearance;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** What a player chose in each slot of one form; a slot not in the map is untouched. Whatever is read from disk or the wire is cleaned. Pure. */
public record FormChoices(Map<Slot, SlotChoice> slots) {
    public static final FormChoices EMPTY = new FormChoices(Map.of());

    public static final Codec<FormChoices> CODEC = Codec.unboundedMap(Codec.STRING, SlotChoice.CODEC).xmap(FormChoices::fromKeys, FormChoices::toKeys);

    public static final StreamCodec<ByteBuf, FormChoices> STREAM = ByteBufCodecs.<ByteBuf, String, SlotChoice, Map<String, SlotChoice>>map(HashMap::new, ByteBufCodecs.stringUtf8(16), SlotChoice.STREAM, Slot.values().length)
            .map(FormChoices::fromKeys, FormChoices::toKeys);

    public FormChoices {
        Map<Slot, SlotChoice> kept = new HashMap<>(slots);
        kept.values().removeIf(SlotChoice::isDefault);
        slots = Map.copyOf(kept);
    }

    public SlotChoice of(Slot slot) {
        return slots.getOrDefault(slot, SlotChoice.DEFAULT);
    }

    /** A default choice removes the entry. */
    public FormChoices with(Slot slot, SlotChoice choice) {
        Map<Slot, SlotChoice> copy = new HashMap<>(slots);
        copy.put(slot, choice);
        return new FormChoices(copy);
    }

    private static FormChoices fromKeys(Map<String, SlotChoice> raw) {
        Map<Slot, SlotChoice> out = new HashMap<>();
        net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanPieces.migrate(raw).forEach((key, choice) -> Arrays.stream(Slot.values()).filter(s -> s.key().equals(key)).findFirst().ifPresent(s -> out.put(s, choice.cleaned(s))));
        return new FormChoices(out);
    }

    private static Map<String, SlotChoice> toKeys(FormChoices f) {
        Map<String, SlotChoice> out = new HashMap<>();
        f.slots.forEach((slot, choice) -> out.put(slot.key(), choice));
        return out;
    }
}
