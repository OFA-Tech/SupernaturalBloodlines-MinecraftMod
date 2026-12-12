package net.ofatech.supernaturalbloodlines.core.appearance;

import net.ofatech.supernaturalbloodlines.core.bloodline.Species;

/**
 * Who wears Vampirism's eyes and fangs without being a Vampirism vampire: the hybrid kinds (hybrid, Original hybrid, tribrid), whose Vampirism faction is the
 * werewolf one. Their choice is kept in our own attachment, so it does not depend on Vampirism's vampire data. The ranges are the ones Vampirism's own setters
 * accept. Pure.
 */
public final class HybridFace {
    public static final int FANG_TYPES = 7;
    public static final int EYE_TYPES = 17;
    public static final LookPreset.Vampire DEFAULT = new LookPreset.Vampire(0, 0, false);

    private HybridFace() {
    }

    public static boolean wears(Species species) {
        return species != null && species.hybridType();
    }

    public static boolean valid(LookPreset.Vampire v) {
        return v != null && v.fang() >= 0 && v.fang() < FANG_TYPES && v.eye() >= 0 && v.eye() < EYE_TYPES;
    }
}
