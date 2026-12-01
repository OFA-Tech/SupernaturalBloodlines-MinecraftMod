package net.ofatech.supernaturalbloodlines.core.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * A simple blood store for non-player mobs that Vampirism can drain from.
 * Tensura mobs (and other modded mobs) do not carry Vampirism's {@code ExtendedCreature} data,
 * so this attachment gives them a blood pool based on their max health.
 */
public record MobBloodStorage(int blood, int maxBlood) {
    public static final Codec<MobBloodStorage> CODEC = RecordCodecBuilder.create(
            builder -> builder.group(
                    Codec.INT.fieldOf("blood").forGetter(MobBloodStorage::blood),
                    Codec.INT.fieldOf("max_blood").forGetter(MobBloodStorage::maxBlood)
            ).apply(builder, MobBloodStorage::new));

    public static final MobBloodStorage NONE = new MobBloodStorage(0, 0);

    /**
     * The store a mob has once it joins a level: its pool is {@code maxHealth * 2}. A mob with none yet ({@link #NONE}) gets it full; a saved one
     * keeps its blood (a drained mob stays drained across chunk reloads), capped at the pool when the max health changed.
     */
    public static MobBloodStorage initial(MobBloodStorage stored, float maxHealth) {
        int max = (int) (maxHealth * 2);
        if (stored.maxBlood <= 0) {
            return new MobBloodStorage(max, max);
        }
        return stored.maxBlood == max ? stored : new MobBloodStorage(Math.min(stored.blood, max), max);
    }

    /** Returns a new storage with {@code amount} removed, capped at zero. */
    public MobBloodStorage drain(int amount) {
        return new MobBloodStorage(Math.max(0, blood - amount), maxBlood);
    }
}