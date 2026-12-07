package net.ofatech.supernaturalbloodlines.core.rite;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import org.junit.jupiter.api.Test;

/**
 * R610: whoever casts a rite can learn it in normal play before they need its result; the one it is done to need not know it. Walks the whole
 * {@link RiteUnlockTable}: every rite's casters learn it by their kind or by a Torn Page that drops from a chest, never only by a command, and no rite is
 * known only to those who already are what it makes.
 */
class RiteCasterInvariantTest {
    private static final Path ROOT = root();
    private static final Pattern LORE = Pattern.compile("\"supernaturalbloodlines:rite_lore\"\\s*:\\s*\"([a-z_]+)\"");

    private static Path root() {
        Path base = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(base.resolve("src/main/java"))) {
            base = base.getParent();
        }
        return base;
    }

    private static Set<RiteKind> of(Species s) {
        return RiteKinds.of(s, false, false, false);
    }

    private static final Set<Set<RiteKind>> WITCH_TYPES = Arrays.stream(Species.values()).filter(Species::witchType).map(RiteCasterInvariantTest::of).collect(Collectors.toSet());
    private static final Set<Set<RiteKind>> HYBRIDS = Arrays.stream(Species.values()).filter(Species::hybridType).map(RiteCasterInvariantTest::of).collect(Collectors.toSet());
    private static final Set<Set<RiteKind>> VAMPIRE = Set.of(RiteKinds.of(Species.NONE, true, false, false));
    private static final Set<Set<RiteKind>> WOLF = Set.of(RiteKinds.of(Species.NONE, false, true, false));
    private static final Set<Set<RiteKind>> HUNTER = Set.of(RiteKinds.of(Species.NONE, false, false, true));
    private static final Set<Set<RiteKind>> ORIGINAL = Set.of(of(Species.ORIGINAL));

    @SafeVarargs
    private static Set<Set<RiteKind>> casters(Set<Set<RiteKind>>... groups) {
        Set<Set<RiteKind>> out = new HashSet<>();
        Arrays.stream(groups).forEach(out::addAll);
        return out;
    }

    /** Who starts the rite when it is not a witch type (the witch types start every rite not listed here, as in the factories and the show). */
    private static final Map<String, Set<Set<RiteKind>>> CASTERS = Map.ofEntries(
            Map.entry("cleansing_blood", casters(WITCH_TYPES, VAMPIRE, HYBRIDS)),
            Map.entry("augustine", casters(VAMPIRE)),
            Map.entry("ward_of_daylight", casters(VAMPIRE, WITCH_TYPES)),
            Map.entry("rite_of_the_five", casters(HUNTER)),
            Map.entry("rite_of_the_phoenix_sword", casters(HUNTER)),
            Map.entry("alpha_trial", casters(WOLF)),
            Map.entry("rite_of_the_frequency", casters(WOLF)),
            Map.entry("silver_moon", casters(WOLF, WITCH_TYPES)),
            Map.entry("werewolf_brother", casters(WOLF)),
            Map.entry("doppelganger_blood", casters(WOLF, HYBRIDS)),
            Map.entry("rite_of_lineage_reveal", casters(WOLF, WITCH_TYPES)),
            Map.entry("rite_of_lineage_awaken", casters(WOLF, WITCH_TYPES)),
            Map.entry("ward_of_the_moon", casters(WOLF, WITCH_TYPES)),
            Map.entry("hybrid_blood", casters(HYBRIDS, VAMPIRE, WITCH_TYPES)),
            Map.entry("original_blood", casters(ORIGINAL, WITCH_TYPES)),
            Map.entry("rite_of_the_moon", casters(ORIGINAL, HYBRIDS)),
            Map.entry("rite_of_kindred_magic", casters(Set.of(of(Species.WITCH)), Set.of(of(Species.TRIBRID)))),
            Map.entry("rite_of_the_moonblood", casters(WOLF)));

    /** What a rite makes of its subject: the kinds the subject has afterwards and did not have before. */
    private static final Map<String, Set<RiteKind>> MAKES = Map.of(
            "immortality", Set.of(RiteKind.ORIGINAL),
            "rite_of_lineage_awaken", Set.of(RiteKind.WEREWOLF, RiteKind.HYBRID),
            "doppelganger_blood", Set.of(RiteKind.HYBRID),
            "rite_of_kindred_magic", Set.of(RiteKind.WITCH),
            "rite_of_the_old_blood", Set.of(RiteKind.VAMPIRE),
            "rite_of_the_drained_vessel", Set.of(RiteKind.SIPHONER),
            "rite_of_the_moon", Set.of(RiteKind.HYBRID, RiteKind.WEREWOLF));

    /** The lore ids a chest holds a Torn Page of: found by walking, not by a boss or a command. */
    private static Set<String> looted() throws IOException {
        Set<String> out = new HashSet<>();
        try (Stream<Path> files = Files.list(ROOT.resolve("src/main/resources/data/supernaturalbloodlines/loot_table/chests"))) {
            for (Path p : files.toList()) {
                Matcher m = LORE.matcher(Files.readString(p));
                while (m.find()) {
                    out.add(m.group(1));
                }
            }
        }
        return out;
    }

    @Test
    void everyRitesCastersLearnItWithoutACommand() throws IOException {
        Set<String> looted = looted();
        List<String> bad = new ArrayList<>();
        RiteUnlockTable.GATED.forEach((rite, gate) -> {
            boolean paged = gate.lore().stream().anyMatch(looted::contains);
            for (Set<RiteKind> caster : CASTERS.getOrDefault(rite, WITCH_TYPES)) {
                if (!paged && !RiteUnlockTable.knows(rite, caster, Set.of())) {
                    bad.add(rite + ": a caster of kinds " + caster + " cannot learn it (kinds " + gate.kinds() + ", lore " + gate.lore() + ")");
                }
            }
        });
        assertTrue(bad.isEmpty(), bad.size() + " casters:\n" + String.join("\n", bad));
    }

    @Test
    void noRitesOnlySourceIsBeingWhatItMakes() throws IOException {
        Set<String> looted = looted();
        List<String> bad = new ArrayList<>();
        MAKES.forEach((rite, makes) -> {
            RiteUnlockTable.Gate gate = RiteUnlockTable.GATED.get(rite);
            boolean outside = gate.kinds().stream().anyMatch(k -> !makes.contains(k)) || gate.lore().stream().anyMatch(looted::contains);
            if (!outside) {
                bad.add(rite + " is learned only by being " + makes + " (kinds " + gate.kinds() + ", lore " + gate.lore() + ")");
            }
        });
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }

    @Test
    void theCursesPageDropsWithEnchantedCursesToo() throws IOException {
        String mod = Files.readString(ROOT.resolve("src/main/resources/data/supernaturalbloodlines/loot_modifiers/curses_in_ancient_places.json"));
        assertTrue(mod.contains("\"enchantedCurses\"") && mod.contains("neoforge:or"), "Insanity and Susceptibility need only Enchanted Curses: their page must drop without Tensura");
    }

    @Test
    void finnsRitesDropAsPagesWhenTheBossesAreOff() throws IOException {
        Path file = ROOT.resolve("src/main/resources/data/supernaturalbloodlines/loot_modifiers/finn_pages_without_finn.json");
        assertTrue(Files.isRegularFile(file), "no page drops Finn's rites when the bosses part is off");
        String mod = Files.readString(file);
        assertTrue(mod.contains("neoforge:not") && mod.contains("\"bosses\""), "the page must drop only while the bosses part is off");
        assertTrue(looted().contains(RiteUnlockTable.FINN), "no chest holds Finn's page");
    }
}
