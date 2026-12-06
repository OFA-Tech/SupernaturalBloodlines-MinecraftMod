package net.ofatech.supernaturalbloodlines.core.hud;

import net.ofatech.supernaturalbloodlines.core.bloodline.Species;

/** Who sees Vampirism's yellow sun vignette. Pure. It is hidden for a hybrid, a tribrid (the Original hybrid too) and anyone wearing a Sun Ring. */
public final class SunVignetteRule {
    private SunVignetteRule() {
    }

    public static boolean hidden(Species species, boolean wearsSunRing) {
        return wearsSunRing || species == Species.HYBRID || species == Species.TRIBRID || species == Species.ORIGINAL_HYBRID;
    }
}
