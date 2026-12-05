package net.ofatech.supernaturalbloodlines.gating;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.core.Part;
import org.junit.jupiter.api.Test;

/**
 * Every mod but NeoForge is optional (#1236): our Java may reach another mod's classes only inside a part that requires that mod, in a mixin whose config
 * plugin applies it only with that mod, or in a file the allow-list names together with a guard that holds ({@link #guardProblem}). Today's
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
        for (String[] f : GatingScan.knownRows(ALLOW, 4)) {
            String[] caller = f[2].split("#", 2);
            assertEquals(2, caller.length, "allow-list caller must be <file>#<method>: " + f[2]);
            out.add(new Allow(f[0], f[1], caller[0], caller[1], f[3]));
        }
        return out;
    }

    /** The known list's {@code <file> | <modid> | <references>} lines: the references an offender has today, so a listed file cannot gain new ones. */
    static Map<String, Integer> knownCounts() {
        Map<String, Integer> out = new java.util.LinkedHashMap<>();
        for (String[] f : GatingScan.knownRows(KNOWN, 3)) {
            out.put(f[0] + " | " + f[1], Integer.parseInt(f[2]));
        }
        return out;
    }

    /** {@code <file> | <modid>} of each known line, in file order. */
    static List<String> knownList() {
        return List.copyOf(knownCounts().keySet());
    }

    /** The offenders that are not known, or that name the mod more often than their known line says. */
    static Map<String, List<Integer>> fresh(Map<String, List<Integer>> offenders, Map<String, Integer> known) {
        Map<String, List<Integer>> out = new java.util.TreeMap<>();
        offenders.forEach((key, lines) -> {
            if (!known.containsKey(key) || lines.size() > known.get(key)) {
                out.put(key, lines);
            }
        });
        return out;
    }

    /** The mods a file may name without anything else: its part's {@code requiredMods}, or what its mixin config applies it with. */
    static Set<String> ownMods(String file) {
        Set<String> mods = new LinkedHashSet<>(GatingScan.partOf(Path.of(file)).map(Part::requiredMods).orElse(List.of()));
        GatingScan.mixinGate(file).ifPresent(mods::addAll);
        return mods;
    }

    /**
     * Why the allow line {@code file | mod | caller#member} does not hold, or null when it does. The one rule both {@link #allowed} and
     * {@link #allowListEntriesStillExist} use. {@code caller#member} must exist: a method, a constructor, or a top-level {@code static boolean} flag
     * ({@link GatingScan#flagInitializers}).
     * <ul>
     * <li>{@code caller} is {@code file} itself: a body of the member checks {@code mod} ({@link GatingScan#gates}, or a call to a gate helper).</li>
     * <li>Otherwise the member's body (for a flag: the caller file) must name {@code file}'s class, and one of: a body checks {@code isLoaded("<mod>")} or
     * calls a gate helper ({@link #callsAGate}); a non-negated check of a part that needs {@code mod} comes before that name; the caller sits where
     * {@code mod} is sure (its part needs it, its mixin is applied only with it); or the caller is itself allowed by a non-self-guard line (one whose caller is not that file).</li>
     * </ul>
     * A guard counts only before the use (the first use of the mod's classes in a self-guard, the first mention of the file's class otherwise), not negated
     * (except as the whole condition of an early {@code if (!isLoaded(..)) return;}) and not as a side of {@code ||}.
     * A gate inside a block that closes before the use does not count.
     * shortcut: "before" is text order in the member, not control flow (the header of an earlier if, {@code if (gate) {} use();}, passes); prove it with a parser if that ever lets a bug through.
     */
    static String guardProblem(String file, String caller, String member, String mod, List<Allow> allow, Set<String> seen) {
        if (!GatingScan.exists(caller)) {
            return caller + ": no such caller file";
        }
        List<String> bodies = GatingScan.memberBodies(caller, member);
        if (bodies.isEmpty()) {
            return caller + "#" + member + ": no such method or top-level static boolean flag";
        }
        if (caller.equals(file)) {
            return bodies.stream().anyMatch(b -> {
                int use = GatingScan.firstUse(file, b, mod);
                return GatingScan.gates(b, mod, use) || callsAGate(caller, b, mod, use);
            }) ? null : caller + "#" + member + ": does not check isLoaded(\"" + mod + "\") (nor a part that needs it, nor a gate helper) before its first use of " + mod;
        }
        String name = file.substring(file.lastIndexOf('/') + 1, file.length() - ".java".length());
        boolean flag = GatingScan.methodBodies(caller, member).isEmpty();
        boolean sure = ownMods(caller).contains(mod) || allowedCaller(caller, mod, allow, seen);
        boolean named = false;
        for (String b : bodies) {
            int at = flag ? (GatingScan.mentionAt(GatingScan.mask(SourceTree.read(GatingScan.ROOT + caller), true), name) < 0 ? -1 : b.length()) : GatingScan.mentionAt(b, name);
            if (at < 0) {
                continue;
            }
            named = true;
            if (sure || GatingScan.gates(b, mod, at) || callsAGate(caller, b, mod, at)) {
                return null;
            }
        }
        return named ? caller + "#" + member + ": names " + name + " but does not check isLoaded(\"" + mod + "\") (nor a part that needs it before the name, nor a gate helper),"
                + " and " + caller + " is neither in such a part nor allowed for " + mod
                : caller + "#" + member + ": does not name " + name + (flag ? " anywhere in " + caller : "") + ", so it is no way into it";
    }

    static String guardProblem(String file, String caller, String member, String mod) {
        return guardProblem(file, caller, member, mod, allowList(), new HashSet<>());
    }

    /** Whether {@code caller} is itself an allowed file for {@code mod} (a line for a mod that requires it counts, GatingScan.REQUIRES), its own line holding; cycles do not count. */
    private static boolean allowedCaller(String caller, String mod, List<Allow> allow, Set<String> seen) {
        for (Allow a : allow) {
            // a self-guard line (caller == file) guards one member of a file that loads without the mod: it starts no chain
            if (a.file().equals(caller) && !a.caller().equals(a.file()) && GatingScan.covers(a.mod(), mod)) {
                Set<String> path = new HashSet<>(seen);
                if (path.add(a.file() + " | " + a.mod()) && guardProblem(a.file(), a.caller(), a.method(), a.mod(), allow, path) == null) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Whether {@code body} calls a gate helper for {@code mod}: a no-argument method of {@code caller} itself ({@code loaded()}) or of a class in the same folder
     * or one of ours it imports ({@code VampirismGate.loaded()}) whose whole body is {@code return <isLoaded calls joined by &&>;} ({@link #isGateBody}), before index
     * {@code before}, not negated (but for an early return) and no side of {@code ||} ({@link GatingScan#gateBefore}).
     */
    static boolean callsAGate(String caller, String body, String mod, int before) {
        String dir = caller.substring(0, caller.lastIndexOf('/') + 1);
        Matcher m = Pattern.compile("(?<![\\w$.])(?:(\\w+)\\.)?(\\w+)\\(\\s*\\)").matcher(body);
        while (m.find() && m.start() < before) {
            String file = m.group(1) == null ? caller : helperFile(caller, dir, m.group(1));
            if (GatingScan.exists(file) && GatingScan.methodBodies(file, m.group(2)).stream().anyMatch(b -> isGateBody(b) && GatingScan.guards(b, mod))
                    && GatingScan.gateBefore(body, List.of("(?<![\\w$.])" + Pattern.quote(m.group().replaceAll("\\s+", ""))), before)) {
                return true;
            }
        }
        return false;
    }

    /** The file of class {@code name} as {@code caller} sees it: in its folder, or one of ours it imports. */
    private static String helperFile(String caller, String dir, String name) {
        if (GatingScan.exists(dir + name + ".java")) {
            return dir + name + ".java";
        }
        Matcher imp = Pattern.compile("import\\s+net\\.ofatech\\.supernaturalbloodlines\\.([\\w.]+)\\." + Pattern.quote(name) + "\\s*;")
                .matcher(GatingScan.mask(SourceTree.read(GatingScan.ROOT + caller), false));
        return imp.find() ? imp.group(1).replace('.', '/') + "/" + name + ".java" : dir + name + ".java";
    }

    /** A gate helper's body: {@code return} one plain isLoaded call, or several joined by {@code &&} (a helper such as RiteLinks.available() gates each of them). */
    static boolean isGateBody(String body) {
        Matcher r = Pattern.compile("(?s)\\{\\s*return\\s([^;]*);\\s*}").matcher(body);
        return r.matches() && java.util.Arrays.stream(r.group(1).split("&&")).allMatch(GatingScan::isPlainIsLoaded);
    }

    static boolean allowed(String file, String mod, List<Allow> allow) {
        return allow.stream().anyMatch(a -> a.file().equals(file) && a.mod().equals(mod) && guardProblem(file, a.caller(), a.method(), mod, allow, new HashSet<>()) == null);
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
                    out.computeIfAbsent(m.file() + " | " + mod, k -> new ArrayList<>()).add(GatingScan.mixinLine(m.file()));
                }
            }
        }
        return out;
    }

    @Test
    void everyModReferenceSitsInAPartThatNeedsIt() {
        String fresh = fresh(offenders(), knownCounts()).entrySet().stream()
                .map(e -> e.getKey().replace(" | ", ":" + e.getValue().get(0) + " ") + " (lines " + e.getValue() + ")").collect(Collectors.joining("\n"));
        assertTrue(fresh.isEmpty(), "another mod's classes reached without a gate (gate it, or add an allow-list line naming the guarding caller):\n" + fresh);
    }

    @Test
    void aListedFileThatGainsAReferenceIsFresh() {
        Map<String, List<Integer>> now = Map.of("a.java | tensura", List.of(3, 9));
        assertTrue(fresh(now, Map.of("a.java | tensura", 2)).isEmpty(), "the references a known line counts are not fresh");
        assertEquals(Set.of("a.java | tensura"), fresh(now, Map.of("a.java | tensura", 1)).keySet(), "a new reference in a listed file is hidden");
        assertEquals(Set.of("a.java | tensura"), fresh(now, Map.of()).keySet());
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
        List<Allow> allow = allowList();
        for (Allow a : allow) {
            if (!GatingScan.exists(a.file())) {
                bad.add(a.file() + ": no such file");
            } else if (GatingScan.refs(a.file()).stream().noneMatch(r -> r.mod().equals(a.mod())) || ownMods(a.file()).contains(a.mod())) {
                bad.add(a.file() + " | " + a.mod() + ": not needed (no reference, or the file's part already needs the mod)");
            }
            String problem = guardProblem(a.file(), a.caller(), a.method(), a.mod(), allow, new HashSet<>());
            if (problem != null) {
                bad.add(problem);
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
        assertEquals(Optional.of(Part.SPECIES_RITES), GatingScan.partOf(Path.of(GatingScan.ROOT + "parts/speciesrites/SpeciesRitesPart.java")));
        assertEquals(Optional.empty(), GatingScan.partOf(Path.of("parts/nosuchpart/Foo.java")));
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
        assertTrue(GatingScan.guards("{ return ModList.get().isLoaded(\"werewolves\") && y(); }", "vampirism"), "GatingScan.REQUIRES: a Werewolves check guards Vampirism");
        assertTrue(!GatingScan.guards("{ return ModList.get().isLoaded(\"vampirism\"); }", "werewolves"));
        assertTrue(!GatingScan.guards("{ x(); }", "vampirism"));
        assertTrue(!GatingScan.guards("{ if (!ModList.get().isLoaded(\"tensura\")) { log(); } x(); }", "tensura"), "a negated check that does not leave");
        assertTrue(!GatingScan.guards("{ boolean off = !ModList.get().isLoaded(\"tensura\"); x(); }", "tensura"), "a negated check that does not leave");
        assertTrue(!GatingScan.guards("{ if (!ModList.get().isLoaded(\"tensura\") && y) return; x(); }", "tensura"), "an early return on more than the gate");
        assertTrue(GatingScan.guards("{ if (!ModList.get().isLoaded(\"tensura\")) return; x(); }", "tensura"), "an early return on the gate alone");
        assertTrue(GatingScan.guards("{ if (!net.neoforged.fml.ModList.get().isLoaded(\"tensura\")) { return 0; } x(); }", "tensura"));
        assertTrue(!GatingScan.guards("{ if (ModList.get().isLoaded(\"tensura\") || DEV) x(); }", "tensura"), "a side of ||");
        assertTrue(!GatingScan.guards("{ if (DEV || ModList.get().isLoaded(\"tensura\")) x(); }", "tensura"));
        assertTrue(GatingScan.guards("{ if (DEV && ModList.get().isLoaded(\"tensura\")) x(); }", "tensura"), "control: && keeps the guard");
        String after = "{ Foo.x(); if (ModList.get().isLoaded(\"tensura\")) y(); }";
        assertTrue(!GatingScan.guardBefore(after, "tensura", "{ ".length()), "a guard after the use");
        assertTrue(GatingScan.guardBefore(after, "tensura", after.indexOf("y()")), "control: a guard before the use");
    }

    @Test
    void gateHelperCallsAreReadInOrderAndNotNegated() {
        String wheel = "parts/hud/wheel/TensuraUse.java";
        String ok = "{ if (TensuraGate.loaded()) TensuraUse.x(); }";
        assertTrue(callsAGate(wheel, ok, "tensura", ok.indexOf("TensuraUse")));
        String negated = "{ if (!TensuraGate.loaded()) { log(); } TensuraUse.x(); }";
        assertTrue(!callsAGate(wheel, negated, "tensura", negated.indexOf("TensuraUse")), "a negated helper call that does not leave");
        String exit = "{ if (!TensuraGate.loaded()) return null; TensuraUse.x(); }";
        assertTrue(callsAGate(wheel, exit, "tensura", exit.indexOf("TensuraUse")), "an early return on the helper alone");
        String or = "{ if (TensuraGate.loaded() || DEV) TensuraUse.x(); }";
        assertTrue(!callsAGate(wheel, or, "tensura", or.indexOf("TensuraUse")), "a helper call on a side of ||");
        String late = "{ TensuraUse.x(); if (TensuraGate.loaded()) y(); }";
        assertTrue(!callsAGate(wheel, late, "tensura", late.indexOf("TensuraUse")), "a helper call after the use");
    }

    @Test
    void gatesAlsoReadsAPartThatNeedsTheMod() {
        assertTrue(GatingScan.gates("{ if (EnabledParts.isEnabled(\"speciesRites\")) x(); }", "enchanted"), "the species rites part needs Enchanted");
        assertTrue(!GatingScan.gates("{ if (EnabledParts.isEnabled(\"species\")) x(); }", "enchanted"), "the species part needs Vampirism only");
        assertTrue(GatingScan.gates("{ if (EnabledParts.snapshot().contains(Part.VAMPIRISM_TENSURA)) x(); }", "tensura"));
        assertTrue(!GatingScan.gates("{ if (EnabledParts.isEnabled(\"hud\")) x(); }", "vampirism"), "the hud part needs no mod");
        assertTrue(!GatingScan.gates("{ if (EnabledParts.isEnabled(\"species\")) x(); }", "werewolves"));
        assertTrue(!GatingScan.gates("{ if (!EnabledParts.isEnabled(\"speciesRites\")) return; x(); }", "enchanted"), "a negated part check never counts");
        assertTrue(!GatingScan.gates("{ if (!EnabledParts.snapshot().contains(Part.SPECIES_RITES)) return; x(); }", "enchanted"));
        assertTrue(!GatingScan.partCheckBefore("{ Foo.x(); if (EnabledParts.isEnabled(\"speciesRites\")) y(); }", "enchanted", "{ ".length()), "a part check after the name");
    }

    @Test
    void flagsAreTopLevelStaticFieldsWithAPlainInitializer() {
        String src = "class A {\n static final boolean F = ModList.get().isLoaded(\"vampirism\");\n static final boolean N = !ModList.get().isLoaded(\"vampirism\");\n"
                + " final boolean I = ModList.get().isLoaded(\"vampirism\");\n void m() { boolean L = ModList.get().isLoaded(\"vampirism\"); }\n"
                + " static class B { static final boolean G = ModList.get().isLoaded(\"vampirism\"); }\n}";
        assertEquals(1, GatingScan.flagInitializers(src, "F").size());
        assertEquals(0, GatingScan.flagInitializers(src, "N").size(), "a negated initializer");
        for (String loose : List.of("ModList.get().isLoaded(\"vampirism\") || DEV", "ModList.get().isLoaded(\"vampirism\") ? false : true", "ModList.get().isLoaded(\"vampirism\") == false")) {
            assertEquals(0, GatingScan.flagInitializers("class A {\n static final boolean X = " + loose + ";\n}", "X").size(), "not a plain isLoaded: " + loose);
        }
        assertEquals(0, GatingScan.flagInitializers(src, "I").size(), "not static");
        assertEquals(0, GatingScan.flagInitializers(src, "L").size(), "a local variable");
        assertEquals(0, GatingScan.flagInitializers(src, "G").size(), "a nested class's field");
    }

    @Test
    void theGuardRuleReadsFlagsPartsAndMixins() {
        String actions = "parts/hud/client/vampirism/ClientActions.java";
        assertEquals(null, guardProblem(actions, "parts/hud/client/ClientLoadout.java", "VAMPIRISM", "vampirism"), "a flag field of a file that names the class");
        assertEquals(null, guardProblem("parts/hud/tensura/FeedContext.java", "mixin/hud/VampireRaceFeedMixin.java", "supernaturalbloodlines$needsFood", "vampirism"),
                "a mixin applied only with the mod");
        assertEquals(null, guardProblem("shared/tensura/SkillOwners.java", "parts/speciestensura/RankSkills.java", "register", "tensura"), "a caller in a part that needs the mod");
        assertEquals(null, guardProblem("parts/hud/wheel/TensuraUse.java", "parts/hud/wheel/TensuraGate.java", "press", "tensura"), "a call of the file's own gate helper");
        assertTrue(isGateBody("{ return ModList.get().isLoaded(\"tensura\"); }"));
        assertTrue(isGateBody("{ return ModList.get().isLoaded(\"modopedia\") && ModList.get().isLoaded(\"enchanted\"); }"), "several plain checks joined by &&");
        assertTrue(!isGateBody("{ return ModList.get().isLoaded(\"enchanted\") && DEV; }"), "&& with something else");
        for (String loose : List.of("ModList.get().isLoaded(\"tensura\") || DEV", "ModList.get().isLoaded(\"tensura\") ? false : true", "ModList.get().isLoaded(\"tensura\") == false")) {
            assertTrue(!isGateBody("{ return " + loose + "; }"), "a gate helper must return a plain isLoaded: " + loose);
        }
        // a self-guard line starts no chain: PlayerRaces#of guards PlayerRaces itself, not what another of its members calls
        List<Allow> laundered = new ArrayList<>(allowList());
        laundered.add(new Allow("shared/NewVampThing.java", "vampirism", "shared/supernatural/PlayerRaces.java", "of", "test"));
        assertTrue(!allowedCaller("shared/supernatural/PlayerRaces.java", "vampirism", laundered, new HashSet<>()), "a self-guard line gave trusted-caller credit");
        assertTrue(guardProblem("shared/supernatural/PlayerRaces.java", "shared/supernatural/PlayerRaces.java", "of", "vampirism") == null, "control: the self-guard itself holds");
        assertEquals(null, guardProblem("parts/hud/wheel/TensuraModes.java", "parts/hud/wheel/TensuraProvider.java", "entry", "tensura"),
                "a caller that is itself allowed for the mod");
        assertTrue(guardProblem(actions, "parts/hud/client/ClientLoadout.java", "VAMPIRISM", "tensura") != null, "a flag for another mod");
        assertTrue(guardProblem(actions, "parts/hud/HudPart.java", "nope", "vampirism") != null, "a missing member");
        // local variables are no flags (the review's counter-examples)
        assertTrue(guardProblem("parts/hud/client/vampirism/VampireBlood.java", "parts/hud/client/LiveHud.java", "vampirism", "vampirism") != null, "a local of LiveHud.tick");
        assertTrue(guardProblem("parts/artifacts/werewolves/WolfsbaneRules.java", "parts/artifacts/ArtifactsPart.java", "werewolves", "werewolves") != null, "a local of init");
        assertTrue(guardProblem("parts/hud/bite/WerewolfBite.java", "parts/hud/bite/BiteService.java", "wolfForm", "werewolves") != null, "a local of context");
        // the guarding member must name the file it lets in
        assertTrue(guardProblem("parts/hud/Foo.java", "parts/speciestensura/RankSkills.java", "register", "tensura") != null, "a part caller that never names the file");
        assertTrue(guardProblem("parts/hud/Foo.java", "parts/hud/HudPart.java", "init", "enchanted") != null, "HudPart.init's species checks let no unnamed file in");
        assertTrue(guardProblem("parts/hud/Foo.java", "parts/hud/HudPart.java", "init", "vampirism") != null, "an isLoaded check lets no unnamed file in");
        assertTrue(guardProblem("parts/hud/client/tensura/TensuraSlots.java", "parts/hud/client/HudModeState.java", "TENSURA", "tensura") != null,
                "a flag of a file that never names the class");
    }

    @Test
    void mixinOffendersCarryTheAnnotationLine() {
        assertTrue(GatingScan.mixinLine("mixin/hud/VampireRaceFeedMixin.java") > 1);
    }

    @Test
    void theRealSourcesAreSeen() {
        assertTrue(GatingScan.refs("parts/vampirismtensura/VampirismTensuraPart.java").stream().anyMatch(r -> r.mod().equals("vampirism") || r.mod().equals("tensura")),
                "the scan sees no foreign reference in a file that has them");
        assertTrue(GatingScan.methodBodies("parts/hud/wheel/VampirismGate.java", "loaded").stream().anyMatch(b -> GatingScan.guards(b, "vampirism")),
                "methodBodies/guards miss VampirismGate.loaded");
    }
}
