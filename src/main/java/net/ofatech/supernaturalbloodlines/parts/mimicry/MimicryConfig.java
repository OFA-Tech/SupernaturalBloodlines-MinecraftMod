package net.ofatech.supernaturalbloodlines.parts.mimicry;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.ofatech.supernaturalbloodlines.core.ConfigAccess;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminEntries;

/** Mimicry's own settings: every key has an Admin row. */
public final class MimicryConfig {
    public static final String FILE = AdminEntries.MIMICRY_FILE;
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue ENABLED;
    private static final ModConfigSpec.IntValue COOLDOWN_TICKS;
    private static final ModConfigSpec.DoubleValue MIST_SHIELD;
    private static final ModConfigSpec.IntValue MAX_FORMS;
    private static final ModConfigSpec.BooleanValue TRAITS;
    private static final ModConfigSpec.BooleanValue KIN_IGNORE;
    private static final Map<String, Object> OVERRIDES = new ConcurrentHashMap<>();

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENABLED = b.comment("Whether players can take the forms of creatures they have eaten and analysed. Off: no form is taken, drawn or sized, and what players saved stays saved.")
                .translation("supernaturalbloodlines.configuration.mimicry.enabled").define("enabled", true);
        COOLDOWN_TICKS = b.comment("Ticks after the black mist dissolves before the player can take another form (400 is 20 seconds). Returning to their own shape is never blocked.")
                .defineInRange("cooldown_ticks", 400, 0, 72_000);
        MIST_SHIELD = b.comment("Damage the black mist soaks, once per form taken, before health is touched.")
                .defineInRange("mist_shield", 10.0, 0.0, 1000.0);
        MAX_FORMS = b.comment("Most forms one player can hold. A creature past the limit is not recorded.")
                .defineInRange("max_forms", 256, 1, 4096);
        TRAITS = b.comment("Whether a form's body gives purely physical traits: a small form falls softly, a heavy one is hard to knock back.")
                .translation("supernaturalbloodlines.configuration.mimicry.traits").define("traits", true);
        KIN_IGNORE = b.comment("Whether a monster ignores a player who has taken the form of its own kind (unless the player hurt it).")
                .define("kin_ignore", true);
        SPEC = b.build();
    }

    private MimicryConfig() {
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

    public static int cooldownTicks() {
        return pick("cooldown_ticks", COOLDOWN_TICKS);
    }

    public static double mistShield() {
        return pick("mist_shield", MIST_SHIELD);
    }

    public static int maxForms() {
        return pick("max_forms", MAX_FORMS);
    }

    public static boolean traits() {
        return pick("traits", TRAITS);
    }

    public static boolean kinIgnore() {
        return pick("kin_ignore", KIN_IGNORE);
    }
}
