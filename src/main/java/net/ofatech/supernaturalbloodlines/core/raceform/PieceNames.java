package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.List;
import java.util.Set;

/** The shared parts a family without a creature is drawn with, and the two that stay in human form (the catches of Moon-Bound and Feast). */
public final class PieceNames {
    public static final List<String> ALL = List.of("horns_small", "horns_large", "wings_feathered", "wings_leather", "tail_fox", "tail_lizard", "tail_wolf",
            "fur_overlay", "scale_overlay", "halo", "eye_stalk", "wolf_eyes", "tusks");

    /** Drawn in human form too. */
    public static final Set<String> CATCH = Set.of("wolf_eyes", "tusks");

    private PieceNames() {
    }
}
