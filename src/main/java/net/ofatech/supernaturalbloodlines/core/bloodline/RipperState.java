package net.ofatech.supernaturalbloodlines.core.bloodline;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The Ripper gene of a player (R390-R396). Saved with the bloodline, never sent to a client.
 *
 * @param gene        carries the gene
 * @param rolled      the roll was made, once, ever
 * @param awake       the first human feed has happened since the last time they became a carrier
 * @param known       they have been told they carry it
 * @param animalSince game time the current animal-only stretch began; 0 = none
 */
public record RipperState(boolean gene, boolean rolled, boolean awake, boolean known, long animalSince) {
    public static final RipperState NONE = new RipperState(false, false, false, false, 0L);

    public static final Codec<RipperState> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.lenientOptionalFieldOf("gene", false).forGetter(RipperState::gene),
            Codec.BOOL.lenientOptionalFieldOf("rolled", false).forGetter(RipperState::rolled),
            Codec.BOOL.lenientOptionalFieldOf("awake", false).forGetter(RipperState::awake),
            Codec.BOOL.lenientOptionalFieldOf("known", false).forGetter(RipperState::known),
            Codec.LONG.lenientOptionalFieldOf("animal_since", 0L).forGetter(RipperState::animalSince)
    ).apply(i, RipperState::new));

    public RipperState {
        animalSince = Math.max(0L, animalSince);
    }

    public RipperState withGene(boolean v) { return new RipperState(v, rolled, awake, known, animalSince); }
    public RipperState withRolled(boolean v) { return new RipperState(gene, v, awake, known, animalSince); }
    public RipperState withAwake(boolean v) { return new RipperState(gene, rolled, v, known, animalSince); }
    public RipperState withKnown(boolean v) { return new RipperState(gene, rolled, awake, v, animalSince); }
    public RipperState withAnimalSince(long v) { return new RipperState(gene, rolled, awake, known, v); }
}
