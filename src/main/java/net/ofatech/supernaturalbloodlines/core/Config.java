package net.ofatech.supernaturalbloodlines.core;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/** The COMMON config spec. Early (pre-config) reads of the part switches live in {@link EarlySwitches}. */
public final class Config {
    public static final String FILE = SupernaturalBloodlines.MODID + "-common.toml";
    public static final ModConfigSpec COMMON;
    public static final int DEFAULT_FULL_FORM_LEVEL = 8;
    public static final ModConfigSpec.IntValue FULL_FORM_LEVEL;
    public static final boolean DEFAULT_MOON_BOUND = true;
    public static final ModConfigSpec.BooleanValue MOON_BOUND;
    public static final double DEFAULT_CELESTIAL_RITE_DISCOUNT = 0.25;
    public static final double DEFAULT_CELESTIAL_MANA_FACTOR = 2.0;
    public static final ModConfigSpec.DoubleValue CELESTIAL_RITE_DISCOUNT;
    public static final ModConfigSpec.DoubleValue CELESTIAL_MANA_FACTOR;
    private static volatile Double celestialDiscountOverride;
    private static volatile Double celestialManaOverride;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Switch a part off to keep it disabled even when its mods are installed. Restart required.")
                .push("parts");
        for (Part p : Part.values()) {
            b.translation(SupernaturalBloodlines.MODID + ".configuration.parts." + p.configKey()).define(p.configKey(), true);
        }
        b.pop();
        b.push("werewolves");
        FULL_FORM_LEVEL = b.comment("Werewolves level from which moon control (Moon Ring, hybrids) also allows the full forms (beast, four-legged beast). Below it only the half forms.")
                .defineInRange("full_form_level", DEFAULT_FULL_FORM_LEVEL, 1, 100);
        MOON_BOUND = b.comment("R96: a werewolf shifts only when the full moon forces it, unless something gives them moon control (Moon Ring, hybrid, Alpha, anchor). Off = everyone shifts at will.")
                .define("moon_bound_werewolves", DEFAULT_MOON_BOUND);
        b.pop();
        CELESTIAL_RITE_DISCOUNT = b.comment("R877: on a night of power (our lunar eclipse, an Enhanced Celestials blood, blue or harvest moon, or the night of our own full moon) the big rites (Immortality, the Rites of Lineage, the Old Blood, the Moon, Hybrid's Blood, the Phoenix Sword forge, Eight Lives) cost this share less altar power. 0 turns it off.")
                .defineInRange("celestial_rite_discount", DEFAULT_CELESTIAL_RITE_DISCOUNT, 0.0, 0.9);
        CELESTIAL_MANA_FACTOR = b.comment("R877: on a night of power witch mana refills this many times as fast (1 turns it off).")
                .defineInRange("celestial_mana_factor", DEFAULT_CELESTIAL_MANA_FACTOR, 1.0, 10.0);
        COMMON = b.build();
    }

    /** For tests: pins the two night-of-power numbers; null clears one. */
    public static void overrideCelestial(Double discount, Double manaFactor) {
        celestialDiscountOverride = discount;
        celestialManaOverride = manaFactor;
    }

    public static double celestialRiteDiscount() {
        Double pinned = celestialDiscountOverride;
        return pinned != null ? pinned : ConfigAccess.get(CELESTIAL_RITE_DISCOUNT);
    }

    public static double celestialManaFactor() {
        Double pinned = celestialManaOverride;
        return pinned != null ? pinned : ConfigAccess.get(CELESTIAL_MANA_FACTOR);
    }

    private Config() {}
}
