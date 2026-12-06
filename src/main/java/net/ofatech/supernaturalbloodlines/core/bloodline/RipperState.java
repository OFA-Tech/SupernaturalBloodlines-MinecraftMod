package net.ofatech.supernaturalbloodlines.core.bloodline;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;

/**
 * The Ripper gene of a player (R390-R396, R474). Saved with the bloodline. Of it a client is only ever told the gene itself, once the player has discovered it
 * (the discovered set, {@link Genes#RIPPER}); the roll, the wake and the diet clock never leave the server.
 *
 * @param gene        carries the gene (never an Original)
 * @param rolled      the base roll was made, once, ever
 * @param awake       the first human feed has happened since the last time they became a carrier
 * @param sireRolled  the sire's second roll was made or is not owed: it is made once, the first time they are a carrier
 * @param animalSince game time the current animal-only stretch began; 0 = none
 */
public record RipperState(boolean gene, boolean rolled, boolean awake, boolean sireRolled, long animalSince) {
    public static final RipperState NONE = new RipperState(false, false, false, false, 0L);

    private static final MapCodec<RipperState> FIELDS = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.BOOL.lenientOptionalFieldOf("gene", false).forGetter(RipperState::gene),
            Codec.BOOL.lenientOptionalFieldOf("rolled", false).forGetter(RipperState::rolled),
            Codec.BOOL.lenientOptionalFieldOf("awake", false).forGetter(RipperState::awake),
            // a save from before this field: whoever was rolled then has had their sire's say
            Codec.BOOL.lenientOptionalFieldOf("sire_rolled").forGetter(r -> Optional.of(r.sireRolled())),
            Codec.LONG.lenientOptionalFieldOf("animal_since", 0L).forGetter(RipperState::animalSince)
    ).apply(i, (gene, rolled, awake, sire, since) -> new RipperState(gene, rolled, awake, sire.orElse(rolled), since)));

    public static final Codec<RipperState> CODEC = FIELDS.codec();

    /**
     * What the save holds: the state, and the old {@code known} flag a save from before the Ripper was a gene may still carry. It is read, never written
     * (the discovered set holds it now; see {@code BloodlineState.CODEC}).
     */
    static final Codec<Pair<RipperState, Boolean>> WITH_OLD_KNOWN = RecordCodecBuilder.create(i -> i.group(
            FIELDS.forGetter((Pair<RipperState, Boolean> p) -> p.getFirst()),
            Codec.BOOL.lenientOptionalFieldOf("known", false).forGetter((Pair<RipperState, Boolean> p) -> p.getSecond())
    ).apply(i, (r, k) -> Pair.of(r, k)));

    public RipperState {
        animalSince = Math.max(0L, animalSince);
    }

    public RipperState withGene(boolean v) { return new RipperState(v, rolled, awake, sireRolled, animalSince); }
    public RipperState withRolled(boolean v) { return new RipperState(gene, v, awake, sireRolled, animalSince); }
    public RipperState withAwake(boolean v) { return new RipperState(gene, rolled, v, sireRolled, animalSince); }
    public RipperState withSireRolled(boolean v) { return new RipperState(gene, rolled, awake, v, animalSince); }
    public RipperState withAnimalSince(long v) { return new RipperState(gene, rolled, awake, sireRolled, v); }
}
