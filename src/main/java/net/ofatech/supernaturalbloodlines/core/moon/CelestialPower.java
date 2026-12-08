package net.ofatech.supernaturalbloodlines.core.moon;

import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * R877: a night of power. While our lunar eclipse runs, or Enhanced Celestials runs a blood, blue or harvest moon, or it is the night of our own full moon (the only one
 * without Enhanced Celestials), the big rites cost less altar power and witch mana refills faster. Pure: the world is asked in {@code shared.moon.Celestial}.
 */
public final class CelestialPower {
    /** The rites a night of power makes cheaper: Immortality, the two Rites of Lineage, the Old Blood, the Moon, Hybrid's Blood, the Phoenix Sword forge and Eight Lives. */
    public static final Set<String> BIG_RITES = Set.of("supernaturalbloodlines:immortality", "supernaturalbloodlines:rite_of_lineage_reveal",
            "supernaturalbloodlines:rite_of_lineage_awaken", "supernaturalbloodlines:rite_of_the_old_blood", "supernaturalbloodlines:rite_of_the_moon",
            "supernaturalbloodlines:hybrid_blood", "supernaturalbloodlines:rite_of_the_phoenix_sword", "supernaturalbloodlines:rite_of_eight_lives");
    private static final double MAX_DISCOUNT = 0.9;

    private CelestialPower() {
    }

    public static boolean isBig(@Nullable String riteId) {
        return riteId != null && BIG_RITES.contains(riteId);
    }

    /** Whether it is a night of power: never where there is no night (fixed time), else our eclipse, an event of Enhanced Celestials, or the full moon's night. */
    public static boolean running(boolean hasFixedTime, int phase, long dayTime, LunarMood mood, boolean eclipseRunning) {
        if (hasFixedTime) {
            return false;
        }
        LunarMood.Kind kind = mood.kind();
        return eclipseRunning || kind == LunarMood.Kind.BLOOD || kind == LunarMood.Kind.BLUE || kind == LunarMood.Kind.HARVEST || kind == LunarMood.Kind.ECLIPSE
                || MoonRule.isFullMoonNight(false, phase, dayTime);
    }

    /** The factor on a big rite's altar cost: {@code 1 - discount} (the discount held to 0 to 90%) on a night of power, else 1. */
    public static double riteFactor(boolean running, double discount) {
        return running ? 1.0 - Math.max(0.0, Math.min(MAX_DISCOUNT, discount)) : 1.0;
    }

    /** The factor on the witch mana refill on a night of power; never below 1. */
    public static double manaFactor(boolean running, double factor) {
        return running ? Math.max(1.0, factor) : 1.0;
    }
}
