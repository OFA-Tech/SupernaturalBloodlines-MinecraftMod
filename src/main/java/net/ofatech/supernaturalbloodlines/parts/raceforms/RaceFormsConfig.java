package net.ofatech.supernaturalbloodlines.parts.raceforms;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.ofatech.supernaturalbloodlines.core.ConfigAccess;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminEntries;

/** The race forms' own settings: every key has an Admin row. */
public final class RaceFormsConfig {
    public static final String FILE = AdminEntries.RACE_FORMS_FILE;
    public static final ModConfigSpec SPEC;

    /** The rite ids and the base magicule each takes from the caster, before tier and slow factors. */
    public static final Map<String, Double> EP_DEFAULTS;

    private static final ModConfigSpec.BooleanValue ENABLED;
    private static final ModConfigSpec.IntValue SWITCH_COOLDOWN_TICKS;
    private static final ModConfigSpec.DoubleValue HUMAN_FORM_PENALTY;
    private static final ModConfigSpec.DoubleValue FEAST_HUNGER_FACTOR;
    private static final Map<String, ModConfigSpec.DoubleValue> EP = new LinkedHashMap<>();
    private static final Map<String, Object> OVERRIDES = new ConcurrentHashMap<>();

    static {
        Map<String, Double> ep = new LinkedHashMap<>();
        ep.put("moon_bound", 20_000.0);
        ep.put("feast", 15_000.0);
        ep.put("cocoon", 20_000.0);
        ep.put("carved_body", 15_000.0);
        ep.put("flesh", 25_000.0);
        ep.put("shrink", 20_000.0);
        ep.put("shed_skin", 10_000.0);
        ep.put("second_shape", 30_000.0);
        EP_DEFAULTS = java.util.Collections.unmodifiableMap(ep);
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENABLED = b.comment("Whether players take race forms at all. Off: the forms are never changed, drawn or switched, and what players saved stays saved.")
                .translation("supernaturalbloodlines.configuration.race_forms.enabled").define("enabled", true);
        SWITCH_COOLDOWN_TICKS = b.comment("Ticks a player must wait between two switches of form (600 is 30 seconds). A forced return does not start it.")
                .defineInRange("switch_cooldown_ticks", 600, 0, 72_000);
        HUMAN_FORM_PENALTY = b.comment("How much of a race's positive attribute bonuses a player loses in human form (0.10 is ten percent). True form keeps all of it.")
                .defineInRange("human_form_penalty", 0.10, 0.0, 1.0);
        FEAST_HUNGER_FACTOR = b.comment("How much faster an orc in human form gets hungry (the Feast catch).")
                .defineInRange("feast_hunger_factor", 1.5, 1.0, 5.0);
        ep.forEach((rite, base) -> EP.put(rite, b.comment("Magicule the rite of " + rite + " takes from its caster, before the tier factor (1, 2, 4) and the slow factor (2).")
                .defineInRange("ep_" + rite, base, 0.0, 1.0e12)));
        SPEC = b.build();
    }

    private RaceFormsConfig() {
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

    public static int switchCooldownTicks() {
        return pick("switch_cooldown_ticks", SWITCH_COOLDOWN_TICKS);
    }

    public static double humanFormPenalty() {
        return pick("human_form_penalty", HUMAN_FORM_PENALTY);
    }

    public static double feastHungerFactor() {
        return pick("feast_hunger_factor", FEAST_HUNGER_FACTOR);
    }

    /** The base magicule of a rite; an id the table does not know costs nothing. */
    public static long epBase(String rite) {
        ModConfigSpec.DoubleValue v = EP.get(rite);
        return v == null ? 0L : (long) (double) pick("ep_" + rite, v);
    }

    public static List<String> riteIds() {
        return List.copyOf(EP.keySet());
    }
}
