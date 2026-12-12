package net.ofatech.supernaturalbloodlines.core.appearance;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;

/** Everything a player chose for their look, per form: the true form and the human form. Pure. */
public record LookChoices(Map<Form, FormChoices> forms) {
    public static final LookChoices EMPTY = new LookChoices(Map.of());

    public static final Codec<LookChoices> CODEC = Codec.unboundedMap(Codec.STRING, FormChoices.CODEC).xmap(LookChoices::fromKeys, LookChoices::toKeys);

    public static final StreamCodec<ByteBuf, LookChoices> STREAM = ByteBufCodecs.<ByteBuf, String, FormChoices, Map<String, FormChoices>>map(HashMap::new, ByteBufCodecs.stringUtf8(8), FormChoices.STREAM, Form.values().length)
            .map(LookChoices::fromKeys, LookChoices::toKeys);

    public LookChoices {
        Map<Form, FormChoices> kept = new HashMap<>(forms);
        kept.values().removeIf(f -> f.slots().isEmpty());
        forms = Map.copyOf(kept);
    }

    public boolean isEmpty() {
        return forms.isEmpty();
    }

    public FormChoices of(Form form) {
        return forms.getOrDefault(form, FormChoices.EMPTY);
    }

    public LookChoices with(Form form, Slot slot, SlotChoice choice) {
        Map<Form, FormChoices> copy = new HashMap<>(forms);
        copy.put(form, of(form).with(slot, choice));
        return new LookChoices(copy);
    }

    /** The same choices with every Body choice that names a body {@code allowed} refuses dropped (that form's Body goes back to the race's own); other slots are kept. */
    public LookChoices withBodiesAllowedBy(java.util.function.Predicate<String> allowed) {
        Map<Form, FormChoices> out = new HashMap<>();
        forms.forEach((form, choices) -> {
            var body = choices.of(Slot.BODY).pieces().orElse(java.util.List.of());
            if (body.stream().allMatch(allowed)) {
                out.put(form, choices);
            } else {
                Map<Slot, SlotChoice> kept = new HashMap<>(choices.slots());
                kept.remove(Slot.BODY);
                out.put(form, new FormChoices(kept));
            }
        });
        return new LookChoices(out);
    }

    /** Back to the race's own look in one form; the other form is kept. */
    public LookChoices reset(Form form) {
        Map<Form, FormChoices> copy = new HashMap<>(forms);
        copy.remove(form);
        return new LookChoices(copy);
    }

    private static LookChoices fromKeys(Map<String, FormChoices> raw) {
        Map<Form, FormChoices> out = new HashMap<>();
        raw.forEach((key, choices) -> {
            for (Form f : Form.values()) {
                if (f.key().equals(key)) {
                    out.put(f, choices);
                }
            }
        });
        return new LookChoices(out);
    }

    private static Map<String, FormChoices> toKeys(LookChoices c) {
        Map<String, FormChoices> out = new HashMap<>();
        c.forms.forEach((form, choices) -> out.put(form.key(), choices));
        return out;
    }
}
