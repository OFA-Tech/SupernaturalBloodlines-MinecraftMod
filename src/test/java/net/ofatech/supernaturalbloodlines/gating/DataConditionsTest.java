package net.ofatech.supernaturalbloodlines.gating;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.core.Part;
import org.junit.jupiter.api.Test;

/**
 * Every mod but NeoForge is optional (#1236): a data file may name another mod's ids only under a load condition that guarantees that mod, or in a folder
 * only that mod reads. Today's offenders are frozen in {@code gating/data-known.txt}; fixing one means deleting its line. Source text only (the JSON is
 * parsed, no mod class is loaded).
 *
 * <p>A condition guarantees mod X when it is {@code neoforge:mod_loaded X}, or {@code supernaturalbloodlines:part_enabled P} with X in
 * {@code P.requiredMods()} (an {@code anyOf} mod of a part is not guaranteed). The list of a {@code neoforge:conditions} is AND-ed, so one condition that
 * guarantees X is enough. A condition inside an object covers that object (and a key whose value carries it), as in {@code resourcepacks/vampirism_blood}.
 */
class DataConditionsTest {
    private static final String KNOWN = "src/test/resources/gating/data-known.txt";
    private static final String RESOURCES = "src/main/resources/";
    private static final String RITES = "data/supernaturalbloodlines/enchanted/circle_magic/rite/";
    private static final String OWN = "supernaturalbloodlines";
    private static final Pattern ID = Pattern.compile("^[a-z0-9_.-]+:[a-z0-9_./-]+$");
    private static final Set<String> NO_MOD_NAMESPACES = Set.of(OWN, "minecraft", "c", "neoforge");

    /**
     * Paths only one mod's code reads: a resource pack that registers only when its mod is loaded ({@code SupernaturalBloodlines.java},
     * {@code AddPackFindersEvent}), and a file read only by a mod-gated class ({@code TensuraProvider} reads {@code tensura_kinds.json}).
     */
    private static final Map<String, String> PACK_MODS = Map.of("resourcepacks/vampirism_blood/", "vampirism",
            "data/supernaturalbloodlines/wheel/tensura_kinds.json", "tensura");
    /** Our own loaders ({@code LadderTable}, {@code SkillTable}) drop a rung, task or skill whose {@code mod}/{@code mods}/{@code part}/{@code parts} is missing, or a {@code tensura} or {@code vampirism} skill without that mod; see {@link #loaderGuard}. */
    private static final String LOADER_FOLDER = "data/supernaturalbloodlines/supernatural/";
    /**
     * Files whose other-mod ids are harmless data, with the reason. {@code overlaps.json}: {@code OverlapTable.parse} only splits each key into a {@code PowerRef} (no registry or mod
     * lookup); {@code Dedup}, {@code WheelGate} and {@code WheelCatalogue} match a group only against powers actually on the player's wheel, and skip a group with fewer than two
     * sides present, so a member of a missing mod never matches anything; every look at another mod's side goes through {@code VampirismGate.loaded()} or
     * {@code TensuraGate.loaded()} first.
     */
    private static final Map<String, String> PASS_FILES = Map.of("data/supernaturalbloodlines/wheel/overlaps.json",
            "power keys compared only against the powers on the wheel, and another mod's side is read only behind VampirismGate/TensuraGate.loaded(); an absent mod's key never matches");
    /** Folders (the segment after {@code data/<ns>/}) only one mod reads, whatever the namespace. */
    private static final Map<String, String> FOLDER_MODS = Map.of("enchanted", "enchanted", "curios", "curios", "accessories", "accessories",
            "enhancedcelestials2core", "enhancedcelestials2core");

    // The scan.

    /** Every JSON the scan reads, relative to {@code src/main/resources}, with forward slashes. */
    static List<String> dataFiles() {
        Path root = SourceTree.root().resolve(RESOURCES);
        List<String> out = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".json")).toList()) {
                String rel = root.relativize(p).toString().replace('\\', '/');
                if (rel.startsWith("data/") || rel.startsWith("resourcepacks/") || rel.matches("assets/[^/]+/modopedia/.*")) {
                    out.add(rel);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.stream().sorted().toList();
    }

    static JsonElement json(String file) {
        return JsonParser.parseString(SourceTree.read(RESOURCES + file));
    }

    static boolean isTag(String file) {
        return file.matches("(resourcepacks/[^/]+/)?data/[^/]+/tags/.*");
    }

    /** The mods whose folder this file sits in: only they read it, so it passes for their ids without a condition. */
    static Set<String> folderMods(String file) {
        Set<String> mods = new LinkedHashSet<>();
        String path = file;
        for (Map.Entry<String, String> pack : PACK_MODS.entrySet()) {
            if (path.startsWith(pack.getKey())) {
                mods.add(pack.getValue());
                path = path.substring(pack.getKey().length());
            }
        }
        String[] seg = path.split("/");
        if (seg[0].equals("data") && seg.length > 3) {
            GatingScan.modOfNamespace(seg[1]).ifPresent(mods::add);
            Optional.ofNullable(FOLDER_MODS.get(seg[2])).ifPresent(mods::add);
        } else if (seg[0].equals("assets") && seg.length > 3 && seg[2].equals("modopedia")) {
            mods.add("modopedia");
        }
        return mods;
    }

    /** The mods a {@code neoforge:conditions} list guarantees. */
    static Set<String> guaranteed(JsonElement conditions) {
        Set<String> mods = new LinkedHashSet<>();
        if (conditions != null && conditions.isJsonArray()) {
            for (JsonElement c : conditions.getAsJsonArray()) {
                mods.addAll(guaranteedBy(c));
            }
        }
        return mods;
    }

    private static Set<String> guaranteedBy(JsonElement condition) {
        Set<String> mods = new LinkedHashSet<>();
        if (!condition.isJsonObject() || !condition.getAsJsonObject().has("type")) {
            return mods;
        }
        JsonObject c = condition.getAsJsonObject();
        switch (c.get("type").getAsString()) {
            case "neoforge:mod_loaded" -> {
                String mod = c.get("modid").getAsString();
                mods.add(mod);
                if (mod.equals("werewolves")) {
                    mods.add("vampirism"); // Werewolves cannot load without Vampirism
                }
            }
            case "supernaturalbloodlines:part_enabled" -> part(c.get("part").getAsString()).ifPresent(p -> mods.addAll(p.requiredMods()));
            case "neoforge:and" -> c.getAsJsonArray("values").forEach(v -> mods.addAll(guaranteedBy(v)));
            case "neoforge:or" -> {
                List<Set<String>> each = c.getAsJsonArray("values").asList().stream().map(DataConditionsTest::guaranteedBy).toList();
                if (!each.isEmpty()) {
                    mods.addAll(each.get(0));
                    each.forEach(mods::retainAll);
                }
            }
            default -> {
            }
        }
        return mods;
    }

    static Optional<Part> part(String configKey) {
        return Arrays.stream(Part.values()).filter(p -> p.configKey().equals(configKey)).findFirst();
    }

    /** The parts a {@code neoforge:conditions} list names with {@code part_enabled} (and inside {@code and}). */
    static Set<Part> partsNamed(JsonElement conditions) {
        Set<Part> parts = new LinkedHashSet<>();
        if (conditions != null && conditions.isJsonArray()) {
            conditions.getAsJsonArray().forEach(c -> collectParts(c, parts));
        }
        return parts;
    }

    private static void collectParts(JsonElement c, Set<Part> out) {
        if (!c.isJsonObject() || !c.getAsJsonObject().has("type")) {
            return;
        }
        JsonObject o = c.getAsJsonObject();
        switch (o.get("type").getAsString()) {
            case "supernaturalbloodlines:part_enabled" -> part(o.get("part").getAsString()).ifPresent(out::add);
            case "neoforge:and" -> o.getAsJsonArray("values").forEach(v -> collectParts(v, out));
            default -> {
            }
        }
    }

    /**
     * The id a string holds, {@code <ns>:<path>}, or empty for a plain string. A leading {@code #} (a tag reference) and a leading {@code <source>/} (the composite
     * power key of {@code wheel/overlaps.json}, {@code vampirism/vampirism:bat}) are stripped first.
     */
    static Optional<String> idOf(String s) {
        String id = s.startsWith("#") ? s.substring(1) : s;
        int colon = id.indexOf(':');
        int slash = id.lastIndexOf('/', Math.max(colon, 0));
        if (colon > 0 && slash >= 0 && slash < colon) {
            id = id.substring(slash + 1);
        }
        return ID.matcher(id).matches() ? Optional.of(id) : Optional.empty();
    }

    /** The mod an id string names, or empty for ours, vanilla, {@code c}, {@code neoforge}, non-ids and namespaces no table knows. */
    static Optional<String> foreignMod(String s) {
        return idOf(s).flatMap(id -> GatingScan.modOfNamespace(id.substring(0, id.indexOf(':'))));
    }

    /** {@code mod -> first id seen} of every id in {@code e} that names a mod this subtree is not guaranteed. {@code file} and {@code path} place {@code e} for {@link #loaderGuard}. */
    static void collectUnguarded(JsonElement e, Set<String> ok, String file, List<String> path, Map<String, String> out) {
        if (e.isJsonArray()) {
            List<String> inner = append(path, "[]");
            e.getAsJsonArray().forEach(v -> collectUnguarded(v, ok, file, inner, out));
        } else if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            Set<String> here = union(union(ok, guaranteed(o.get("neoforge:conditions"))), loaderGuard(file, path, o));
            for (Map.Entry<String, JsonElement> m : o.entrySet()) {
                if (m.getKey().equals("neoforge:conditions")) {
                    continue;
                }
                Set<String> forKey = m.getValue().isJsonObject() ? union(here, guaranteed(m.getValue().getAsJsonObject().get("neoforge:conditions"))) : here;
                note(m.getKey(), forKey, out);
                collectUnguarded(m.getValue(), here, file, append(path, m.getKey()), out);
            }
        } else if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) {
            note(e.getAsString(), ok, out);
        }
    }

    private static List<String> append(List<String> path, String step) {
        List<String> out = new ArrayList<>(path);
        out.add(step);
        return out;
    }

    /**
     * What our own loaders guarantee for the object at {@code path} of {@code file}, only in the shapes they read: a ladder rung's {@code mods}/{@code parts}
     * ({@code LadderTable} :141, :179-180), a leaf task's {@code mod}/{@code part} (a rung task or an {@code any_of} member, :150, :254-255; a quest task,
     * {@code SkillTable} :181), and a skill file's {@code kinds} holding {@code tensura}, else {@code vampirism} ({@code SkillSpec.mod()}, {@code SkillTable} :135). Not a rung's {@code mod}/{@code part},
     * not an {@code any_of} group's own, not a tree file, not a skill file's {@code mod}/{@code part}.
     */
    static Set<String> loaderGuard(String file, List<String> path, JsonObject o) {
        Set<String> mods = new LinkedHashSet<>();
        String p = String.join("/", path);
        if (file.startsWith(LOADER_FOLDER + "ladder/") && p.equals("rungs/[]")) {
            addAll(mods, o.get("mods"), false);
            addAll(mods, o.get("parts"), true);
        } else if (file.startsWith(LOADER_FOLDER + "ladder/") && p.matches("rungs/\\[\\]/tasks/\\[\\](/any_of/\\[\\])?") && !o.has("any_of")
                || file.startsWith(LOADER_FOLDER + "quest/") && p.equals("tasks/[]")) {
            addAll(mods, o.get("mod"), false);
            addAll(mods, o.get("part"), true);
        } else if (file.startsWith(LOADER_FOLDER + "skill/") && p.isEmpty() && o.has("kinds") && o.get("kinds").isJsonArray()) {
            // SkillSpec.mod(): tensura first, else vampirism
            JsonArray kinds = o.getAsJsonArray("kinds");
            if (kinds.contains(new com.google.gson.JsonPrimitive("tensura"))) {
                mods.add("tensura");
            } else if (kinds.contains(new com.google.gson.JsonPrimitive("vampirism"))) {
                mods.add("vampirism");
            }
        }
        return mods;
    }

    /** Adds the mod id (or, for {@code parts}, the {@code requiredMods} of the part) named by a string or an array of strings. */
    private static void addAll(Set<String> mods, JsonElement names, boolean parts) {
        if (names == null) {
            return;
        }
        Stream<JsonElement> each = names.isJsonArray() ? names.getAsJsonArray().asList().stream() : Stream.of(names);
        each.filter(n -> n.isJsonPrimitive()).map(JsonElement::getAsString).forEach(n -> {
            if (parts) {
                part(n).ifPresent(part -> mods.addAll(part.requiredMods()));
            } else {
                mods.add(n);
            }
        });
    }

    private static void note(String s, Set<String> ok, Map<String, String> out) {
        foreignMod(s).filter(mod -> !ok.contains(mod)).ifPresent(mod -> out.putIfAbsent(mod, s));
    }

    private static Set<String> union(Set<String> a, Set<String> b) {
        Set<String> u = new LinkedHashSet<>(a);
        u.addAll(b);
        return u;
    }

    /** Every id string in the file whose namespace no table knows (not ours, vanilla, {@code c}, {@code neoforge}, or a mod). */
    static void collectUnknownNamespaces(JsonElement e, Set<String> out) {
        if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(v -> collectUnknownNamespaces(v, out));
        } else if (e.isJsonObject()) {
            for (Map.Entry<String, JsonElement> m : e.getAsJsonObject().entrySet()) {
                unknown(m.getKey(), out);
                collectUnknownNamespaces(m.getValue(), out);
            }
        } else if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) {
            unknown(e.getAsString(), out);
        }
    }

    private static void unknown(String s, Set<String> out) {
        idOf(s).ifPresent(id -> {
            String ns = id.substring(0, id.indexOf(':'));
            if (!NO_MOD_NAMESPACES.contains(ns) && GatingScan.modOfNamespace(ns).isEmpty()) {
                out.add(ns);
            }
        });
    }

    // Rule 1: ids of another mod in a file with no matching condition.

    /** {@code foreignId | <file> | <mod>} -> the first id seen; {@code withPass} leaves out the files of {@link #PASS_FILES}. */
    static Map<String, String> foreignIdOffenders(boolean withPass) {
        Map<String, String> out = new TreeMap<>();
        for (String file : dataFiles()) {
            if (isTag(file) || withPass && PASS_FILES.containsKey(file)) {
                continue;
            }
            Map<String, String> found = new TreeMap<>();
            collectUnguarded(json(file), folderMods(file), file, List.of(), found);
            found.forEach((mod, id) -> out.put("foreignId | " + file + " | " + mod, id));
        }
        return out;
    }

    // Rule 2: another mod's entry in a tag without "required": false.

    /** {@code tagEntry | <file> | <mod>} -> the first entry seen. */
    static Map<String, String> tagOffenders() {
        Map<String, String> out = new TreeMap<>();
        for (String file : dataFiles()) {
            if (!isTag(file)) {
                continue;
            }
            JsonObject tag = json(file).getAsJsonObject();
            Set<String> ok = union(folderMods(file), guaranteed(tag.get("neoforge:conditions")));
            JsonArray values = tag.has("values") ? tag.getAsJsonArray("values") : new JsonArray();
            for (JsonElement v : values) {
                boolean optional = v.isJsonObject() && v.getAsJsonObject().has("required") && !v.getAsJsonObject().get("required").getAsBoolean();
                String id = v.isJsonObject() ? v.getAsJsonObject().get("id").getAsString() : v.getAsString();
                foreignMod(id).filter(mod -> !ok.contains(mod) && !optional).ifPresent(mod -> out.putIfAbsent("tagEntry | " + file + " | " + mod, id));
            }
        }
        return out;
    }

    // Rule 3: a rite whose factory codec is registered by a part its conditions do not require.

    private static final Pattern REGISTER = Pattern.compile("RiteFactoryRegistry\\s*\\.get\\(\\)\\s*\\.register\\(\\s*([\\w.]+?)\\.ID\\b");
    private static final Pattern FACTORY_ID = Pattern.compile("\\bID\\s*=\\s*ResourceLocation\\.fromNamespaceAndPath\\(\\s*[\\w.]+\\s*,\\s*\"([a-z0-9_]+)\"");

    /** Factory id (our namespace) -> the part whose init class registers it, read from the {@code RiteFactoryRegistry.get().register(X.ID, ...)} call sites. */
    static Map<String, Part> factoryParts() {
        Map<String, Set<String>> idsOfClass = new TreeMap<>();
        for (String file : GatingScan.javaFiles()) {
            if (file.endsWith("RiteFactory.java")) {
                Matcher id = FACTORY_ID.matcher(GatingScan.mask(SourceTree.read(GatingScan.ROOT + file), true));
                if (id.find()) {
                    idsOfClass.computeIfAbsent(file.substring(file.lastIndexOf('/') + 1, file.length() - ".java".length()), k -> new TreeSet<>()).add(id.group(1));
                }
            }
        }
        Map<String, Part> out = new TreeMap<>();
        for (String file : GatingScan.javaFiles()) {
            Optional<Part> part = GatingScan.partOf(Path.of(file));
            String code = GatingScan.mask(SourceTree.read(GatingScan.ROOT + file), false);
            Matcher m = REGISTER.matcher(code);
            while (m.find()) {
                String cls = m.group(1).substring(m.group(1).lastIndexOf('.') + 1);
                assertTrue(part.isPresent() && idsOfClass.containsKey(cls), file + ": cannot resolve rite factory " + m.group(1) + " to a part and an ID");
                for (String id : idsOfClass.get(cls)) {
                    Part previous = out.put(id, part.get());
                    assertTrue(previous == null || previous == part.get(), "factory " + id + " is registered by two parts: " + previous + ", " + part.get());
                }
            }
        }
        return out;
    }

    /** Every {@code "type"} string at any depth of a rite file. */
    static void collectTypes(JsonElement e, List<String> out) {
        if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(v -> collectTypes(v, out));
        } else if (e.isJsonObject()) {
            for (Map.Entry<String, JsonElement> m : e.getAsJsonObject().entrySet()) {
                if (m.getKey().equals("type") && m.getValue().isJsonPrimitive()) {
                    out.add(m.getValue().getAsString());
                } else if (!m.getKey().equals("neoforge:conditions")) {
                    collectTypes(m.getValue(), out);
                }
            }
        }
    }

    /** The part itself and every part it needs, transitively. */
    static Set<Part> withRequired(Part p) {
        Set<Part> out = new LinkedHashSet<>();
        out.add(p);
        p.requiredParts().forEach(r -> out.addAll(withRequired(r)));
        return out;
    }

    static boolean gatesPart(Set<Part> named, Part registering) {
        return named.stream().anyMatch(p -> withRequired(p).contains(registering));
    }

    /** {@code riteFactory | <file> | <factory id>} -> the part that registers it. */
    static Map<String, String> riteOffenders() {
        Map<String, Part> factories = factoryParts();
        Map<String, String> out = new TreeMap<>();
        for (String file : dataFiles()) {
            if (!file.startsWith(RITES)) {
                continue;
            }
            JsonElement rite = json(file);
            List<String> types = new ArrayList<>();
            collectTypes(rite, types);
            Set<Part> named = partsNamed(rite.getAsJsonObject().get("neoforge:conditions"));
            for (String type : types) {
                Part registering = type.startsWith(OWN + ":") ? factories.get(type.substring(OWN.length() + 1)) : null;
                if (registering != null && !gatesPart(named, registering)) {
                    out.put("riteFactory | " + file + " | " + type.substring(OWN.length() + 1), registering.name());
                }
            }
        }
        return out;
    }

    // The known list.

    static List<String> knownList() {
        List<String> out = new ArrayList<>();
        for (String line : SourceTree.read(KNOWN).split("\\R")) {
            if (!line.isBlank() && !line.startsWith("#")) {
                String[] f = line.split("\\|", 3);
                assertEquals(3, f.length, KNOWN + ": expected <rule> | <file> | <detail>: " + line);
                out.add(f[0].trim() + " | " + f[1].trim() + " | " + f[2].trim());
            }
        }
        return out;
    }

    private static List<String> knownOf(String rule) {
        return knownList().stream().filter(k -> k.startsWith(rule + " | ")).toList();
    }

    private static String fresh(Map<String, String> offenders, String rule) {
        Set<String> known = Set.copyOf(knownOf(rule));
        return offenders.entrySet().stream().filter(e -> !known.contains(e.getKey())).map(e -> e.getKey() + "   (" + e.getValue() + ")").collect(Collectors.joining("\n"));
    }

    @Test
    void foreignIdsHaveAMatchingCondition() {
        String fresh = fresh(foreignIdOffenders(true), "foreignId");
        assertTrue(fresh.isEmpty(), "a data file names another mod's ids with no neoforge:mod_loaded, no part_enabled for a part that needs the mod, and not in a folder only that mod"
                + " reads (add the condition, or the file's path/folder to this test's tables if only that mod reads it):\n" + fresh);
    }

    @Test
    void foreignTagEntriesAreOptional() {
        String fresh = fresh(tagOffenders(), "tagEntry");
        assertTrue(fresh.isEmpty(), "a tag lists another mod's entry without \"required\": false (and the tag has no condition for that mod):\n" + fresh);
    }

    @Test
    void riteFactoryTypesRegisteredByTheGatingPart() {
        String fresh = fresh(riteOffenders(), "riteFactory");
        assertTrue(fresh.isEmpty(), "a rite uses a factory type whose codec is registered by a part its part_enabled conditions do not require (the registry fails to load"
                + " when that part is off). Add part_enabled for the registering part (shown):\n" + fresh);
    }

    @Test
    void knownListHasNoFixedEntries() {
        Set<String> now = new TreeSet<>();
        now.addAll(foreignIdOffenders(true).keySet());
        now.addAll(tagOffenders().keySet());
        now.addAll(riteOffenders().keySet());
        List<String> fixed = knownList().stream().filter(k -> !now.contains(k)).toList();
        assertTrue(fixed.isEmpty(), "these known offenders are fixed; delete their lines from " + KNOWN + ":\n" + String.join("\n", fixed));
    }

    @Test
    void knownListIsSortedWithNoDuplicatesAndKnownRules() {
        List<String> known = knownList();
        assertEquals(known.stream().sorted().distinct().toList(), known, KNOWN + " must be sorted with no duplicates");
        assertTrue(known.stream().allMatch(k -> Set.of("foreignId", "tagEntry", "riteFactory").contains(k.substring(0, k.indexOf(' ')))), "unknown rule in " + KNOWN);
    }

    @Test
    void everyNamespaceIsOursVanillaOrAKnownMod() {
        Map<String, String> bad = new TreeMap<>();
        for (String file : dataFiles()) {
            Set<String> ns = new TreeSet<>();
            JsonElement root = json(file);
            if (isTag(file) && root.getAsJsonObject().has("values")) {
                // an optional entry may name any mod, installed or not
                root.getAsJsonObject().getAsJsonArray("values").forEach(v -> {
                    if (!(v.isJsonObject() && v.getAsJsonObject().has("required") && !v.getAsJsonObject().get("required").getAsBoolean())) {
                        collectUnknownNamespaces(v, ns);
                    }
                });
            } else {
                collectUnknownNamespaces(root, ns);
            }
            ns.forEach(n -> bad.put(file, n));
        }
        assertTrue(bad.isEmpty(), "a data file names a namespace GatingScan.modOfNamespace does not know (add the mod to GatingScan, or it is not checked): " + bad);
    }

    // Rule 4: a rite's known/sealed advancement carries the rite's part and mod conditions.

    private static final String RITE_ADVANCEMENTS = "data/supernaturalbloodlines/advancement/rites/";

    /** The {@code part_enabled} and {@code mod_loaded} conditions of {@code rite} that {@code advancement}'s {@code neoforge:conditions} lack. */
    static List<JsonElement> missingRiteConditions(JsonObject rite, JsonObject advancement) {
        List<JsonElement> have = new ArrayList<>();
        if (advancement.has("neoforge:conditions")) {
            advancement.getAsJsonArray("neoforge:conditions").forEach(have::add);
        }
        List<JsonElement> missing = new ArrayList<>();
        if (rite.has("neoforge:conditions")) {
            for (JsonElement c : rite.getAsJsonArray("neoforge:conditions")) {
                String type = c.getAsJsonObject().get("type").getAsString();
                if ((type.equals("supernaturalbloodlines:part_enabled") || type.equals("neoforge:mod_loaded")) && !have.contains(c)) {
                    missing.add(c);
                }
            }
        }
        return missing;
    }

    /** {@code <advancement file> -> the rite conditions it lacks}. */
    static Map<String, String> riteAdvancementOffenders() {
        Map<String, String> out = new TreeMap<>();
        List<String> files = dataFiles();
        for (String file : files) {
            if (!file.startsWith(RITE_ADVANCEMENTS)) {
                continue;
            }
            String rite = RITES + file.substring(file.lastIndexOf('/') + 1);
            assertTrue(files.contains(rite), file + ": no rite file " + rite);
            List<JsonElement> missing = missingRiteConditions(json(rite).getAsJsonObject(), json(file).getAsJsonObject());
            if (!missing.isEmpty()) {
                out.put(file, missing.toString());
            }
        }
        return out;
    }

    @Test
    void riteAdvancementsShareTheRiteConditions() {
        List<String> files = dataFiles();
        long expected = files.stream().filter(f -> f.startsWith(RITES)).map(f -> f.substring(f.lastIndexOf('/') + 1))
                .filter(rite -> files.contains(RITE_ADVANCEMENTS + "known/" + rite) || files.contains(RITE_ADVANCEMENTS + "sealed/" + rite)).count() * 2;
        assertTrue(expected > 0 && files.stream().filter(f -> f.startsWith(RITE_ADVANCEMENTS)).count() == expected,
                "every rite with an advancement has both a known and a sealed one (and the scan sees them): expected " + expected);
        Map<String, String> bad = riteAdvancementOffenders();
        assertTrue(bad.isEmpty(), "a rite advancement (known/sealed) must carry every part_enabled and mod_loaded condition of its rite, or it loads when the rite does not"
                + " (its criteria and the unlock triggers name a rite that is not there):\n" + bad.entrySet().stream().map(e -> e.getKey() + "   missing " + e.getValue()).collect(Collectors.joining("\n")));
    }

    @Test
    void missingRiteConditionsAreFound() {
        JsonObject rite = JsonParser.parseString("""
                {"neoforge:conditions":[{"type":"supernaturalbloodlines:part_enabled","part":"species"},{"type":"neoforge:mod_loaded","modid":"werewolves"},
                                        {"type":"neoforge:not","value":{"type":"neoforge:mod_loaded","modid":"x"}}]}""").getAsJsonObject();
        assertEquals(2, missingRiteConditions(rite, JsonParser.parseString("{}").getAsJsonObject()).size(), "the not condition is no part or mod condition");
        assertEquals(1, missingRiteConditions(rite, JsonParser.parseString("""
                {"neoforge:conditions":[{"type":"neoforge:mod_loaded","modid":"werewolves"}]}""").getAsJsonObject()).size());
        assertEquals(0, missingRiteConditions(rite, JsonParser.parseString("""
                {"neoforge:conditions":[{"modid":"werewolves","type":"neoforge:mod_loaded"},{"part":"species","type":"supernaturalbloodlines:part_enabled"}]}""").getAsJsonObject()).size());
        assertEquals(0, missingRiteConditions(JsonParser.parseString("{}").getAsJsonObject(), JsonParser.parseString("{}").getAsJsonObject()).size());
    }

    // The helpers and the tables, on fixed input and on the real sources.

    @Test
    void theScanSeesTheRealData() {
        List<String> files = dataFiles();
        assertTrue(files.size() > 300, "the scan found only " + files.size() + " data files: it is looking in the wrong place");
        assertTrue(files.stream().anyMatch(f -> f.startsWith("resourcepacks/vampirism_blood/")), "the pack data is not scanned");
        assertTrue(files.stream().anyMatch(f -> f.startsWith("assets/") && f.contains("/modopedia/")), "the Modopedia pages are not scanned");
        assertTrue(files.stream().anyMatch(DataConditionsTest::isTag), "no tag file seen");
    }

    @Test
    void factoryTableComesFromTheRegisterCalls() {
        Map<String, Part> table = factoryParts();
        assertEquals(Part.VAMPIRISM_ENCHANTED, table.get("faction_rite"));
        assertEquals(Part.ARTIFACTS, table.get("ward"));
        assertEquals(Part.SPECIES, table.get("lineage"));
        assertEquals(Part.BOSSES, table.get("valet_pike"));
        assertEquals(Part.EVOLUTION_RITES, table.get("mastery"));
        assertEquals(Part.ENCHANTED_TENSURA, table.get("purification"));
    }

    @Test
    void conditionsGuaranteeTheirMods() {
        JsonElement part = JsonParser.parseString("[{\"type\":\"supernaturalbloodlines:part_enabled\",\"part\":\"species\"}]");
        assertEquals(Set.of("vampirism", "enchanted"), guaranteed(part));
        assertEquals(Set.of(), guaranteed(JsonParser.parseString("[{\"type\":\"supernaturalbloodlines:part_enabled\",\"part\":\"hud\"}]")), "an anyOf mod is not guaranteed");
        assertEquals(Set.of("tensura", "enchanted"), guaranteed(JsonParser.parseString(
                "[{\"type\":\"neoforge:mod_loaded\",\"modid\":\"tensura\"},{\"type\":\"supernaturalbloodlines:part_enabled\",\"part\":\"enchantedTensura\"}]")));
        assertEquals(Set.of("vampirism", "werewolves"), guaranteed(JsonParser.parseString("[{\"type\":\"neoforge:mod_loaded\",\"modid\":\"werewolves\"}]")));
        assertEquals(Set.of("tensura"), guaranteed(JsonParser.parseString(
                "[{\"type\":\"neoforge:or\",\"values\":[{\"type\":\"neoforge:mod_loaded\",\"modid\":\"tensura\"},{\"type\":\"supernaturalbloodlines:part_enabled\",\"part\":\"vampirismTensura\"}]}]")));
        assertEquals(Set.of(), guaranteed(JsonParser.parseString("[{\"type\":\"supernaturalbloodlines:part_enabled\",\"part\":\"noSuchPart\"}]")));
    }

    @Test
    void unguardedIdsAreFoundAtTheRightDepth() {
        Map<String, String> found = new TreeMap<>();
        collectUnguarded(JsonParser.parseString("""
                {"neoforge:conditions":[{"type":"supernaturalbloodlines:part_enabled","part":"artifacts"}],
                 "a":"vampirism:x","b":["tensura:y",{"id":"minecraft:stone"}],"supernaturalbloodlines:own":1,
                 "enchanted:key":{"neoforge:conditions":[{"type":"neoforge:mod_loaded","modid":"enchanted"}],"v":"enchanted:z"},
                 "inner":{"neoforge:conditions":[{"type":"neoforge:mod_loaded","modid":"tensura"}],"w":"tensura:q"},
                 "plain":"not an id: x"}
                """), Set.of(), "data/x.json", List.of(), found);
        assertEquals(Map.of("tensura", "tensura:y"), found);
    }

    private static Map<String, String> scanLoaderFile(String file, String json) {
        Map<String, String> found = new TreeMap<>();
        collectUnguarded(JsonParser.parseString(json), Set.of(), LOADER_FOLDER + file, List.of(), found);
        return found;
    }

    @Test
    void loaderKeysExcuseOnlyWhereTheLoadersReadThem() {
        // honoured: rung mods/parts, leaf task mod/part, any_of member mod, quest task part, tensura skill kind
        assertEquals(Map.of(), scanLoaderFile("ladder/x.json", """
                {"rungs":[{"id":"a","mods":["vampirism"],"tasks":[{"faction":"vampirism:hunter"}]},
                          {"id":"b","parts":["species"],"tasks":[{"x":"enchanted:y","mod":"enchanted"},
                                                                 {"id":"g","any_of":[{"mod":"werewolves","w":"werewolves:q"}]}]}]}"""));
        assertEquals(Map.of(), scanLoaderFile("ladder/x.json", """
                {"rungs":[{"id":"b","parts":["species"],"tasks":[{"x":"enchanted:y"}]}]}"""), "a rung's parts alone excuse the mods those parts need");
        assertEquals(Map.of("enchanted", "enchanted:y"), scanLoaderFile("ladder/x.json", """
                {"rungs":[{"id":"b","parts":["hud"],"tasks":[{"x":"enchanted:y"}]}]}"""), "a part that needs no Enchanted excuses nothing");
        assertEquals(Map.of(), scanLoaderFile("quest/x.json", """
                {"tasks":[{"part":"species","x":"enchanted:y"}]}"""));
        assertEquals(Map.of(), scanLoaderFile("skill/x.json", """
                {"kinds":["tensura"],"tensura_skill":"tensura:z"}"""));
        assertEquals(Map.of(), scanLoaderFile("skill/x.json", """
                {"kinds":["vampirism"],"vampirism_skill":"vampirism:z"}"""));
        // misplaced: a rung's own mod/part, a group's mod, a mod key on a sibling task or deeper, a skill file's mod/part, a tree file, a non-tensura kind, kinds off the root
        assertEquals(Map.of("vampirism", "vampirism:a"), scanLoaderFile("ladder/x.json", """
                {"rungs":[{"id":"a","mod":"vampirism","part":"species","tasks":[{"faction":"vampirism:a"}]}]}"""));
        assertEquals(Map.of("vampirism", "vampirism:a"), scanLoaderFile("ladder/x.json", """
                {"rungs":[{"id":"a","tasks":[{"id":"g","mod":"vampirism","any_of":[{"faction":"vampirism:a"}]}]}]}"""));
        assertEquals(Map.of("vampirism", "vampirism:b"), scanLoaderFile("ladder/x.json", """
                {"rungs":[{"id":"a","tasks":[{"mod":"vampirism","faction":"vampirism:a"},{"faction":"vampirism:b"}]}]}"""));
        assertEquals(Map.of("tensura", "tensura:z"), scanLoaderFile("skill/x.json", """
                {"mod":"tensura","part":"supernaturalTensura","kinds":["rule"],"tensura_skill":"tensura:z"}"""));
        assertEquals(Map.of("tensura", "tensura:z"), scanLoaderFile("skill/x.json", """
                {"other":{"kinds":["tensura"]},"tensura_skill":"tensura:z"}"""));
        assertEquals(Map.of("vampirism", "vampirism:z"), scanLoaderFile("skill/x.json", """
                {"kinds":["rule"],"vampirism_skill":"vampirism:z"}"""));
        assertEquals(Map.of("vampirism", "vampirism:z"), scanLoaderFile("skill/x.json", """
                {"other":{"kinds":["vampirism"]},"vampirism_skill":"vampirism:z"}"""));
        assertEquals(Map.of("vampirism", "vampirism:a"), scanLoaderFile("tree/x.json", """
                {"skills":[{"mod":"vampirism","skill":"vampirism:a"}]}"""));
        assertEquals(Map.of("vampirism", "vampirism:a"), scanLoaderFile("quest/x.json", """
                {"mod":"vampirism","tasks":[{"x":"vampirism:a"}]}"""));
    }

    @Test
    void idsAreFoundThroughHashAndSourcePrefix() {
        assertEquals(Optional.of("vampirism:bat"), idOf("vampirism/vampirism:bat"));
        assertEquals(Optional.of("ascension:angel_wings"), idOf("tensura/ascension:angel_wings"));
        assertEquals(Optional.of("greatsage:assess"), idOf("great_sage/greatsage:assess"));
        assertEquals(Optional.of("foreign:tag"), idOf("#foreign:tag"));
        assertEquals(Optional.of("minecraft:a/b"), idOf("minecraft:a/b"), "a slash in the path is not a source prefix");
        assertEquals(Optional.empty(), idOf("not an id: x"));
        assertEquals(Optional.of("werewolves"), foreignMod("werewolves/werewolves:rage"));
        assertEquals(Optional.of("tensura"), foreignMod("#tensura:some_tag"));
        assertEquals(Optional.empty(), foreignMod("bloodline/supernaturalbloodlines:bite"));
        Map<String, String> found = new TreeMap<>();
        collectUnguarded(JsonParser.parseString("{\"members\":[\"vampirism/vampirism:bat\",\"tensura/tensura:race_ability\"],\"t\":\"#werewolves:x\"}"), Set.of(), "data/x.json", List.of(), found);
        assertEquals(Map.of("vampirism", "vampirism/vampirism:bat", "tensura", "tensura/tensura:race_ability", "werewolves", "#werewolves:x"), found);
    }

    @Test
    void passTableFilesStillNeedThePass() {
        Map<String, String> all = foreignIdOffenders(false);
        for (String file : PASS_FILES.keySet()) {
            assertTrue(dataFiles().contains(file), file + ": no such data file");
            assertTrue(all.keySet().stream().anyMatch(k -> k.contains(" | " + file + " | ")), file + " names no other mod's id any more: drop it from PASS_FILES");
        }
    }

    @Test
    void foldersOnlyOneModReads() {
        assertEquals(Set.of("tensura"), folderMods("data/tensura/entity_existence/x.json"));
        assertEquals(Set.of("enchanted"), folderMods("data/supernaturalbloodlines/enchanted/circle_magic/rite/x.json"));
        assertEquals(Set.of("vampirism", "enchanted"), folderMods("data/vampirism/enchanted/altar/block/x.json"));
        assertEquals(Set.of("vampirism"), folderMods("resourcepacks/vampirism_blood/data/minecraft/x/y.json"));
        assertEquals(Set.of("modopedia"), folderMods("assets/supernaturalbloodlines/modopedia/books/b/x.json"));
        assertEquals(Set.of(), folderMods("data/supernaturalbloodlines/recipe/x.json"));
    }

    @Test
    void ritePartRuleFollowsRequiredParts() {
        assertTrue(gatesPart(Set.of(Part.VAMPIRISM_ENCHANTED), Part.VAMPIRISM_ENCHANTED));
        assertTrue(gatesPart(Set.of(Part.SPECIES_TENSURA), Part.SPECIES), "speciesTensura needs species");
        assertTrue(!gatesPart(Set.of(Part.SPECIES), Part.VAMPIRISM_ENCHANTED));
        assertTrue(!gatesPart(Set.of(), Part.ARTIFACTS));
    }
}
