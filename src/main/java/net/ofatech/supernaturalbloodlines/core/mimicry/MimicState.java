package net.ofatech.supernaturalbloodlines.core.mimicry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;

/**
 * What the server keeps privately about a player's Mimicry: the form now, the last one used (the key's toggle), what is left of the mist and when
 * it last dissolved (0: never). Saved, kept through death, never sent to other players; every field is lenient.
 */
public record MimicState(Optional<MimicKey> current, Optional<MimicKey> last, double shield, long mistEndedAt) {
    public static final MimicState NONE = new MimicState(Optional.empty(), Optional.empty(), 0.0, 0L);

    public static final Codec<MimicState> CODEC = RecordCodecBuilder.create(i -> i.group(
            MimicKey.CODEC.lenientOptionalFieldOf("current").forGetter(MimicState::current),
            MimicKey.CODEC.lenientOptionalFieldOf("last").forGetter(MimicState::last),
            Codec.DOUBLE.lenientOptionalFieldOf("shield", 0.0).forGetter(MimicState::shield),
            Codec.LONG.lenientOptionalFieldOf("mistEndedAt", 0L).forGetter(MimicState::mistEndedAt)).apply(i, MimicState::new));

    public MimicState withShield(double shield, long mistEndedAt) {
        return new MimicState(current, last, shield, mistEndedAt);
    }

    public MimicState withCurrent(Optional<MimicKey> current) {
        return new MimicState(current, last, shield, mistEndedAt);
    }
}
