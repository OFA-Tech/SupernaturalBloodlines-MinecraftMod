package net.ofatech.supernaturalbloodlines.core.restart;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;

/** The player's sealed powers (the {@code restart_sealed} attachment) and the maximum EP of the last restart. Pure data. */
public record SealedState(List<Sealed> powers, double ep) {
    public static final SealedState NONE = new SealedState(List.of(), 0);

    public static final Codec<SealedState> CODEC = RecordCodecBuilder.create(i -> i.group(
            Sealed.CODEC.listOf().lenientOptionalFieldOf("powers", List.of()).forGetter(SealedState::powers),
            Codec.DOUBLE.lenientOptionalFieldOf("ep", 0.0).forGetter(SealedState::ep)
    ).apply(i, SealedState::new));

    public SealedState {
        powers = List.copyOf(powers);
    }

    public boolean isEmpty() {
        return powers.isEmpty();
    }

    public boolean has(String system, String id) {
        return powers.stream().anyMatch(p -> p.is(system, id));
    }

    /** Adds a power; one already sealed under the same system, id and faction keeps its first record (a second restart must not overwrite the earned mastery). */
    public SealedState with(Sealed s) {
        for (Sealed p : powers) {
            if (p.is(s.system(), s.id()) && p.faction().equals(s.faction())) {
                return this;
            }
        }
        List<Sealed> l = new ArrayList<>(powers);
        l.add(s);
        return new SealedState(l, ep);
    }

    public SealedState without(String system, String id) {
        return new SealedState(powers.stream().filter(p -> !p.is(system, id)).toList(), ep);
    }

    public SealedState withEp(double ep) {
        return new SealedState(powers, ep);
    }
}
