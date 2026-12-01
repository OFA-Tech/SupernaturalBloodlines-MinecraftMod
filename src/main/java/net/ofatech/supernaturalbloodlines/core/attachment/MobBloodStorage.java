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
     * The store a mob has once it joins a level: its pool is {@code maxHealth * 2}, max health read at the join. A mob with none yet ({@link #NONE})
     * gets it full. A saved one is kept when the pool is the same; when it changed, a full store stays full and any other is capped at the new pool,
     * so a drained store is never refilled (a drained mob stays drained across chunk reloads).
     */
    public static MobBloodStorage initial(MobBloodStorage stored, float maxHealth) {
        int max = (int) (maxHealth * 2);
        if (stored.maxBlood <= 0) {
            return new MobBloodStorage(max, max);
        }
        if (stored.maxBlood == max) {
            return stored;
        }
        return new MobBloodStorage(stored.blood >= stored.maxBlood ? max : Math.min(stored.blood, max), max);
    }

    /** Returns a new storage with {@code amount} removed, capped at zero. */
    public MobBloodStorage drain(int amount) {
        return new MobBloodStorage(Math.max(0, blood - amount), maxBlood);
    }
}