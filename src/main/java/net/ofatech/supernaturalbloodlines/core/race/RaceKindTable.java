package net.ofatech.supernaturalbloodlines.core.race;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * The kind a race gives when it is picked (R347): an exact-id table, never a pattern ({@code mysticism:rimefang_drake} is no fang). Pure.
 * Every Direwolf line is in it, the guitar wolves too.
 */
public final class RaceKindTable {
    public enum Kind { GHOUL, WOLF, BEASTFOLK, BLOODFIEND }

    private static final List<String> SPIRIT_WOLVES = List.of("antumbra", "gale", "glacier", "magic", "molten", "mountain", "ocean", "penumbra", "planet",
            "storm", "string", "volcanic");
    private static final List<String> FANG_COLOURS = List.of("black", "blue", "brown", "green", "purple", "red", "light", "darkness");

    private static final Map<String, Kind> BY_ID = new HashMap<>();
    private static final Map<Kind, List<String>> IDS = new EnumMap<>(Kind.class);
    private static final Set<String> VAMPIRE_LINE = Set.of("tensura:vampire", "tensura:vampire_overcomer", "tensura:vampire_lord", "tensura:divine_vampire");

    static {
        add(Kind.GHOUL, "tensura:ghoul");
        // Base wolf/fang forms that race merge redirects to (a06_wolves.json): mystical_X_fang -> X_fang, nivalis/blazing/amped -> frost/scorch/guitar
        List<String> wolves = new ArrayList<>(List.of("mysticism:direwolf", "mysticism:divine_wolf", "mysticism:star_wolf", "mysticism:tempest_star_wolf",
                "mysticism:frost_wolf", "mysticism:nivalis_frost_wolf", "mysticism:scorch_wolf", "mysticism:blazing_scorch_wolf",
                "mysticism:guitar_wolf", "mysticism:amped_guitar_wolf"));
        SPIRIT_WOLVES.forEach(w -> wolves.add("mysticism:" + w + "_spirit_wolf"));
        for (String colour : FANG_COLOURS) {
            wolves.add("mysticism:" + colour + "_fang");
            wolves.add("mysticism:mystical_" + colour + "_fang");
        }
        wolves.forEach(id -> add(Kind.WOLF, id));
        for (String id : List.of("tensura:beastfolk", "tensura:beast_lord", "tensura:spirit_beast", "tensura:divine_beast")) {
            add(Kind.BEASTFOLK, id);
        }
        for (String id : List.of("ascension:fledgling_bloodfiend", "ascension:kindred_bloodfiend", "ascension:blood_noble", "ascension:elder_bloodfiend",
                "ascension:progenitor_bloodfiend")) {
            add(Kind.BLOODFIEND, id);
        }
    }

    private RaceKindTable() {
    }

    private static void add(Kind kind, String id) {
        BY_ID.put(id, kind);
        IDS.computeIfAbsent(kind, k -> new ArrayList<>()).add(id);
    }

    public static Optional<Kind> kindOf(@Nullable String raceId) {
        return raceId == null ? Optional.empty() : Optional.ofNullable(BY_ID.get(raceId));
    }

    public static List<String> idsOf(Kind kind) {
        return List.copyOf(IDS.getOrDefault(kind, List.of()));
    }

    /** True for a race of a spirit wolf: the ones the {@code spirit_wolf_to_werewolf} switch has always governed. */
    public static boolean isSpiritWolf(@Nullable String raceId) {
        return raceId != null && raceId.startsWith("mysticism:") && raceId.endsWith("_spirit_wolf") && kindOf(raceId).isPresent();
    }

    /** The Tensura vampire line, the Ghoul and the Bloodfiends: a race whose bearer is of the vampires. */
    public static boolean isVampireLine(@Nullable String raceId) {
        return raceId != null && (VAMPIRE_LINE.contains(raceId) || kindOf(raceId).filter(k -> k == Kind.GHOUL || k == Kind.BLOODFIEND).isPresent());
    }

    /** True when {@code raceId} is in the table OR is a known merge source that redirects to a race in the table. Used by the mapper listener to queue mapping for races that will be rewritten before SET_RACE settles. */
    public static boolean hasMergeTarget(@Nullable String raceId) {
        if (raceId == null) {
            return false;
        }
        if (BY_ID.containsKey(raceId)) {
            return true;
        }
        // Known merge sources from a06_wolves.json and a04_bloodfiend.json that redirect to races already in the table
        return raceId.startsWith("mysticism:mystical_") && BY_ID.containsKey(raceId.replace(":mystical_", ":"))
                || raceId.equals("mysticism:nivalis_frost_wolf")
                || raceId.equals("mysticism:blazing_scorch_wolf")
                || raceId.equals("mysticism:amped_guitar_wolf")
                || raceId.startsWith("ascension:") && (raceId.contains("bloodfiend") || raceId.equals("ascension:blood_noble"));
    }
}
