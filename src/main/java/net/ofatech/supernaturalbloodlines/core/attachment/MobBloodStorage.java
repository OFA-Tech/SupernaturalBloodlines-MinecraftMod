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
     * The store a mob has once it joins a level: a saved one is kept (a drained mob stays drained across chunk reloads), and only a mob with
     * none yet ({@code null} or {@link #NONE}) gets a full pool of {@code maxHealth * 2}.
     */
    public static MobBloodStorage initial(MobBloodStorage stored, float maxHealth) {
        if (stored != null && stored.maxBlood > 0) {
            return stored;
        }
        int blood = (int) (maxHealth * 2);
        return new MobBloodStorage(blood, blood);
    }

    /** Returns a new storage with {@code amount} removed, capped at zero. */
    public MobBloodStorage drain(int amount) {
        return new MobBloodStorage(Math.max(0, blood - amount), maxBlood);
    }
}