package net.ofatech.supernaturalbloodlines.shared.factionguide;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The Guide's Bestiary (spec 7.2, 8.1): every creature a player can discover, the parts and mods it needs, its text and drops, and the tier rule. Pure data;
 * ids are entity id strings, so nothing here loads a class of an optional part or mod. Order is the grid order.
 */
public final class Bestiary {
    public enum Tier { UNKNOWN, SEEN, DEFEATED }

    /** One paragraph key; {@code defeatedOnly} paragraphs show from the Defeated tier, the rest from Seen. */
    public record Para(String key, boolean defeatedOnly) {
    }

    /**
     * @param id      the first member's entity id
     * @param group   {@code bosses} or {@code creatures}
     * @param part    the config key of the part the entry needs ({@code Part.configKey()})
     * @param mods    every mod the entry needs
     * @param drops   item ids (boss rewards for bosses)
     * @param modText the Vampirism guide key that is its lore, or null
     */
    public record Entry(String id, List<String> members, String group, String part, List<String> mods, boolean peaceful, boolean boss, List<Para> paras,
            List<String> drops, String modText) {
        /** Whether this entry is in the run: its part on (none for another mod's creature) and all its mods loaded. */
        public boolean shown(Predicate<String> modLoaded, Predicate<String> partOn) {
            return (part.isEmpty() || partOn.test(part)) && mods.stream().allMatch(modLoaded);
        }

        /** Whether this is one of our hand-written entries (else another mod's creature, added from the registry). */
        public boolean curated() {
            return !paras.isEmpty() || modText != null;
        }
    }

    public static final String KEYS = "supernaturalbloodlines.hub.guide.bestiary.";
    private static final String BOSS_KEYS = "supernaturalbloodlines.hub.guide.boss.";
    private static final String OURS = "supernaturalbloodlines:";
    private static final String SLAIN = "slain:";
    private static final String MOD_TEXT = "guide.vampirism.entity.";
    /** The items Vampirism's guide fills into the {@code %s} of its creature texts, in order (its GuideBook passes them; the lang file only has the holes). */
    private static final java.util.Map<String, List<String>> MOD_TEXT_ITEMS = java.util.Map.of(
            MOD_TEXT + "vampire.text", List.of("vampirism:vampire_fang", "vampirism:vampire_blood_bottle", "vampirism:stake"),
            MOD_TEXT + "advanced_vampire.text", List.of("vampirism:vampire_blood_bottle", "vampirism:vampire_book"),
            MOD_TEXT + "vampire_baron.text", List.of("vampirism:pure_blood_0"),
            MOD_TEXT + "hunter.text", List.of("vampirism:human_heart"));

    /** The item ids a Vampirism creature text names in its {@code %s} holes; empty for a text with none. */
    public static List<String> modTextItems(String key) {
        return MOD_TEXT_ITEMS.getOrDefault(key, List.of());
    }

    private static final List<String> BOSS_MODS = List.of("vampirism", "enchanted", "geckolib");
    private static final List<String> WOLF_BOSS_MODS = List.of("vampirism", "enchanted", "geckolib", "werewolves");
    private static final List<String> SPECIES_WOLF_MODS = List.of("vampirism", "werewolves");
    private static final List<String> VAMPIRISM = List.of("vampirism");
    private static final List<String> WEREWOLVES = List.of("vampirism", "werewolves");
    private static final List<String> SPIRIT_MODS = List.of("enchanted", "tensura");
    private static final List<String> GEAR = List.of("vampirism:amulet", "vampirism:ring", "vampirism:obi_belt");
    private static final List<String> WEREWOLF_DROPS = List.of("werewolves:liver", "werewolves:cracked_bone", "werewolves:pelt", "werewolves:dark_pelt",
            "werewolves:bone_necklace", "werewolves:charm_bracelet", "werewolves:dream_catcher");

    public static final List<Entry> ENTRIES = List.of(
            boss("mikael", BOSS_MODS, "S", List.of("mikaels_stake")),
            boss("klaus", WOLF_BOSS_MODS, "SD", List.of("vampire_blood")),
            boss("elijah", BOSS_MODS, "SD", List.of("the_elixir", "rite_page")),
            boss("kol", BOSS_MODS, "SD", List.of("kol_grimoire")),
            boss("rebekah", BOSS_MODS, "SD", List.of("the_true_cure")),
            boss("finn", BOSS_MODS, "SSD", List.of("esther_grimoire", "rite_page")),
            boss("deucalion", WOLF_BOSS_MODS, "SSDD", List.of()),
            boss("peter_hale", WOLF_BOSS_MODS, "SSDD", List.of("memory_claws")),
            boss("beast_of_gevaudan", WOLF_BOSS_MODS, "SSSD", List.of("mantle_of_the_beast")),
            ours("gevaudan_host", "bosses", "bosses", WOLF_BOSS_MODS, true, List.of()),
            ours("gevaudan_spirit", "bosses", "bosses", WOLF_BOSS_MODS, false, List.of()),
            ours("hybrid_mob", "creatures", "species", SPECIES_WOLF_MODS, false, List.of()),
            ours("werewolf_villager", "creatures", "species", SPECIES_WOLF_MODS, true, List.of()),
            ours("werewolf_wandering_trader", "creatures", "species", SPECIES_WOLF_MODS, true, List.of()),
            ours("light_spirit", "creatures", "enchantedTensura", SPIRIT_MODS, false, List.of("tensura:elemental_essence", OURS + "spirit_contract_light")),
            ours("darkness_spirit", "creatures", "enchantedTensura", SPIRIT_MODS, false, List.of("tensura:elemental_essence", OURS + "spirit_contract_dark")),
            modded("vampirism:vampire", VAMPIRISM, false, MOD_TEXT + "vampire.text", with(List.of("vampirism:vampire_fang", "vampirism:vampire_blood_bottle"), GEAR)),
            modded("vampirism:advanced_vampire", VAMPIRISM, false, MOD_TEXT + "advanced_vampire.text",
                    with(List.of("vampirism:vampire_blood_bottle", "vampirism:blood_bottle", "vampirism:vampire_book"), GEAR)),
            modded("vampirism:vampire_baron", VAMPIRISM, false, MOD_TEXT + "vampire_baron.text",
                    List.of("vampirism:pure_blood_0", "vampirism:pure_blood_1", "vampirism:pure_blood_2", "vampirism:pure_blood_3", "vampirism:pure_blood_4")),
            modded("vampirism:hunter", VAMPIRISM, false, MOD_TEXT + "hunter.text", with(List.of("vampirism:human_heart"), GEAR)),
            modded("vampirism:advanced_hunter", VAMPIRISM, false, MOD_TEXT + "advanced_hunter.text", List.of("vampirism:vampire_blood_bottle", "vampirism:garlic",
                    "vampirism:holy_water_splash_bottle_enhanced", "vampirism:holy_water_splash_bottle_ultimate", "vampirism:pure_salt_water", "vampirism:vampire_book")),
            modded("vampirism:hunter_trainer", VAMPIRISM, false, MOD_TEXT + "hunter_trainer.text", List.of()),
            modded("vampirism:vampire_minion", VAMPIRISM, false, MOD_TEXT + "minion.text", List.of()),
            modded("vampirism:hunter_minion", VAMPIRISM, false, MOD_TEXT + "minion.text", List.of()),
            modded("vampirism:task_master_vampire", VAMPIRISM, true, MOD_TEXT + "taskmaster.text", List.of()),
            modded("vampirism:task_master_hunter", VAMPIRISM, true, MOD_TEXT + "taskmaster.text", List.of()),
            modded("vampirism:villager_converted", VAMPIRISM, false, null, List.of()),
            modded("vampirism:villager_angry", VAMPIRISM, false, null, List.of()),
            // every converted animal type of 1.10.13, the camel, fox and goat too
            new Entry("vampirism:converted_creature", List.of("vampirism:converted_creature", "vampirism:converted_cow", "vampirism:converted_sheep", "vampirism:converted_horse",
                    "vampirism:converted_donkey", "vampirism:converted_mule", "vampirism:converted_camel", "vampirism:converted_fox", "vampirism:converted_goat"),
                    "creatures", "supernatural", VAMPIRISM, false, false, ownP1("vampirism:converted_creature"), List.of(), null),
            modded("vampirism:blinding_bat", VAMPIRISM, false, null, List.of()),
            modded("vampirism:ghost", VAMPIRISM, false, null, List.of()),
            modded("vampirism:remains_defender", VAMPIRISM, false, null, List.of()),
            new Entry("werewolves:werewolf_beast", List.of("werewolves:werewolf_beast", "werewolves:werewolf_survivalist"), "creatures", "supernatural", WEREWOLVES,
                    false, false, ownP1("werewolves:werewolf_beast"), WEREWOLF_DROPS, null),
            modded("werewolves:human_werewolf", WEREWOLVES, false, null, List.of("werewolves:liver", "werewolves:cracked_bone", "vampirism:vampire_book")),
            modded("werewolves:alpha_werewolf", WEREWOLVES, false, null, List.of("werewolves:werewolf_tooth", "werewolves:dark_pelt", "werewolves:white_pelt", "vampirism:vampire_book")),
            modded("werewolves:task_master_werewolf", WEREWOLVES, true, null, List.of()));

    /** The ids the ordinary death listener never credits, the bosses group's members: the bosses' own call sites do (spec 7.4). */
    public static final Set<String> BOSS_IDS = ENTRIES.stream().filter(e -> e.group().equals("bosses")).flatMap(e -> e.members().stream())
            .collect(java.util.stream.Collectors.toUnmodifiableSet());

    /** {@code faction:} ids: the three factions. */
    private static final int FACTION_IDS = 3;
    /** {@code level:} ids: vampire 14, werewolf 14, hunter up to its last level (spec 7.5). */
    private static final int LEVEL_IDS = 45;

    private Bestiary() {
    }

    private static Entry boss(String name, List<String> mods, String tiers, List<String> rewards) {
        List<Para> paras = new ArrayList<>();
        for (int i = 0; i < tiers.length(); i++) {
            paras.add(new Para(BOSS_KEYS + name + ".p" + (i + 1), tiers.charAt(i) == 'D'));
        }
        return new Entry(OURS + name, List.of(OURS + name), "bosses", "bosses", mods, false, true, List.copyOf(paras), rewards.stream().map(r -> OURS + r).toList(), null);
    }

    private static Entry ours(String name, String group, String part, List<String> mods, boolean peaceful, List<String> drops) {
        return new Entry(OURS + name, List.of(OURS + name), group, part, mods, peaceful, false, ownP1(OURS + name), drops, null);
    }

    private static Entry modded(String id, List<String> mods, boolean peaceful, String modText, List<String> drops) {
        return new Entry(id, List.of(id), "creatures", "supernatural", mods, peaceful, false, modText == null ? ownP1(id) : List.of(), drops, modText);
    }

    private static List<Para> ownP1(String id) {
        return List.of(new Para(key(id, "p1"), false));
    }

    private static List<String> with(List<String> a, List<String> b) {
        List<String> out = new ArrayList<>(a);
        out.addAll(b);
        return List.copyOf(out);
    }

    /** {@code supernaturalbloodlines.hub.guide.bestiary.<ns>.<path>.<suffix>} for entry {@code id}. */
    public static String key(String id, String suffix) {
        return KEYS + id.replace(':', '.') + "." + suffix;
    }

    public static String slain(String id) {
        return SLAIN + id;
    }

    /** The entries whose part is on and whose mods are loaded (D5: gated entries are absent, not locked). */
    public static List<Entry> visible(Predicate<String> modLoaded, Predicate<String> partOn) {
        return ENTRIES.stream().filter(e -> e.shown(modLoaded, partOn)).toList();
    }

    /** Defeated by any {@code slain:} member id (peaceful entries have none), else Seen by any {@code met:} member id. */
    public static Tier tier(Entry e, Collection<String> found) {
        if (!e.peaceful() && e.members().stream().anyMatch(m -> found.contains(slain(m)))) {
            return Tier.DEFEATED;
        }
        return e.members().stream().anyMatch(m -> found.contains(FactionGuide.met(m))) ? Tier.SEEN : Tier.UNKNOWN;
    }

    /** Whether the Defeated facts (health, attack, drops) show at {@code t}: from Defeated, and from Seen for a peaceful entry, which has no Defeated tier. */
    public static boolean complete(Entry e, Tier t) {
        return t == Tier.DEFEATED || e.peaceful() && t == Tier.SEEN;
    }

    /** The paragraphs a player reads (and search indexes) at {@code t}: none while Unknown, the Seen ones, and every one once complete. */
    public static List<Para> shown(Entry e, Tier t) {
        if (t == Tier.UNKNOWN) {
            return List.of();
        }
        return complete(e, t) ? e.paras() : e.paras().stream().filter(p -> !p.defeatedOnly()).toList();
    }

    /** The member entity ids of the visible entries: what the tracker looks for. */
    public static Set<String> watched(Predicate<String> modLoaded, Predicate<String> partOn) {
        Set<String> out = new LinkedHashSet<>();
        visible(modLoaded, partOn).forEach(e -> out.addAll(e.members()));
        return out;
    }

    /** The entry {@code typeId} is a member of. */
    public static Optional<Entry> byMember(String typeId) {
        return ENTRIES.stream().filter(e -> e.members().contains(typeId)).findFirst();
    }

    /** Whether a kill of {@code typeId} earns {@code slain:} through the ordinary death listener: a non-peaceful visible member that is not a boss id. */
    public static boolean creditsKill(String typeId, Predicate<String> modLoaded, Predicate<String> partOn) {
        // membership first: this runs for every death in the world
        return !BOSS_IDS.contains(typeId) && byMember(typeId).filter(e -> !e.peaceful() && e.shown(modLoaded, partOn)).isPresent();
    }

    /**
     * The most ids the faction guide's list can hold with every mod present (spec 7.5), every lore book ({@link LoreBooks#worstCaseIds()}) included. The Bestiary's
     * {@code met:} / {@code slain:} ids live in {@link BestiarySaved}; only the creatures a faction chapter unlocks on keep a {@code met:} here.
     */
    public static int worstCaseIds() {
        return FACTION_IDS + LEVEL_IDS + FactionGuide.WATCHED_ITEMS.size() + FactionGuide.WATCHED_CREATURES.size() + LoreBooks.worstCaseIds();
    }

    /** Every member of a curated entry: never added again from the registry, so a gated entry stays absent (D5). */
    public static final Set<String> CURATED_MEMBERS = ENTRIES.stream().flatMap(e -> e.members().stream()).collect(java.util.stream.Collectors.toUnmodifiableSet());

    /** Living types that are not creatures to meet. shortcut: a fixed list, grow it when a pack shows another statue-like living type in the Bestiary. */
    static final Set<String> SKIP = Set.of("minecraft:armor_stand");

    /**
     * Whether a registered entity type gets a registry-made entry: living (has default attributes, which every living type needs), summonable (the player and
     * internal types are not), not skipped and not already one of ours. Projectiles, boats, minecarts, items, displays, markers and parts are not living.
     */
    public static boolean includes(String id, boolean living, boolean summonable) {
        return living && summonable && !SKIP.contains(id) && !CURATED_MEMBERS.contains(id);
    }

    /** Another mod's creature: its name, model and stats come from the game; no lore, no drops, no part (always shown while its mod is loaded). */
    public static Entry auto(String id, boolean boss) {
        return new Entry(id, List.of(id), boss ? "bosses" : "creatures", "", List.of(), false, boss, List.of(), List.of(), null);
    }

    private static final java.util.Map<String, Integer> CURATED_ORDER = java.util.stream.IntStream.range(0, ENTRIES.size()).boxed()
            .collect(java.util.stream.Collectors.toUnmodifiableMap(i -> ENTRIES.get(i).id(), i -> i));

    /** The grid order: by mod (ours first, then by namespace), bosses first in each, ours in their written order, then the rest by id. */
    public static final java.util.Comparator<Entry> ORDER = java.util.Comparator.<Entry, Boolean>comparing(e -> !e.id().startsWith(OURS))
            .thenComparing(e -> FactionGuide.modOf(e.id())).thenComparing(e -> !e.boss())
            .thenComparingInt(e -> CURATED_ORDER.getOrDefault(e.id(), Integer.MAX_VALUE)).thenComparing(Entry::id);
}
