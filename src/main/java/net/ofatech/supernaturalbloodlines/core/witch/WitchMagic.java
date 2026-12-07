package net.ofatech.supernaturalbloodlines.core.witch;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;

/**
 * R781, R783: a witch's saved magic: the mana pool and the cast count of each spell (the mastery counter). {@code started} says the pool was filled once, so a new
 * witch begins full and a drained one is never refilled by a relog. Kept on death. No game classes.
 */
public record WitchMagic(double mana, boolean started, Map<String, Integer> casts) {
    public static final WitchMagic NONE = new WitchMagic(0.0, false, Map.of());

    public static final Codec<WitchMagic> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.optionalFieldOf("mana", 0.0).forGetter(WitchMagic::mana),
            Codec.BOOL.optionalFieldOf("started", false).forGetter(WitchMagic::started),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("casts", Map.of()).forGetter(WitchMagic::casts)).apply(i, WitchMagic::new));

    public WitchMagic {
        casts = Map.copyOf(casts);
    }

    public WitchMagic withMana(double value) {
        return new WitchMagic(Math.max(0.0, value), started, casts);
    }

    public WitchMagic begun(double value) {
        return new WitchMagic(Math.max(0.0, value), true, casts);
    }

    public int casts(String key) {
        return casts.getOrDefault(key, 0);
    }

    public int tier(String key) {
        return WitchTier.of(casts(key));
    }

    public WitchMagic cast(String key) {
        Map<String, Integer> next = new HashMap<>(casts);
        next.merge(key, 1, Integer::sum);
        return new WitchMagic(mana, started, next);
    }

    /** The best tier of any spell: it sets the pool's bonus and the Tensura boost. */
    public int bestTier() {
        int best = 0;
        for (int c : casts.values()) {
            best = Math.max(best, WitchTier.of(c));
        }
        return best;
    }
}
