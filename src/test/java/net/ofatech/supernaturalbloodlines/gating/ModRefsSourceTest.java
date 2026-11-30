package net.ofatech.supernaturalbloodlines.gating;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.core.Part;
import org.junit.jupiter.api.Test;

/**
 * Every mod but NeoForge is optional (#1236): our Java may reach another mod's classes only inside a part that requires that mod, in a mixin whose config
 * plugin applies it only with that mod, or in a file the allow-list names together with a caller whose method checks {@code isLoaded("<mod>")}. Today's
 * offenders are frozen in {@code gating/mod-refs-known.txt}; fixing one means deleting its line. A source scan: the other mods are not on the test runtime
 * classpath.
 */
class ModRefsSourceTest {
    private static final String ALLOW = "src/test/resources/gating/mod-refs-allow.txt";
    private static final String KNOWN = "src/test/resources/gating/mod-refs-known.txt";

    /** {@code <file> | <modid> | <guarding caller file>#<method> | <reason>}. */
    record Allow(String file, String mod, String caller, String method, String reason) {
    }

    static List<Allow> allowList() {
        List<Allow> out = new ArrayList<>();
        for (String[] f : rows(ALLOW, 4)) {
            String[] caller = f[2].split("#", 2);
            assertEquals(2, caller.length, "allow-list caller must be <file>#<method>: " + f[2]);
            out.add(new Allow(f[0], f[1], caller[0], caller[1], f[3]));
        }
        return out;
    }

    /** {@code <file> | <modid>} lines of the known list. */
    static List<String> knownList() {
        return rows(KNOWN, 2).stream().map(f -> f[0] + " | " + f[1]).toList();
    }

    private static List<String[]> rows(String path, int fields) {
        List<String[]> out = new ArrayList<>();
        for (String line : SourceTree.read(path).split("\\R")) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.split("\\|", fields);
            assertEquals(fields, f.length, path + ": expected " + fields + " fields separated by |: " + line);
            for (int i = 0; i < f.length; i++) {
                f[i] = f[i].trim();
            }
            out.add(f);
        }
        return out;
    }

    /** The mods a file may name without anything else: its part's {@code requiredMods}, or what its mixin config applies it with. */
    static Set<String> ownMods(String file) {
        Set<String> mods = new LinkedHashSet<>(GatingScan.partOf(Path.of(file)).map(Part::requiredMods).orElse(List.of()));
        GatingScan.mixinGate(file).ifPresent(mods::addAll);
        return mods;
    }

    static boolean allowed(String file, String mod, List<Allow> allow) {
        return allow.stream().anyMatch(a -> a.file().equals(file) && a.mod().equals(mod) && GatingScan.exists(a.caller())
                && GatingScan.methodBodies(a.caller(), a.method()).stream().anyMatch(b -> GatingScan.guards(b, mod)));
    }

    /** {@code <file> | <mod>} -> the lines, for every ungated reference in the code and every mixin whose target mod its plugin does not check. */
    static Map<String, List<Integer>> offenders() {
        List<Allow> allow = allowList();
        Map<String, List<Integer>> out = new TreeMap<>();
        for (String file : GatingScan.javaFiles()) {
            Set<String> own = ownMods(file);
            for (GatingScan.Ref ref : GatingScan.refs(file)) {
                if (!own.contains(ref.mod()) && !allowed(file, ref.mod(), allow)) {
                    out.computeIfAbsent(file + " | " + ref.mod(), k -> new ArrayList<>()).add(ref.line());
                }
            }
        }
        for (GatingScan.Mixin m : GatingScan.mixins()) {
            for (String mod : m.targetMods()) {
                if (!m.gatedMods().contains(mod)) {
                    out.computeIfAbsent(m.file() + " | " + mod, k -> new ArrayList<>()).add(0);
                }
            }
        }
        return out;
    }

    @Test
    void everyModReferenceSitsInAPartThatNeedsIt() {
        Set<String> known = Set.copyOf(knownList());
        String fresh = offenders().entrySet().stream().filter(e -> !known.contains(e.getKey()))
                .map(e -> e.getKey().replace(" | ", ":" + e.getValue().get(0) + " ") + " (lines " + e.getValue() + ")").collect(Collectors.joining("\n"));
        assertTrue(fresh.isEmpty(), "another mod's classes reached without a gate (gate it, or add an allow-list line naming the guarding caller):\n" + fresh);
    }

    @Test
    void knownListHasNoFixedEntries() {
        Set<String> now = offenders().keySet();
        List<String> fixed = knownList().stream().filter(k -> !now.contains(k)).toList();
        assertTrue(fixed.isEmpty(), "these known offenders are fixed; delete their lines from " + KNOWN + ": " + fixed);
    }

    @Test
    void knownListIsSortedWithOneLinePerFileAndMod() {
        List<String> known = knownList();
        assertEquals(known.stream().sorted().distinct().toList(), known, KNOWN + " must be sorted with no duplicates");
    }

    @Test
    void allowListEntriesStillExist() {
        List<String> bad = new ArrayList<>();
        for (Allow a : allowList()) {
            if (!GatingScan.exists(a.file())) {
                bad.add(a.file() + ": no such file");
            } else if (GatingScan.refs(a.file()).stream().noneMatch(r -> r.mod().equals(a.mod())) || ownMods(a.file()).contains(a.mod())) {
                bad.add(a.file() + " | " + a.mod() + ": not needed (no reference, or the file's part already needs the mod)");
            }
            if (!GatingScan.exists(a.caller())) {
                bad.add(a.caller() + ": no such caller file");
            } else if (GatingScan.methodBodies(a.caller(), a.method()).isEmpty()) {
                bad.add(a.caller() + "#" + a.method() + ": no such method");
            } else if (GatingScan.methodBodies(a.caller(), a.method()).stream().noneMatch(b -> GatingScan.guards(b, a.mod()))) {
                bad.add(a.caller() + "#" + a.method() + ": does not check isLoaded(\"" + a.mod() + "\")");
            }
        }
        assertTrue(bad.isEmpty(), "stale allow-list lines in " + ALLOW + ":\n" + String.join("\n", bad));
    }

    @Test
    void mixinTargetsAreGated() {
        List<GatingScan.Mixin> mixins = GatingScan.mixins();
        assertTrue(mixins.stream().anyMatch(m -> !m.targetMods().isEmpty()), "the scan found no mixin targeting another mod: it is looking in the wrong place");
        Set<String> known = Set.copyOf(knownList());
        List<String> bad = mixins.stream().flatMap(m -> m.targetMods().stream().filter(mod -> !m.gatedMods().contains(mod))
                .map(mod -> m.file() + " | " + mod)).filter(k -> !known.contains(k)).toList();
        assertTrue(bad.isEmpty(), "a mixin targets a mod its config plugin does not check: " + bad);
    }

    // The helpers, on fixed input.

    @Test
    void modOfMapsPackagesNotLookalikes() {
        assertEquals(Optional.of("vampirism"), GatingScan.modOf("de.teamlapen.vampirism.api.VampirismAPI"));
        assertEquals(Optional.of("tensura"), GatingScan.modOf("io.github.manasmods.manascore.race.api.ManasRace"));
        assertEquals(Optional.of("werewolves"), GatingScan.modOf("de.teamlapen.werewolves"));
        assertEquals(Optional.empty(), GatingScan.modOf("de.teamlapen.vampirismfoo.X"));
        assertEquals(Optional.empty(), GatingScan.modOf("net.ofatech.supernaturalbloodlines.shared.vampirism.Ghouls"));
    }

    @Test
    void modOfNamespaceMapsAddons() {
        assertEquals(Optional.of("tensura"), GatingScan.modOfNamespace("manascore_race"));
        assertEquals(Optional.of("tensura"), GatingScan.modOfNamespace("manascore"));
        assertEquals(Optional.of("ascension"), GatingScan.modOfNamespace("ascension"));
        assertEquals(Optional.empty(), GatingScan.modOfNamespace("supernaturalbloodlines"));
        assertEquals(Optional.empty(), GatingScan.modOfNamespace("minecraft"));
    }

    @Test
    void partOfReadsThePackage() {
        assertEquals(Optional.of(Part.ARTIFACTS), GatingScan.partOf(Path.of("parts/artifacts/item/TheCureItem.java")));
        assertEquals(Optional.of(Part.SPECIES_TENSURA), GatingScan.partOf(Path.of(GatingScan.ROOT + "parts/speciestensura/RaceMapper.java")));
        assertEquals(Optional.empty(), GatingScan.partOf(Path.of("parts/speciesrites/SpeciesRitesPart.java")));
        assertEquals(Optional.empty(), GatingScan.partOf(Path.of("core/Part.java")));
    }

    @Test
    void maskHidesCommentsAndStringsButKeepsPositions() {
        String src = "a /* de.teamlapen.vampirism.X */ b // io.github.manasmods\n\"de.teamlapen.werewolves.Y\" c";
        String code = GatingScan.mask(src, false);
        assertEquals(src.length(), code.length());
        assertTrue(!code.contains("teamlapen") && !code.contains("manasmods") && code.contains("\n"), code);
        assertTrue(GatingScan.mask(src, true).contains("de.teamlapen.werewolves.Y"));
    }

    @Test
    void guardsReadsIsLoaded() {
        assertTrue(GatingScan.guards("{ if (ModList.get().isLoaded( \"tensura\" )) x(); }", "tensura"));
        assertTrue(GatingScan.guards("{ return ModList.get().isLoaded(\"werewolves\") && y(); }", "vampirism"), "Werewolves needs Vampirism");
        assertTrue(!GatingScan.guards("{ return ModList.get().isLoaded(\"vampirism\"); }", "werewolves"));
        assertTrue(!GatingScan.guards("{ x(); }", "vampirism"));
    }

    @Test
    void theRealSourcesAreSeen() {
        assertTrue(GatingScan.refs("parts/vampirismtensura/VampirismTensuraPart.java").stream().anyMatch(r -> r.mod().equals("vampirism") || r.mod().equals("tensura")),
                "the scan sees no foreign reference in a file that has them");
        assertTrue(GatingScan.methodBodies("parts/hud/wheel/VampirismGate.java", "loaded").stream().anyMatch(b -> GatingScan.guards(b, "vampirism")),
                "methodBodies/guards miss VampirismGate.loaded");
    }
}
