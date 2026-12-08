package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.ConfigAccess;

/**
 * The part's own config file. Values are readable once the config has loaded; before that the defaults count.
 * It is a COMMON config: Tensura's undead checks also run on the client (the player's own screens and effects), so the
 * server's and the clients' "undead_treatment_enabled" and "layers" should match.
 */
public final class SpeciesTensuraConfig {
    public static final String FILE = SupernaturalBloodlines.MODID + "-species_tensura.toml";
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.ConfigValue<List<? extends String>> LAYERS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> RANK_SKILLS;
    private static final ModConfigSpec.BooleanValue UNDEAD_TREATMENT;
    private static final ModConfigSpec.BooleanValue APEX_ENABLED;
    private static final ModConfigSpec.DoubleValue EVOLUTION_MULTIPLIER;
    private static final ModConfigSpec.BooleanValue SIRE_LINK;
    private static final ModConfigSpec.BooleanValue SUBORDINATES_JOIN;
    private static final ModConfigSpec.IntValue MAX_TENSURA_MEMBERS;
    private static volatile Boolean subordinatesJoinOverride;
    private static volatile Integer maxTensuraMembersOverride;
    private static final ModConfigSpec.BooleanValue HUMAN_LIKE_DYNAMIC;
    private static final ModConfigSpec.BooleanValue HUMAN_LIKE_BY_EVOLUTION;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> HUMAN_LIKE_EXTRA;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> HUMAN_LIKE_REMOVED;
    private static final ModConfigSpec.BooleanValue SIRE_NAMING;
    private static final ModConfigSpec.BooleanValue SEVERANCE_CLEARS_NAME;
    private static final ModConfigSpec.BooleanValue RESIRE_NAMING_REWARD;

    private static volatile Boolean severanceClearsNameOverride;
    private static volatile Boolean resireNamingRewardOverride;
    private static volatile Boolean undeadOverride;
    private static volatile Boolean apexOverride;
    private static volatile Boolean sireLinkOverride;
    private static volatile Boolean sireNamingOverride;
    // what the server of the world this client joined says for the three keys clients also read (null: use the local file)
    private static volatile LayerTable pushedTable;
    private static volatile Boolean pushedUndead;
    private static volatile Boolean pushedApex;

    /** A string-list option parsed into a table; parsed again only when the config hands out a new list (a reload). */
    private static final class Cached<T> {
        private final String key;
        private final String want;
        private final Supplier<List<? extends String>> raw;
        private final Function<List<String>, ParsedTable<T>> parser;
        private volatile List<? extends String> from;
        private volatile T table;
        private volatile List<String> rejected = List.of();

        Cached(String key, String want, Supplier<List<? extends String>> raw, Function<List<String>, ParsedTable<T>> parser) {
            this.key = key;
            this.want = want;
            this.raw = raw;
            this.parser = parser;
            this.table = parser.apply(List.of()).table();
        }

        T get() {
            List<? extends String> entries;
            try {
                entries = raw.get();
            } catch (IllegalStateException notLoaded) {
                return table;
            }
            if (entries != from) {
                ParsedTable<T> p = parser.apply(entries.stream().map(String.class::cast).toList());
                for (String bad : p.rejected()) {
                    SupernaturalBloodlines.LOGGER.error("{}: ignoring invalid {} entry '{}' (want {})", FILE, key, bad, want);
                }
                table = p.table();
                rejected = p.rejected();
                from = entries;
            }
            return table;
        }

        List<String> rejected() {
            get();
            return rejected;
        }
    }

    private static final Cached<LayerTable> LAYER_TABLE;
    private static final Cached<RankSkillTable> RANK_TABLE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("The Tensura layer of each species. The race is never replaced (R100).");
        LAYERS = b.comment("\"SPECIES=skill,skill|maxMagiculeBonus|maxAuraBonus|treatAsUndead\" (bonuses are fractions, 0.2 = +20%).",
                        "SPECIES is a species name or VAMPIRE (a Vampirism vampire with no species). A skill without a namespace is a Tensura one.",
                        "An entry replaces the default of the same key; a bad entry is ignored: it is logged at ERROR when the config loads and ops are told in chat on login.")
                .defineListAllowEmpty("layers", LayerTable.DEFAULTS, () -> "", o -> o instanceof String);
        RANK_SKILLS = b.comment("Tensura skills of a werewolf rank (Werewolves only): \"RANK=skill,skill\" with RANK ALPHA, TRUE_ALPHA or BORN_LEVEL5",
                        "(a born werewolf of level 5). A skill without a namespace is a Tensura one. The race never changes; only skills this mod granted are taken back.",
                        "An entry replaces the default of the same key; a bad entry is ignored: it is logged at ERROR when the config loads and ops are told in chat on login.")
                .defineListAllowEmpty("rank_skills", RankSkillTable.DEFAULTS, () -> "", o -> o instanceof String);
        UNDEAD_TREATMENT = b.comment("Tensura treats a player whose layer says undead as undead. That is wider than holy damage: Tensura's own undead rules apply,",
                        "such as holy and light damage x3, holy exposure, infection immunity and Enervation on food. A plain Vampirism vampire (VAMPIRE) counts too,",
                        "so it goes from x1.5 to Tensura's x3 holy damage and tensura_holy_vs_vampire (vampirism_tensura config) has no effect on it.",
                        "Common config: keep it equal on the server and the clients.",
                        "Off: the layers still grant skills and bonuses, but Tensura's undead checks are left alone.")
                .define("undead_treatment_enabled", true);
        APEX_ENABLED = b.comment("Offer the apex race of the player's species in Tensura's evolution screen (R100). Off: no apex option; species keep working.",
                        "Common config: the evolution screen is built on the client too, so keep it equal on the server and the clients.")
                .define("apex_evolutions_enabled", true);
        EVOLUTION_MULTIPLIER = b.comment("A player with a species gets this multiple of the EP Tensura credits them (kills, and everything else that raises max aura and magicule). 1.0 turns the bonus off.",
                        "It speeds up EP gain only: the evolution requirements and their progress are Tensura's own. The old name says 'progress' because it used to scale the progress; the key is kept so existing configs keep their value.",
                        "Applied as a modifier on Tensura's aura and magicule gain attributes, refreshed within 10 seconds of a change.")
                .defineInRange("evolution_progress_multiplier", 1.25, 1.0, 10.0);
        SUBORDINATES_JOIN = b.comment("R149: a Tensura subordinate of a pack member (or of a member's recruited wolf) is itself a member of the pack: it keeps Tensura's own orders, gets the pack's Regeneration, Roar and protection, and counts for a fraction toward the pack bonus. Off: none join, and those that did are released.")
                .define("tensura_subordinates_join", true);
        MAX_TENSURA_MEMBERS = b.comment("Most Tensura subordinates one whole pack counts as members.")
                .defineInRange("max_tensura_members_per_pack", 6, 0, 24);
        SIRE_LINK = b.comment("A sired creature or player becomes the sire's Tensura subordinate (its permanent owner is the sire). R101.",
                        "Tensura then treats the pair as owner and subordinate: the sired cannot hurt the sire or the sire's other sired (the sire can still hurt them),",
                        "they count as allied, and a demon lord sire's harvest festival gifts them. Off: no link is made or removed.")
                .define("sire_subordinate_link_enabled", true);
        SIRE_NAMING = b.comment("Siring names the sired player in Tensura, automatically (R101). The name is the sired's own current name, so it only",
                        "makes the two mods compatible. It needs no consent and Tensura's playerNaming game rule and the sired's nameable toggle do not block it.",
                        "The sire pays Tensura's naming cost and the sired gets Tensura's EP and stat reward, as for a real LOW naming: never a race evolution.",
                        "It is tried when the link is made and when the sired or the sire logs in, and needs the sire online with enough magicule.",
                        "It needs sire_subordinate_link_enabled. Off: siring names nobody.")
                .define("sire_naming_enabled", true);
        SEVERANCE_CLEARS_NAME = b.comment("The Rite of Severance (R101b) also clears the sired player's Tensura name when the severed sire is their Tensura owner,",
                        "so someone else can name them later. The EP and stats the naming gave are kept. An owner that is not the severed sire is left alone, and so is the name.",
                        "Off: the severance frees the owner and the name stays.")
                .define("severance_clears_name", true);
        RESIRE_NAMING_REWARD = b.comment("A sire naming a player whose name a severance cleared pays Tensura's EP and stat reward again, as a first naming does.",
                        "Off: that re-naming still names the player and the sire still pays Tensura's cost, but the sired gets no EP and stat reward a second time.",
                        "Only a sire's naming of their bound or severed sired is affected; a naming by anyone else is Tensura's own.")
                .define("resire_naming_reward", true);
        HUMAN_LIKE_DYNAMIC = b.comment("Which races are human-like (human blood, who may be turned or take a species): read from Tensura's human_like tag and the evolutions of those races",
                        "(minus undead, daemon and the vampire line), plus our own. Off: Tensura's five base races and the evolved races this mod lists.")
                .define("human_like_dynamic", true);
        HUMAN_LIKE_BY_EVOLUTION = b.comment("For the bloodline and biology checks (Rites of Immortality, Ancestral Calling, the Five, the Doppelganger rite, human blood), a race is also human-like when",
                        "a race ahead of it on its evolution line is: Lizardman (Dragonewt), Ogre (Kijin), Goblin (Hobgoblin). Read from Tensura's real evolution graph. Off: only the set above.",
                        "Perception (a race form that passes as human) and the groups are not affected. The OP's per-world removals still win.")
                .define("humanlike_by_evolution", true);
        HUMAN_LIKE_EXTRA = b.comment("Races that are human-like on top of the above, as \"namespace:race\". An OP also edits this per world with the humanlike commands.")
                .defineListAllowEmpty("human_like_extra", List.of(), () -> "", o -> o instanceof String);
        HUMAN_LIKE_REMOVED = b.comment("Races that are not human-like even if the above says so, as \"namespace:race\". Applied before human_like_extra.")
                .defineListAllowEmpty("human_like_removed", List.of(), () -> "", o -> o instanceof String);
        SPEC = b.build();
        LAYER_TABLE = new Cached<>("layers", "SPECIES=skill,skill|magicule|aura|undead", LAYERS::get, LayerTable::parse);
        RANK_TABLE = new Cached<>("rank_skills", "ALPHA|TRUE_ALPHA|BORN_LEVEL5=skill,skill", RANK_SKILLS::get, RankSkillTable::parse);
    }

    private SpeciesTensuraConfig() {}

    private static final java.util.regex.Pattern RACE_ID = java.util.regex.Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static volatile Boolean humanLikeDynamicOverride;
    private static volatile List<String> humanLikeExtraOverride;
    private static volatile List<String> humanLikeRemovedOverride;

    /** A line of {@code human_like_extra} or {@code human_like_removed}: a race id, {@code namespace:path}. */
    public static boolean validRaceId(String line) {
        return line != null && RACE_ID.matcher(line).matches();
    }

    public static boolean humanLikeDynamic() {
        Boolean forced = humanLikeDynamicOverride;
        return forced != null ? forced : read(HUMAN_LIKE_DYNAMIC);
    }

    private static volatile Boolean humanLikeByEvolutionOverride;

    public static boolean humanLikeByEvolution() {
        Boolean forced = humanLikeByEvolutionOverride;
        return forced != null ? forced : read(HUMAN_LIKE_BY_EVOLUTION);
    }

    /** For tests: null goes back to the config. */
    public static void overrideHumanLikeByEvolution(Boolean value) {
        humanLikeByEvolutionOverride = value;
    }

    public static List<String> humanLikeExtra() {
        List<String> forced = humanLikeExtraOverride;
        return forced != null ? forced : ConfigAccess.get(HUMAN_LIKE_EXTRA).stream().map(String.class::cast).filter(SpeciesTensuraConfig::validRaceId).toList();
    }

    public static List<String> humanLikeRemoved() {
        List<String> forced = humanLikeRemovedOverride;
        return forced != null ? forced : ConfigAccess.get(HUMAN_LIKE_REMOVED).stream().map(String.class::cast).filter(SpeciesTensuraConfig::validRaceId).toList();
    }

    /** For tests: null goes back to the config. */
    public static void overrideHumanLike(Boolean dynamic, List<String> extra, List<String> removed) {
        humanLikeDynamicOverride = dynamic;
        humanLikeExtraOverride = extra;
        humanLikeRemovedOverride = removed;
    }

    public static LayerTable table() {
        LayerTable pushed = pushedTable;
        return pushed != null ? pushed : LAYER_TABLE.get();
    }

    /** Client side: the server's values for {@code layers}, {@code undead_treatment_enabled} and {@code apex_evolutions_enabled} win over this client's own file until {@link #clearPushed}. */
    public static void applyPushed(List<String> layers, boolean undead, boolean apex) {
        pushedTable = LayerTable.parse(layers).table();
        pushedUndead = undead;
        pushedApex = apex;
    }

    public static void clearPushed() {
        pushedTable = null;
        pushedUndead = null;
        pushedApex = null;
    }

    /** What this side's own config says for the three keys clients also read, ignoring anything pushed: what a server sends its clients. */
    public static List<String> localLayers() {
        return ConfigAccess.get(LAYERS).stream().map(String.class::cast).toList();
    }

    public static boolean localUndeadTreatment() {
        return read(UNDEAD_TREATMENT);
    }

    public static boolean localApexEnabled() {
        return read(APEX_ENABLED);
    }

    public static RankSkillTable rankSkills() {
        return RANK_TABLE.get();
    }

    /** The config entries (layers, rank_skills) that could not be used. Parsing them also logs each one at ERROR, so call it when the config loads. */
    public static List<String> rejectedEntries() {
        List<String> all = new ArrayList<>(LAYER_TABLE.rejected());
        all.addAll(RANK_TABLE.rejected());
        return all;
    }

    /** For tests: null goes back to the config. */
    public static void overrideUndeadTreatment(Boolean value) {
        undeadOverride = value;
    }

    /** For tests: simulates the apex hook being off. Null goes back to the config. */
    public static void overrideApexEnabled(Boolean value) {
        apexOverride = value;
    }

    /** For tests: null goes back to the config. */
    public static void overrideSubordinatesJoin(Boolean value) {
        subordinatesJoinOverride = value;
    }

    /** For tests: null goes back to the config. */
    public static void overrideMaxTensuraMembers(Integer value) {
        maxTensuraMembersOverride = value;
    }

    public static boolean subordinatesJoin() {
        Boolean forced = subordinatesJoinOverride;
        return forced != null ? forced : read(SUBORDINATES_JOIN);
    }

    public static int maxTensuraMembers() {
        Integer forced = maxTensuraMembersOverride;
        return forced != null ? forced : ConfigAccess.get(MAX_TENSURA_MEMBERS);
    }

    /** For tests: null goes back to the config. */
    public static void overrideSireLink(Boolean value) {
        sireLinkOverride = value;
    }

    /** For tests: null goes back to the config. */
    public static void overrideSireNaming(Boolean value) {
        sireNamingOverride = value;
    }

    /** For tests: null goes back to the config. */
    public static void overrideSeveranceClearsName(Boolean value) {
        severanceClearsNameOverride = value;
    }

    /** For tests: null goes back to the config. */
    public static void overrideResireNamingReward(Boolean value) {
        resireNamingRewardOverride = value;
    }

    public static boolean severanceClearsName() {
        Boolean forced = severanceClearsNameOverride;
        return forced != null ? forced : read(SEVERANCE_CLEARS_NAME);
    }

    public static boolean resireNamingReward() {
        Boolean forced = resireNamingRewardOverride;
        return forced != null ? forced : read(RESIRE_NAMING_REWARD);
    }

    public static boolean sireLink() {
        Boolean forced = sireLinkOverride;
        return forced != null ? forced : read(SIRE_LINK);
    }

    public static boolean sireNaming() {
        Boolean forced = sireNamingOverride;
        return forced != null ? forced : read(SIRE_NAMING);
    }

    private static boolean read(ModConfigSpec.BooleanValue value) {
        return ConfigAccess.get(value);
    }

    public static boolean apexEnabled() {
        Boolean forced = apexOverride;
        if (forced != null) {
            return forced;
        }
        if (pushedApex != null) {
            return pushedApex;
        }
        return ConfigAccess.get(APEX_ENABLED);
    }

    public static double evolutionMultiplier() {
        return ConfigAccess.get(EVOLUTION_MULTIPLIER);
    }

    public static boolean undeadTreatment() {
        Boolean forced = undeadOverride;
        if (forced != null) {
            return forced;
        }
        if (pushedUndead != null) {
            return pushedUndead;
        }
        return ConfigAccess.get(UNDEAD_TREATMENT);
    }
}
