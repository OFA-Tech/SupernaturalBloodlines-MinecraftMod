package net.ofatech.supernaturalbloodlines.core.rite;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Which rites are open to everyone, which unlock by kind, which by lore (2026-11-21, plan {@code rites-unlock}): the one table the server, the book
 * generator and the tests read. A rite is its path ({@code rite_of_severance}). A gated rite is known when the player is one of its kinds or has read
 * one of its lore sources; a rite that is in neither list does not exist for this table (a test walks the rite files against both). Pure.
 */
public final class RiteUnlockTable {
    /** Where a lore id comes from, for the book's hint and the docs. */
    public static final String KOL = "kol";
    public static final String ESTHER = "esther";
    public static final String FINN = "finn";
    public static final String ELIJAH = "elijah";
    public static final String OLD_RITES = "old_rites";
    public static final String CURSES = "curses";
    public static final String BEAST = "beast";

    /** A gated rite: the kinds that know it from the start of being one, and the lore that teaches it. */
    public record Gate(Set<RiteKind> kinds, Set<String> lore) {
        public Gate {
            kinds = Set.copyOf(kinds);
            lore = Set.copyOf(lore);
        }
    }

    /** Known to everyone from the start: no advancement, no sealed entry. */
    public static final List<String> OPEN = List.of("ancestral_calling", "blood_offering", "hearing_device", "magicule_offering", "purification",
            "purification_holy_water", "rite_of_revelation", "vampire_compass", "rite_of_the_locator", "rite_of_the_locator_original_blood",
            // the family rites of the race forms: open to all, the factory refuses the wrong family
            "rite_of_moon_bound", "rite_of_feast", "rite_of_cocoon", "rite_of_carved_body", "rite_of_flesh", "rite_of_shrink", "rite_of_shed_skin", "rite_of_second_shape");

    public static final Map<String, Gate> GATED;

    /**
     * A rite that exists but whose road is closed (plan 19b: the Raphael rite while Great Sage's own road to Raphael is closed) is not present: nothing is
     * taught or sealed for it, so the book shows neither entry until it opens. Set by the part that owns the rite; nothing is dormant by default.
     */
    public static volatile java.util.function.Predicate<String> dormant = rite -> false;

    static {
        Map<String, Gate> m = new LinkedHashMap<>();
        // R610: whoever casts a rite can learn it before needing its result; the one it is done to need not know it
        put(m, "cleansing_blood", witchesAnd(RiteKind.VAMPIRE, RiteKind.HYBRID));
        kind(m, "augustine", RiteKind.VAMPIRE);
        put(m, "ward_of_daylight", witchesAnd(RiteKind.VAMPIRE));
        // owner 2026-12-13: each ring's rite also crafts and binds in one step (or, for the Resurrection Ring, binds a found one); the same gate as its ward
        put(m, "bind_forge_sun_ring", witchesAnd(RiteKind.VAMPIRE));
        kind(m, "rite_of_the_five", RiteKind.HUNTER);
        // R827, R828: a hunter forges the Phoenix Sword; the shamans' rite of Eight Lives is worked by a witch type on a hunter, or by the hunter
        kind(m, "rite_of_the_phoenix_sword", RiteKind.HUNTER);
        kind(m, "rite_of_eight_lives", RiteKind.HUNTER, RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID);
        kind(m, "alpha_trial", RiteKind.WEREWOLF);
        kind(m, "rite_of_the_frequency", RiteKind.WEREWOLF);
        put(m, "silver_moon", witchesAnd(RiteKind.WEREWOLF));
        kind(m, "werewolf_brother", RiteKind.WEREWOLF);
        kind(m, "doppelganger_blood", RiteKind.WEREWOLF, RiteKind.HYBRID);
        put(m, "rite_of_lineage_reveal", witchesAnd(RiteKind.WEREWOLF));
        put(m, "rite_of_lineage_awaken", witchesAnd(RiteKind.WEREWOLF));
        put(m, "ward_of_the_moon", witchesAnd(RiteKind.WEREWOLF));
        put(m, "bind_forge_moon_ring", witchesAnd(RiteKind.WEREWOLF));
        // jewellery (2026-12-13): each form of a stone is forged and bound by the gate of that stone's ward; vervain is anyone's
        put(m, "bind_forge_sun_necklace", witchesAnd(RiteKind.VAMPIRE));
        put(m, "bind_forge_sun_bracelet", witchesAnd(RiteKind.VAMPIRE));
        put(m, "bind_forge_moon_necklace", witchesAnd(RiteKind.WEREWOLF));
        put(m, "bind_forge_moon_bracelet", witchesAnd(RiteKind.WEREWOLF));
        put(m, "ward_of_vervain", witchesAnd());
        put(m, "bind_forge_vervain_ring", witchesAnd());
        put(m, "bind_forge_vervain_necklace", witchesAnd());
        put(m, "bind_forge_vervain_bracelet", witchesAnd());
        put(m, "hybrid_blood", witchesAnd(RiteKind.HYBRID, RiteKind.VAMPIRE));
        put(m, "original_blood", witchesAnd(RiteKind.ORIGINAL));
        // the curse that binds a hybrid is lifted by the Moon: every hybrid kind (a kill-awakened one starts bound, R24) learns it, with the Originals
        kind(m, "rite_of_the_moon", RiteKind.ORIGINAL, RiteKind.HYBRID);
        // plan 19: the evolution rites and the Rite of Mastery, sealed in the book and known by kind (D5, D15): a witch type works them, a vampire learns that Deus Sanguis exists
        kind(m, "evolve_great_sage", RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID);
        kind(m, "evolve_deus_sanguis", RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID, RiteKind.VAMPIRE);
        // plan 19d: the other addons' Uniques; a werewolf also learns that Butcher exists
        kind(m, "evolve_great_mage", RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID);
        kind(m, "evolve_king_of_curses", RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID);
        kind(m, "evolve_butcher", RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID, RiteKind.WEREWOLF);
        kind(m, "evolve_imitator", RiteKind.SIPHONER, RiteKind.WITCH, RiteKind.TRIBRID);
        // the Ultimates: sealed until Finn's Notes, "the rites of the eclipse" (E7, Q4), or an old page found in a chest (a second road when Finn is out of reach)
        lore(m, "evolve_blood_sovereign", FINN, OLD_RITES);
        lore(m, "evolve_raphael", FINN, OLD_RITES);
        for (String tier : List.of("common", "extra", "unique", "ultimate")) {
            kind(m, "mastery_" + tier, RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID);
        }
        kind(m, "cursed_dagger", RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID);
        // R513, R515: the rites that give a gene
        kind(m, "rite_of_kindred_magic", RiteKind.WITCH, RiteKind.TRIBRID);
        kind(m, "rite_of_the_old_blood", RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID);
        kind(m, "rite_of_the_drained_vessel", RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID);
        kind(m, "rite_of_the_moonblood", RiteKind.WEREWOLF);
        both(m, "rite_of_cloaking", witchesAnd(), KOL);
        both(m, "rite_of_linking", witchesAnd(), ESTHER);
        both(m, "rite_of_severance", witchesAnd(), ESTHER);
        lore(m, "rite_of_the_broken_line", FINN, OLD_RITES);
        lore(m, "rite_of_the_imprisoned_original", FINN, OLD_RITES);
        both(m, "rite_of_the_cure", witchesAnd(), ELIJAH);
        both(m, "rite_of_the_valet_pike", witchesAnd(), BEAST);
        // the rite that starts the Original path: a witch learns it (Esther cast it), and the old page still turns up in chests
        both(m, "immortality", witchesAnd(), OLD_RITES);
        both(m, "ward_of_return", witchesAnd(), OLD_RITES);
        both(m, "bind_resurrection_ring", witchesAnd(), OLD_RITES);
        // the Black Resurrection Stone the Ward of Return takes: Esther's era, as the ward (spec 3.6)
        both(m, "fuse_resurrection_stone", witchesAnd(), OLD_RITES);
        kind(m, "rite_of_the_ward", RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID);
        kind(m, "rite_of_the_door_ward", RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID);
        // plan 20b: the three grand rites of a coven
        kind(m, "coven_moon_ring", RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID);
        kind(m, "coven_sun_ring", RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID);
        for (String grand : List.of("fete_des_benedictions", "night_watch", "great_harvest")) {
            kind(m, grand, RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID);
        }
        // plan 25: the Greater Spirits are called with the same notes that open the lines of the Originals; the egg they forge opens with them.
        // Calling a spirit is a witch art (the 50,000 EP is its real gate), so a witch type knows them without Finn
        for (String element : List.of("fire", "water", "wind", "earth", "light", "dark")) {
            both(m, "rite_of_elemental_communion_" + element, witchesAnd(), FINN);
        }
        both(m, "rite_of_the_hero_egg", witchesAnd(), FINN);
        lore(m, "curse_magicule_drain", CURSES);
        lore(m, "curse_skill_seal", CURSES);
        lore(m, "curse_insanity", CURSES);
        lore(m, "curse_susceptibility", CURSES);
        GATED = java.util.Collections.unmodifiableMap(m);
    }

    private RiteUnlockTable() {
    }

    private static void kind(Map<String, Gate> m, String rite, RiteKind first, RiteKind... more) {
        Set<RiteKind> kinds = EnumSet.of(first, more);
        m.put(rite, new Gate(kinds, Set.of()));
    }

    private static void lore(Map<String, Gate> m, String rite, String first, String... more) {
        m.put(rite, new Gate(Set.of(), Stream.concat(Stream.of(first), Arrays.stream(more)).collect(Collectors.toSet())));
    }

    private static void both(Map<String, Gate> m, String rite, Set<RiteKind> kinds, String lore) {
        m.put(rite, new Gate(kinds, Set.of(lore)));
    }

    private static void put(Map<String, Gate> m, String rite, Set<RiteKind> kinds) {
        m.put(rite, new Gate(kinds, Set.of()));
    }

    /** The witch types (witch, siphoner, tribrid; a heretic is a siphoner for the rites, {@link RiteKinds}) and these: who casts what they cast. */
    private static Set<RiteKind> witchesAnd(RiteKind... more) {
        Set<RiteKind> kinds = EnumSet.of(RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID);
        kinds.addAll(Arrays.asList(more));
        return kinds;
    }

    public static boolean isOpen(String rite) {
        return OPEN.contains(rite);
    }

    public static boolean isGated(String rite) {
        return GATED.containsKey(rite);
    }

    /** The gated rites a player of these kinds knows from being them (not what they have read). */
    public static Set<String> knownByKinds(Set<RiteKind> kinds) {
        Set<String> out = new LinkedHashSet<>();
        GATED.forEach((rite, gate) -> {
            if (gate.kinds().stream().anyMatch(kinds::contains)) {
                out.add(rite);
            }
        });
        return out;
    }

    /** The gated rites a lore source teaches, in table order; empty for a lore id that teaches nothing. */
    public static List<String> taughtBy(String lore) {
        List<String> out = new ArrayList<>();
        GATED.forEach((rite, gate) -> {
            if (gate.lore().contains(lore)) {
                out.add(rite);
            }
        });
        return out;
    }

    /** What {@code /bloodline rites learn|forget} and the Admin page take: {@code all}, each gated rite and each lore id. */
    public static List<String> choices() {
        List<String> out = new ArrayList<>();
        out.add("all");
        out.addAll(GATED.keySet());
        out.addAll(loreIds());
        return out;
    }

    /** Whether a lore source is a Torn Page (the others are the two grimoires, read where they already are). */
    public static boolean isPage(String lore) {
        return !lore.equals(KOL) && !lore.equals(ESTHER);
    }

    /** Every lore id the table names. */
    public static Set<String> loreIds() {
        Set<String> out = new LinkedHashSet<>();
        GATED.values().forEach(g -> out.addAll(g.lore()));
        return out;
    }

    /** Whether a rite is known to a player of these kinds who has read these lore sources; an open rite always is. */
    public static boolean knows(String rite, Set<RiteKind> kinds, Set<String> lore) {
        if (isOpen(rite)) {
            return true;
        }
        Gate gate = GATED.get(rite);
        return gate != null && (gate.kinds().stream().anyMatch(kinds::contains) || gate.lore().stream().anyMatch(lore::contains));
    }
}
