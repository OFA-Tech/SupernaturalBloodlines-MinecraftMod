package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.ofatech.supernaturalbloodlines.core.race.MapRules;
import net.ofatech.supernaturalbloodlines.core.race.RaceKindTable;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.ConfigAccess;

/**
 * Plan 23 Task 10: config switches for race mapping from Tensura reincarnation picks to supernatural kinds.
 * Each mapping can be turned off independently. Level floors for Bloodfiends follow the existing
 * VampireSyncConfig.race_level_floor pattern when bloodfiend_to_vampire is on.
 */
public final class RaceMapperConfig {
    public static final String FILE = SupernaturalBloodlines.MODID + "-race_mapper.toml";
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue BLOODFIEND_TO_VAMPIRE;
    private static final ModConfigSpec.BooleanValue DIREWOLF_TO_WEREWOLF;
    private static final ModConfigSpec.BooleanValue SPIRIT_WOLF_TO_WEREWOLF;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> BLOODFIEND_LEVEL_FLOORS;

    private static final ModConfigSpec.BooleanValue ENABLED;
    private static final ModConfigSpec.BooleanValue GHOUL;
    private static final ModConfigSpec.BooleanValue WOLVES;
    private static final ModConfigSpec.BooleanValue BEASTFOLK;
    private static final ModConfigSpec.BooleanValue LOGIN;
    private static final Map<String, ModConfigSpec.BooleanValue> BY_KEY;

    private static volatile Boolean bloodfiendOverride;
    private static volatile Boolean direwolfOverride;
    private static volatile Boolean spiritWolfOverride;
    private static final Map<String, Boolean> OVERRIDES = new ConcurrentHashMap<>();

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Race mapping: Tensura reincarnation picks -> supernatural factions.",
                "Only a player's own pick (reincarnation menu open) triggers mapping; admin commands and mod writes never do.");
        ENABLED = b.comment("Master switch: off, no race gives a kind. Nobody already mapped is changed.").define("race_map_enabled", true);
        GHOUL = b.comment("tensura:ghoul gives a Ghoul in transition (vampire faction level 1, the Ghoul flag).").define("race_map_ghoul", true);
        WOLVES = b.comment("The Mysticism wolves (direwolf, spirit, fang, star, tempest, frost, scorch, divine) give the werewolves as an Omega, born.")
                .define("race_map_wolves", true);
        BEASTFOLK = b.comment("The Beastfolk line (beastfolk, beast lord, spirit beast, divine beast) gives the werewolves as an Omega, born.")
                .define("race_map_beastfolk", true);
        LOGIN = b.comment("Once at login, a player whose race maps and who lacks the kind is mapped, with a message.").define("race_map_login", true);
        BLOODFIEND_TO_VAMPIRE = b.comment("Ascension Bloodfiend races join the Vampirism vampire faction at level floors (see bloodfiend_level_floors).",
                        "Off: Bloodfiend picks keep their Tensura race with no faction change.")
                .define("bloodfiend_to_vampire", true);
        DIREWOLF_TO_WEREWOLF = b.comment("Mysticism direwolf joins the Werewolves werewolf faction as an Omega (level 1, no rank).",
                        "Off: direwolf picks keep their Tensura race with no faction change.")
                .define("direwolf_to_werewolf", true);
        SPIRIT_WOLF_TO_WEREWOLF = b.comment("Mysticism spirit wolf races join the Werewolves werewolf faction as an Omega (level 1, no rank).",
                        "Off: spirit wolf picks keep their Tensura race with no faction change.")
                .define("spirit_wolf_to_werewolf", true);
        BLOODFIEND_LEVEL_FLOORS = b.comment("\"race=level\": a Bloodfiend race raises the Vampirism level to at least level when picked.",
                        "Defaults: fledgling=1, kindred=4, noble=7, elder=10, progenitor=max (-1).")
                .defineListAllowEmpty("bloodfiend_level_floors", List.of(
                        "ascension:fledgling_bloodfiend=1",
                        "ascension:kindred_bloodfiend=4",
                        "ascension:blood_noble=7",
                        "ascension:elder_bloodfiend=10",
                        "ascension:progenitor_bloodfiend=-1"), () -> "", o -> o instanceof String);
        SPEC = b.build();
        BY_KEY = Map.of("race_map_enabled", ENABLED, "race_map_ghoul", GHOUL, "race_map_wolves", WOLVES, "race_map_beastfolk", BEASTFOLK,
                "race_map_login", LOGIN);
    }

    private RaceMapperConfig() {}

    /** The switches that apply to a pick of {@code raceId}: the wolves switch folds in the older direwolf and spirit wolf ones for those races. */
    public static MapRules.Switches switches(String raceId) {
        boolean wolves = flag("race_map_wolves");
        if ("mysticism:direwolf".equals(raceId)) {
            wolves &= direwolfToWerewolf();
        } else if (RaceKindTable.isSpiritWolf(raceId)) {
            wolves &= spiritWolfToWerewolf();
        }
        return new MapRules.Switches(flag("race_map_enabled"), flag("race_map_ghoul"), wolves, flag("race_map_beastfolk"), bloodfiendToVampire());
    }

    public static boolean login() {
        return flag("race_map_login");
    }

    private static boolean flag(String key) {
        Boolean forced = OVERRIDES.get(key);
        return forced != null ? forced : read(BY_KEY.get(key));
    }

    /** For tests: a switch by its key; null goes back to the config. */
    public static void override(String key, Boolean value) {
        if (value == null) {
            OVERRIDES.remove(key);
        } else {
            OVERRIDES.put(key, value);
        }
    }

    public static boolean bloodfiendToVampire() {
        Boolean forced = bloodfiendOverride;
        return forced != null ? forced : read(BLOODFIEND_TO_VAMPIRE);
    }

    public static boolean direwolfToWerewolf() {
        Boolean forced = direwolfOverride;
        return forced != null ? forced : read(DIREWOLF_TO_WEREWOLF);
    }

    public static boolean spiritWolfToWerewolf() {
        Boolean forced = spiritWolfOverride;
        return forced != null ? forced : read(SPIRIT_WOLF_TO_WEREWOLF);
    }

    public static List<String> bloodfiendLevelFloors() {
        return ConfigAccess.get(BLOODFIEND_LEVEL_FLOORS).stream().map(String.class::cast).toList();
    }

    private static boolean read(ModConfigSpec.BooleanValue value) {
        return ConfigAccess.get(value);
    }

    /** For tests: null goes back to the config. */
    public static void overrideBloodfiendToVampire(Boolean value) {
        bloodfiendOverride = value;
    }

    /** For tests: null goes back to the config. */
    public static void overrideDirewolfToWerewolf(Boolean value) {
        direwolfOverride = value;
    }

    /** For tests: null goes back to the config. */
    public static void overrideSpiritWolfToWerewolf(Boolean value) {
        spiritWolfOverride = value;
    }
}