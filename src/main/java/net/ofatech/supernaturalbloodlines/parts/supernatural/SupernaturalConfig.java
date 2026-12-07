package net.ofatech.supernaturalbloodlines.parts.supernatural;

import java.util.EnumMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.ConfigAccess;

/** The part's own config file. The ladders and skills are datapack JSON, not config. */
public final class SupernaturalConfig {
    public static final String FILE = SupernaturalBloodlines.MODID + "-supernatural.toml";
    public static final ModConfigSpec SPEC;

    /** R213: the four Vampirism tweaks, all off by default. */
    public enum Tweak {
        SUNLIGHT_IGNITES_VAMPIRES("tweak_sunlight_ignites_vampires"),
        CLEANSING_ALTAR_DISABLED("tweak_cleansing_altar_disabled"),
        HOSTILE_MOBS_ATTACK_VAMPIRES("tweak_hostile_mobs_attack_vampires"),
        SKELETONS_ATTACK_WEREWOLVES("tweak_skeletons_attack_werewolves");

        public final String key;

        Tweak(String key) {
            this.key = key;
        }
    }

    public static final int DEFAULT_WITCH_MANA_MAX = 100;
    public static final double DEFAULT_WITCH_MANA_REGEN = 2.0;
    public static final double DEFAULT_WITCH_SIPHON_PER_MANA = 5.0;
    public static final double DEFAULT_WITCH_MAGICULE_PER_MANA = 10.0;
    private static final ModConfigSpec.BooleanValue SKILL_MAP_PREVIEWS;
    private static volatile Boolean skillMapPreviewsOverride;
    /** Client side: the server's value, until the client leaves the world. */
    private static volatile Boolean pushedSkillMapPreviews;
    private static final ModConfigSpec.BooleanValue SHOW_ACCURATE_SKILLS;
    private static volatile Boolean showAccurateSkillsOverride;
    /** Client side: the server's value, until the client leaves the world. */
    private static volatile Boolean pushedShowAccurateSkills;
    private static final ModConfigSpec.BooleanValue RITE_COMPLETE_SIGNAL;
    private static final ModConfigSpec.IntValue VAMPIRE_FEED_BLOOD;
    private static final Map<Tweak, ModConfigSpec.BooleanValue> TWEAKS = new EnumMap<>(Tweak.class);
    public static final int DEFAULT_VAMPIRE_FEED_BLOOD = 3;
    private static volatile Boolean riteCompleteOverride;
    private static final Map<Tweak, Boolean> TWEAK_OVERRIDES = new java.util.concurrent.ConcurrentHashMap<>();
    /** Client side: what the server said about the altar, until the client leaves the world. */
    private static volatile Boolean pushedAltarDisabled;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        RITE_COMPLETE_SIGNAL = b.comment("A rite that worked counts for ladder tasks (the RiteCompleteMixin hook on Enchanted's Rite.start). Off: no rite counts for any task.")
                .define("rite_complete_signal", true);
        VAMPIRE_FEED_BLOOD = b.comment("Predator's Thirst (S-VAM-6): the Vampirism blood a bite on a vampire gives when Vampirism gives none for that victim (it is also what a vampire player loses).")
                .defineInRange("vampire_feed_blood", DEFAULT_VAMPIRE_FEED_BLOOD, 1, 20);
        TWEAKS.put(Tweak.SUNLIGHT_IGNITES_VAMPIRES, b.comment("R213: every time Vampirism's own sun damage hurts a player, they are also set on fire for 4 seconds (Vampirism turns fire into its own heavy vampire fire damage). Vampirism's rules decide who is hurt: its level gate, grace period, attributes, Sun Ring, poppet, umbrella and creative.")
                .define(Tweak.SUNLIGHT_IGNITES_VAMPIRES.key, false));
        TWEAKS.put(Tweak.CLEANSING_ALTAR_DISABLED, b.comment("R213: the cleansing altar cannot be used to leave the vampire faction (the click is refused on the server and on every client that has this mod, and the server refuses the revert packet itself from any client). A player who sends that packet without the switch in mind still dies (Vampirism kills on leaving outside hardcore) but stays a vampire. Vampirism's med chair is not touched.")
                .define(Tweak.CLEANSING_ALTAR_DISABLED.key, false));
        TWEAKS.put(Tweak.HOSTILE_MOBS_ATTACK_VAMPIRES, b.comment("R213: zombies, husks, drowned, zombie villagers, skeletons and strays also attack vampire players, whatever Vampirism's own settings say; it takes effect at once, also on mobs already loaded. Other mobs (creepers, zombified piglins, wither skeletons, bogged) are not changed.")
                .define(Tweak.HOSTILE_MOBS_ATTACK_VAMPIRES.key, false));
        TWEAKS.put(Tweak.SKELETONS_ATTACK_WEREWOLVES, b.comment("R213: skeletons and strays also attack werewolf players, whatever Werewolves' own setting says; it takes effect at once, also on mobs already loaded. Does nothing without Werewolves.")
                .define(Tweak.SKELETONS_ATTACK_WEREWOLVES.key, false));
        SKILL_MAP_PREVIEWS = b.comment("R528: the skill map shows the regions of Vampirism and Werewolves you do not belong to greyed out and read-only, so a human can see what the factions offer. Off: you see only your own regions and Supernatural. The server's value reaches every client.")
                .define("skill_map_previews", true);
        SHOW_ACCURATE_SKILLS = b.comment("R560: lock the Vampirism and Werewolves skills and actions that the shows do not have (the list is data/supernaturalbloodlines/show_accurate/locks.json). A locked skill cannot be bought, a locked action is not on the wheel or slots and cannot be toggled; a skill a player already owns is suspended, its points given back, and restored free when this is turned off. Off: everything is as the mods ship it.")
                .define("show_accurate_skills", false);
        WITCH_SPELLS = b.comment("R780: witch types (witch, siphoner, heretic, tribrid) can learn thirteen spells on the skill map and cast them from the wheel and the six slots. Off: the actions are not offered and nothing can be cast; learned nodes are kept.")
                .define("witch_spells", true);
        WITCH_MANA_MAX = b.comment("R781: a witch's mana pool before her tier adds 25 for each mastery level of her best spell. Mana pays for spells unless Tensura's magicule pays (a siphoner or heretic uses the siphon meter).")
                .defineInRange("witch_mana_max", DEFAULT_WITCH_MANA_MAX, 10, 1000);
        WITCH_MANA_REGEN = b.comment("R781: mana a witch gets back each second.")
                .defineInRange("witch_mana_regen_per_second", DEFAULT_WITCH_MANA_REGEN, 0.1, 100.0);
        WITCH_SIPHON_PER_MANA = b.comment("R782: siphon power a spell takes from a siphoner or heretic for each point of mana it would cost (the meter holds 1,000).")
                .defineInRange("witch_siphon_per_mana", DEFAULT_WITCH_SIPHON_PER_MANA, 0.1, 100.0);
        WITCH_MAGICULE_PER_MANA = b.comment("R782: with Tensura, magicule a spell takes for each point of mana it would cost, before Tensura's magic cost multiplier.")
                .defineInRange("witch_magicule_per_mana", DEFAULT_WITCH_MAGICULE_PER_MANA, 0.1, 1000.0);
        WITCH_TENSURA_BOOST = b.comment("R784: with Tensura, witch types get a lower magic cost, faster chanting, faster magicule regeneration and a boost to five elements, by their best spell's mastery tier. Off: the modifiers are taken away.")
                .define("witch_tensura_boost", true);
        WITCH_VADOS_BLOCKS = b.comment("R786: Vados also breaks blocks, as a small explosion at the centre of its blast (claims answer through the explosion event). Off (default): it hurts creatures only.")
                .define("witch_vados_destroys_blocks", false);
        SPEC = b.build();
    }

    private static final ModConfigSpec.BooleanValue WITCH_SPELLS;
    private static final ModConfigSpec.IntValue WITCH_MANA_MAX;
    private static final ModConfigSpec.DoubleValue WITCH_MANA_REGEN;
    private static final ModConfigSpec.DoubleValue WITCH_SIPHON_PER_MANA;
    private static final ModConfigSpec.DoubleValue WITCH_MAGICULE_PER_MANA;
    private static final ModConfigSpec.BooleanValue WITCH_TENSURA_BOOST;
    private static final ModConfigSpec.BooleanValue WITCH_VADOS_BLOCKS;
    private static final Map<String, Object> WITCH_OVERRIDES = new java.util.concurrent.ConcurrentHashMap<>();

    /** For tests: pins one witch setting by its key; null clears it. */
    public static void overrideWitch(String key, Object value) {
        if (value == null) {
            WITCH_OVERRIDES.remove(key);
        } else {
            WITCH_OVERRIDES.put(key, value);
        }
    }

    private static boolean witchBool(String key, ModConfigSpec.BooleanValue v) {
        Object o = WITCH_OVERRIDES.get(key);
        return o instanceof Boolean b ? b : ConfigAccess.get(v);
    }

    private static double witchNum(String key, double fallback) {
        Object o = WITCH_OVERRIDES.get(key);
        return o instanceof Number n ? n.doubleValue() : fallback;
    }

    public static boolean witchSpells() {
        return witchBool("witch_spells", WITCH_SPELLS);
    }

    public static double witchManaMax() {
        return witchNum("witch_mana_max", ConfigAccess.get(WITCH_MANA_MAX));
    }

    public static double witchManaRegen() {
        return witchNum("witch_mana_regen_per_second", ConfigAccess.get(WITCH_MANA_REGEN));
    }

    public static double witchSiphonPerMana() {
        return witchNum("witch_siphon_per_mana", ConfigAccess.get(WITCH_SIPHON_PER_MANA));
    }

    public static double witchMagiculePerMana() {
        return witchNum("witch_magicule_per_mana", ConfigAccess.get(WITCH_MAGICULE_PER_MANA));
    }

    public static boolean witchTensuraBoost() {
        return witchBool("witch_tensura_boost", WITCH_TENSURA_BOOST);
    }

    public static boolean witchVadosBlocks() {
        return witchBool("witch_vados_destroys_blocks", WITCH_VADOS_BLOCKS);
    }

    private SupernaturalConfig() {}

    public static boolean riteCompleteSignal() {
        Boolean pinned = riteCompleteOverride;
        if (pinned != null) {
            return pinned;
        }
        return ConfigAccess.get(RITE_COMPLETE_SIGNAL);
    }

    /** This side's own file only, ignoring anything pushed. */
    public static boolean localSkillMapPreviews() {
        Boolean pinned = skillMapPreviewsOverride;
        return pinned != null ? pinned : ConfigAccess.get(SKILL_MAP_PREVIEWS);
    }

    /** What applies here: the server's value on a client that was told it, else this side's own file. */
    public static boolean skillMapPreviews() {
        Boolean pushed = pushedSkillMapPreviews;
        return pushed != null ? pushed : localSkillMapPreviews();
    }

    /** For tests: pins {@link #localSkillMapPreviews()}; null clears it. */
    public static void overrideSkillMapPreviews(Boolean value) {
        skillMapPreviewsOverride = value;
    }

    public static void applyPushedSkillMapPreviews(boolean on) {
        pushedSkillMapPreviews = on;
    }

    /** This side's own file only, ignoring anything pushed (the server's own decision). */
    public static boolean localShowAccurateSkills() {
        Boolean pinned = showAccurateSkillsOverride;
        return pinned != null ? pinned : ConfigAccess.get(SHOW_ACCURATE_SKILLS);
    }

    /** What applies here: the server's value on a client that was told it, else this side's own file. */
    public static boolean showAccurateSkills() {
        Boolean pushed = pushedShowAccurateSkills;
        return pushed != null ? pushed : localShowAccurateSkills();
    }

    /** For tests: pins {@link #localShowAccurateSkills()}; null clears it. */
    public static void overrideShowAccurateSkills(Boolean value) {
        showAccurateSkillsOverride = value;
    }

    public static void applyPushedShowAccurateSkills(boolean on) {
        pushedShowAccurateSkills = on;
    }

    public static int vampireFeedBlood() {
        return ConfigAccess.get(VAMPIRE_FEED_BLOOD);
    }

    /** For tests: pins {@link #riteCompleteSignal()}; null clears it. */
    public static void overrideRiteCompleteSignal(Boolean value) {
        riteCompleteOverride = value;
    }

    /** This side's own file only (a server's, or a client's own), ignoring anything pushed. */
    public static boolean localTweak(Tweak t) {
        Boolean pinned = TWEAK_OVERRIDES.get(t);
        if (pinned != null) {
            return pinned;
        }
        return ConfigAccess.get(TWEAKS.get(t));
    }

    /** What applies here: the altar tweak is the server's value on a client that was told it; the others are this side's own file (they run on the server only). */
    public static boolean tweak(Tweak t) {
        Boolean pushed = t == Tweak.CLEANSING_ALTAR_DISABLED ? pushedAltarDisabled : null;
        return pushed != null ? pushed : localTweak(t);
    }

    /** For tests: pins one tweak; null clears it. */
    public static void overrideTweak(Tweak t, Boolean value) {
        if (value == null) {
            TWEAK_OVERRIDES.remove(t);
        } else {
            TWEAK_OVERRIDES.put(t, value);
        }
    }

    /** Client side: the server's value of {@code tweak_cleansing_altar_disabled} wins over this client's file until {@link #clearPushed}. */
    public static void applyPushedAltar(boolean disabled) {
        pushedAltarDisabled = disabled;
    }

    public static void clearPushed() {
        pushedAltarDisabled = null;
        pushedSkillMapPreviews = null;
        pushedShowAccurateSkills = null;
    }
}
