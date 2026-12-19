package net.ofatech.supernaturalbloodlines.compat.smouldered;

import net.minecraft.resources.ResourceLocation;

/**
 * Smouldered with Tensura's black fire (owner 2026-12-19). Tensura already draws its black fire sprites on an entity under Black Burn and keeps it "on fire",
 * so Smouldered chars it every tick; the black flame hits on top would double that, so they count only when nothing burns. Smouldered's cinders on such an
 * entity are dark instead of orange: the same grey cinder sprite with a dark violet tint ramp, after Tensura's black fire. Nothing here names Smouldered.
 */
public final class BlackFlameChar {
    public static final ResourceLocation BLACK_FLAME = ResourceLocation.fromNamespaceAndPath("tensura", "black_flame");

    private BlackFlameChar() {
    }

    /** Whether a fire hit of {@code damageType} adds Smouldered's hit char to an entity that is (or is not) burning already. */
    public static boolean countsAsHit(ResourceLocation damageType, boolean onFire) {
        return !(onFire && BLACK_FLAME.equals(damageType));
    }

    /** A black cinder's colour at age {@code t} (0 new, 1 gone); {@code hot} is Smouldered's per-cinder brightness (0.85-1). */
    public static float[] cinder(float hot, float t) {
        float v = hot * (0.30F - 0.24F * t);
        return new float[] {v * 0.85F, v * 0.6F, v * 1.1F};
    }
}
