package net.ofatech.supernaturalbloodlines.core.raceform;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.Set;

/**
 * What the server keeps about a player's form: the form now, when it last changed, the routes that opened the human form
 * and the tree Carved Body is tied to. Saved, copied on death, never sent to other players. Every field is lenient, so a
 * save from an older jar or a damaged field loads as its default.
 */
public record FormState(Form current, long switchedAt, Set<String> humanUnlocked, Optional<Anchor> anchor) {
    public record Anchor(String dimension, int x, int y, int z) {
        public static final Codec<Anchor> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("dimension").forGetter(Anchor::dimension),
                Codec.INT.fieldOf("x").forGetter(Anchor::x),
                Codec.INT.fieldOf("y").forGetter(Anchor::y),
                Codec.INT.fieldOf("z").forGetter(Anchor::z)).apply(i, Anchor::new));
    }

    public static final FormState NONE = new FormState(Form.TRUE, 0L, Set.of(), Optional.empty());

    static final Codec<Form> FORM = Codec.STRING.xmap(Form::fromKey, Form::key);

    public static final Codec<FormState> CODEC = RecordCodecBuilder.create(i -> i.group(
            FORM.lenientOptionalFieldOf("current", Form.TRUE).forGetter(FormState::current),
            Codec.LONG.lenientOptionalFieldOf("switchedAt", 0L).forGetter(FormState::switchedAt),
            Codec.STRING.listOf().xmap(Set::copyOf, java.util.List::copyOf).lenientOptionalFieldOf("humanUnlocked", Set.<String>of()).forGetter(FormState::humanUnlocked),
            Anchor.CODEC.lenientOptionalFieldOf("anchor").forGetter(FormState::anchor)).apply(i, FormState::new));

    public FormState withCurrent(Form f, long at) {
        return new FormState(f, at, humanUnlocked, anchor);
    }

    public FormState withUnlocked(Set<String> unlocked) {
        return new FormState(current, switchedAt, Set.copyOf(unlocked), anchor);
    }

    public FormState withAnchor(Optional<Anchor> a) {
        return new FormState(current, switchedAt, humanUnlocked, a);
    }
}
