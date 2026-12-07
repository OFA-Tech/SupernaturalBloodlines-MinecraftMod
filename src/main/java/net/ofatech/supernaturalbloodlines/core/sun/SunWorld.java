package net.ofatech.supernaturalbloodlines.core.sun;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * The dimension-type tags behind R702. {@code no_sun_damage} is also read by Vampirism's own sun damage, through our
 * {@code data/supernaturalbloodlines/vampirism/no_sun_damage.json}; {@code sun_always} is read by our own sunburn trait only.
 */
public final class SunWorld {
    public static final TagKey<DimensionType> NO_SUN_DAMAGE = tag("no_sun_damage");
    public static final TagKey<DimensionType> SUN_ALWAYS = tag("sun_always");

    private SunWorld() {
    }

    private static TagKey<DimensionType> tag(String path) {
        return TagKey.create(Registries.DIMENSION_TYPE, ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, path));
    }

    /** Whether a vampire burns under the sky of this level at all (the position and the weather are the caller's). */
    public static boolean up(Level level) {
        return SunRule.up(level.isDay(), level.dimensionType().hasSkyLight(), level.dimensionTypeRegistration().is(NO_SUN_DAMAGE),
                level.dimensionTypeRegistration().is(SUN_ALWAYS));
    }
}
