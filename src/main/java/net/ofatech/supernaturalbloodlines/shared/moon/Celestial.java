package net.ofatech.supernaturalbloodlines.shared.moon;

import net.minecraft.world.level.Level;
import net.ofatech.supernaturalbloodlines.core.Config;
import net.ofatech.supernaturalbloodlines.core.moon.CelestialPower;
import net.ofatech.supernaturalbloodlines.core.moon.LunarMoods;

/** R877: asks the world whether it is a night of power (server side: our eclipse comes from {@link EclipseFeed}, the mood from {@link LunarMoods}) and turns it into the two factors. */
public final class Celestial {
    private Celestial() {
    }

    public static boolean running(Level level) {
        return level != null && !level.isClientSide
                && CelestialPower.running(level.dimensionType().hasFixedTime(), level.getMoonPhase(), level.getDayTime(), LunarMoods.now(level), EclipseFeed.active(level.getServer()));
    }

    /** The factor on the altar cost of this rite on this level now (1 for any rite that is not a big one, and when no night of power runs). */
    public static double riteFactor(Level level, String riteId) {
        return CelestialPower.isBig(riteId) ? CelestialPower.riteFactor(running(level), Config.celestialRiteDiscount()) : 1.0;
    }

    /** The factor on witch mana refill on this level now. */
    public static double manaFactor(Level level) {
        return CelestialPower.manaFactor(running(level), Config.celestialManaFactor());
    }
}
