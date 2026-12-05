package net.ofatech.supernaturalbloodlines.parts.enchantedtensura;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.ofatech.supernaturalbloodlines.core.ConfigAccess;
import net.ofatech.supernaturalbloodlines.core.spirit.Spirit;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminEntries;

/** The Rite of Elemental Communion's settings (R376): every key has an Admin row. A COMMON file, read by the server only. */
public final class EnchantedTensuraConfig {
    public static final String FILE = AdminEntries.ENCHANTED_TENSURA_FILE;
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue ENABLED;
    private static final ModConfigSpec.IntValue EP_COST;
    private static final ModConfigSpec.IntValue COOLDOWN_DAYS;
    private static final ModConfigSpec.IntValue ARENA_RADIUS;
    private static final ModConfigSpec.IntValue TIME_LIMIT_TICKS;
    private static final Map<Spirit, ModConfigSpec.BooleanValue> CONDITION = new java.util.EnumMap<>(Spirit.class);

    /** The Admin key of each spirit's condition toggle. */
    public static final Map<Spirit, String> CONDITION_KEYS = Map.of(
            Spirit.FIRE, "spirit_communion_ifrit_requires_clear_sky",
            Spirit.WATER, "spirit_communion_undine_requires_rain",
            Spirit.WIND, "spirit_communion_sylphide_requires_height",
            Spirit.EARTH, "spirit_communion_war_gnome_requires_underground",
            Spirit.LIGHT, "spirit_communion_light_requires_noon",
            Spirit.DARK, "spirit_communion_dark_requires_midnight");

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENABLED = b.comment("Whether the Rite of Elemental Communion (a Greater Spirit is called into a circle and fought for its contract) and the rite that forges the Hero Egg work at all.")
                .define("spirit_communion_enabled", true);
        EP_COST = b.comment("The least Tensura EP a caster needs to call one spirit. Nothing is taken: it is a gate, below a True Demon Lord (200,000) and above the mid game.")
                .defineInRange("spirit_communion_ep_cost", 50_000, 0, 100_000_000);
        COOLDOWN_DAYS = b.comment("In-game days before the same player may call the same spirit again, whether they won or lost.")
                .defineInRange("spirit_communion_cooldown_days", 3, 0, 1000);
        ARENA_RADIUS = b.comment("Blocks from the circle's centre beyond which the called spirit is put back. Players come and go freely.")
                .defineInRange("spirit_communion_arena_radius", 16, 4, 128);
        TIME_LIMIT_TICKS = b.comment("Ticks the spirit stays before it fades (12000 is ten minutes).")
                .defineInRange("spirit_communion_time_limit_ticks", 12_000, 200, 1_000_000);
        CONDITION.put(Spirit.FIRE, b.comment("Whether Ifrit can only be called by day under a clear sky. Off: any weather and time.").define(CONDITION_KEYS.get(Spirit.FIRE), true));
        CONDITION.put(Spirit.WATER, b.comment("Whether Undine can only be called in the rain or within 16 blocks of water. Off: anywhere.").define(CONDITION_KEYS.get(Spirit.WATER), true));
        CONDITION.put(Spirit.WIND, b.comment("Whether Sylphide can only be called above Y 100 or in a thunderstorm. Off: at any height.").define(CONDITION_KEYS.get(Spirit.WIND), true));
        CONDITION.put(Spirit.EARTH, b.comment("Whether War Gnome can only be called underground (below Y 40). Off: at any height.").define(CONDITION_KEYS.get(Spirit.EARTH), true));
        CONDITION.put(Spirit.LIGHT, b.comment("Whether the Light Spirit can only be called at noon under a clear sky in the Overworld. Off: at any time and place.").define(CONDITION_KEYS.get(Spirit.LIGHT), true));
        CONDITION.put(Spirit.DARK, b.comment("Whether the Darkness Spirit can only be called at midnight on a new moon in the Overworld. Off: at any time and place.").define(CONDITION_KEYS.get(Spirit.DARK), true));
        SPEC = b.build();
    }

    private static final Map<String, Object> OVERRIDES = new ConcurrentHashMap<>();

    private EnchantedTensuraConfig() {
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
        return pick("spirit_communion_enabled", ENABLED);
    }

    public static int epCost() {
        return pick("spirit_communion_ep_cost", EP_COST);
    }

    public static int cooldownDays() {
        return pick("spirit_communion_cooldown_days", COOLDOWN_DAYS);
    }

    public static int arenaRadius() {
        return pick("spirit_communion_arena_radius", ARENA_RADIUS);
    }

    public static int timeLimitTicks() {
        return pick("spirit_communion_time_limit_ticks", TIME_LIMIT_TICKS);
    }

    /** The spirits whose condition is asked (their toggles are on). */
    public static Set<Spirit> requiredConditions() {
        Set<Spirit> out = EnumSet.noneOf(Spirit.class);
        for (Spirit s : Spirit.values()) {
            if (pick(CONDITION_KEYS.get(s), CONDITION.get(s))) {
                out.add(s);
            }
        }
        return out;
    }
}
