package net.ofatech.supernaturalbloodlines.parts.copiedabilities;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.ofatech.supernaturalbloodlines.core.ConfigAccess;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminEntries;

/** Copied abilities' own settings: every key has an Admin row. */
public final class CopiedConfig {
    public static final String FILE = AdminEntries.COPIED_FILE;
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue ENABLED;
    private static final ModConfigSpec.BooleanValue ABILITIES;
    private static final ModConfigSpec.BooleanValue TRAITS;
    private static final ModConfigSpec.BooleanValue HEURISTICS;
    private static final ModConfigSpec.DoubleValue COST_FACTOR;
    private static final ModConfigSpec.DoubleValue COOLDOWN_FACTOR;
    private static final ModConfigSpec.BooleanValue COPY_ENABLED;
    private static final ModConfigSpec.DoubleValue COPY_CHANCE;
    private static final ModConfigSpec.IntValue COPY_COST;
    private static final ModConfigSpec.IntValue COPY_MAX;
    private static final ModConfigSpec.BooleanValue COPY_ALLOW_EXTRA;
    private static final ModConfigSpec.BooleanValue COPY_ALLOW_UNIQUE;
    private static final ModConfigSpec.BooleanValue COPY_ALLOW_ULTIMATE;
    private static final Map<String, Object> OVERRIDES = new ConcurrentHashMap<>();

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENABLED = b.comment("Whether a held Mimicry form gives its creature's traits and abilities, and whether skills can be copied. Off: nothing is given or rolled, and what players saved stays saved.")
                .translation("supernaturalbloodlines.configuration.copied_abilities.enabled").define("enabled", true);
        ABILITIES = b.comment("Whether a held form gives active abilities (on the Supernatural slots and the wheel).")
                .define("abilities", true);
        TRAITS = b.comment("Whether a held form gives passive traits (fire immunity, water breathing, no fall damage, speed, and the drawbacks sunburn and water sensitivity).")
                .translation("supernaturalbloodlines.configuration.copied_abilities.traits").define("traits", true);
        HEURISTICS = b.comment("Whether a creature type with no data entry still gives the traits its type states (fire immune, aquatic, fall damage immune). It never gives an ability.")
                .define("heuristics", true);
        COST_FACTOR = b.comment("Multiplies every ability's magicule cost.")
                .defineInRange("cost_factor", 1.0, 0.0, 100.0);
        COOLDOWN_FACTOR = b.comment("Multiplies every ability's cooldown.")
                .defineInRange("cooldown_factor", 1.0, 0.1, 10.0);
        COPY_ENABLED = b.comment("Whether analysing or eating a creature can teach the player one of its skills (needs Predator or Gluttony and an analysis skill on).")
                .define("copy_enabled", true);
        COPY_CHANCE = b.comment("Chance that the one roll per creature type and route (analysed, eaten) teaches a skill.")
                .defineInRange("copy_chance", 0.10, 0.0, 1.0);
        COPY_COST = b.comment("Magicules taken from the player when a skill is copied. A player who has fewer is refused and the roll is not used up.")
                .defineInRange("copy_cost", 5000, 0, 10_000_000);
        COPY_MAX = b.comment("Most skills one player can ever copy.")
                .defineInRange("copy_max", 5, 0, 50);
        COPY_ALLOW_EXTRA = b.comment("Whether extra skills can be copied (resistance and common skills always can; racial skills never).")
                .define("copy_allow_extra", false);
        COPY_ALLOW_UNIQUE = b.comment("Whether unique skills can be copied. Off by default: they can break balance.")
                .define("copy_allow_unique", false);
        COPY_ALLOW_ULTIMATE = b.comment("Whether ultimate skills can be copied. Off by default: they can break balance.")
                .define("copy_allow_ultimate", false);
        SPEC = b.build();
    }

    private CopiedConfig() {
    }

    /** For tests, which cannot write the config: pins a key; null clears it. */
    public static void override(String key, Object value) {
        if (value == null) {
            OVERRIDES.remove(key);
        } else {
            OVERRIDES.put(key, value);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T pick(String key, ModConfigSpec.ConfigValue<T> v) {
        Object pinned = OVERRIDES.get(key);
        return pinned != null ? (T) pinned : ConfigAccess.get(v);
    }

    public static boolean enabled() {
        return pick("enabled", ENABLED);
    }

    public static boolean abilities() {
        return enabled() && pick("abilities", ABILITIES);
    }

    public static boolean traits() {
        return enabled() && pick("traits", TRAITS);
    }

    public static boolean heuristics() {
        return pick("heuristics", HEURISTICS);
    }

    public static double costFactor() {
        return pick("cost_factor", COST_FACTOR);
    }

    public static double cooldownFactor() {
        return pick("cooldown_factor", COOLDOWN_FACTOR);
    }

    public static boolean copyEnabled() {
        return enabled() && pick("copy_enabled", COPY_ENABLED);
    }

    public static double copyChance() {
        return pick("copy_chance", COPY_CHANCE);
    }

    public static int copyCost() {
        return pick("copy_cost", COPY_COST);
    }

    public static int copyMax() {
        return pick("copy_max", COPY_MAX);
    }

    public static boolean copyAllowExtra() {
        return pick("copy_allow_extra", COPY_ALLOW_EXTRA);
    }

    public static boolean copyAllowUnique() {
        return pick("copy_allow_unique", COPY_ALLOW_UNIQUE);
    }

    public static boolean copyAllowUltimate() {
        return pick("copy_allow_ultimate", COPY_ALLOW_ULTIMATE);
    }
}
