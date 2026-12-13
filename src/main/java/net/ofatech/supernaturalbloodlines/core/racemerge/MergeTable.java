package net.ofatech.supernaturalbloodlines.core.racemerge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * The race merge table (R570): which races are merged into which kept stage, which start races are removed, which evolution edges are added or removed, which
 * awakening targets are fixed and what each kept stage gains. Read from {@code data/supernaturalbloodlines/race_merge/*.json} (built by
 * {@code tools/race_merge/build_merge_data.py}); a group is live only when every mod it names is loaded. Pure: no Minecraft class, so the tests read the real files.
 * A bad file costs only itself ({@link #problems}).
 */
public final class MergeTable {
    public static final MergeTable EMPTY = new MergeTable(List.of(), List.of());

    /** What a kept stage gains: skill ids, resistance skill ids and race tag ids. Never null. */
    public record Union(List<String> skills, List<String> resistances, List<String> tags) {
        public static final Union NONE = new Union(List.of(), List.of(), List.of());

        public boolean isEmpty() {
            return skills.isEmpty() && resistances.isEmpty() && tags.isEmpty();
        }

        /** Skills and resistances together: both are Tensura skills to the grant. */
        public List<String> allSkills() {
            Set<String> out = new LinkedHashSet<>(skills);
            out.addAll(resistances);
            return List.copyOf(out);
        }
    }

    /** One group file. {@code awakeningFix}: race id -> {wrong target, right target}. */
    public record Group(String id, String title, List<String> mods, Map<String, String> merge, Map<String, String> startRemove,
                        Map<String, List<String>> edgesAdd, Map<String, List<String>> edgesRemove, Map<String, List<String>> awakeningFix,
                        Map<String, Union> union, Map<String, String> branchSkills) {
        /** {@code branchSkills}: a merged race's skill that stays on its own branch (skill id -> the branch stage under the kept one), not on the kept stage. */
        public Group(String id, String title, List<String> mods, Map<String, String> merge, Map<String, String> startRemove,
                     Map<String, List<String>> edgesAdd, Map<String, List<String>> edgesRemove, Map<String, List<String>> awakeningFix,
                     Map<String, Union> union) {
            this(id, title, mods, merge, startRemove, edgesAdd, edgesRemove, awakeningFix, union, Map.of());
        }

        public boolean live(Predicate<String> modLoaded) {
            return mods.stream().allMatch(modLoaded);
        }
    }

    private final List<Group> groups;
    private final List<String> problems;
    private final Map<String, String> merge = new LinkedHashMap<>();
    private final Map<String, String> startRemove = new LinkedHashMap<>();
    private final Map<String, List<String>> edgesAdd = new LinkedHashMap<>();
    private final Map<String, List<String>> edgesRemove = new LinkedHashMap<>();
    private final Map<String, List<String>> awakeningFix = new LinkedHashMap<>();
    private final Map<String, Union> union = new LinkedHashMap<>();
    private final Map<String, String> branchSkills = new LinkedHashMap<>();

    private MergeTable(List<Group> groups, List<String> problems) {
        this.groups = List.copyOf(groups);
        this.problems = List.copyOf(problems);
        for (Group g : groups) {
            merge.putAll(g.merge());
            startRemove.putAll(g.startRemove());
            g.edgesAdd().forEach((k, v) -> edgesAdd.computeIfAbsent(k, x -> new ArrayList<>()).addAll(v));
            g.edgesRemove().forEach((k, v) -> edgesRemove.computeIfAbsent(k, x -> new ArrayList<>()).addAll(v));
            awakeningFix.putAll(g.awakeningFix());
            g.union().forEach((k, u) -> union.merge(k, u, MergeTable::joined));
            branchSkills.putAll(g.branchSkills());
        }
    }

    private static Union joined(Union a, Union b) {
        return new Union(distinct(a.skills(), b.skills()), distinct(a.resistances(), b.resistances()), distinct(a.tags(), b.tags()));
    }

    private static List<String> distinct(List<String> a, List<String> b) {
        Set<String> out = new LinkedHashSet<>(a);
        out.addAll(b);
        return List.copyOf(out);
    }

    /**
     * Reads {@code index.json} and the files it lists through {@code read} (a path under {@code race_merge/} to its text) and keeps the groups whose mods are all
     * loaded. A missing or bad index or file is a problem, not an exception.
     */
    public static MergeTable load(Function<String, Optional<String>> read, Predicate<String> modLoaded) {
        List<String> problems = new ArrayList<>();
        List<Group> groups = new ArrayList<>();
        Optional<String> index = read.apply("index.json");
        if (index.isEmpty()) {
            return new MergeTable(List.of(), List.of("race_merge/index.json is missing"));
        }
        try {
            for (JsonElement name : JsonParser.parseString(index.get()).getAsJsonObject().getAsJsonArray("files")) {
                String file = name.getAsString() + ".json";
                Optional<String> text = read.apply(file);
                if (text.isEmpty()) {
                    problems.add(file + ": missing");
                    continue;
                }
                try {
                    Group g = group(JsonParser.parseString(text.get()).getAsJsonObject());
                    if (g.live(modLoaded)) {
                        groups.add(g);
                    }
                } catch (RuntimeException e) {
                    problems.add(file + ": " + e.getMessage());
                }
            }
        } catch (RuntimeException e) {
            problems.add("race_merge/index.json: " + e.getMessage());
        }
        return new MergeTable(groups, problems);
    }

    private static Group group(JsonObject o) {
        Map<String, Union> union = new LinkedHashMap<>();
        if (o.get("union") instanceof JsonObject u) {
            u.entrySet().forEach(e -> {
                JsonObject b = e.getValue().getAsJsonObject();
                union.put(e.getKey(), new Union(strings(b.get("skills")), strings(b.get("resistances")), strings(b.get("tags"))));
            });
        }
        return new Group(o.get("id").getAsString(), o.get("title").getAsString(), strings(o.get("mods")), flat(o.get("merge")), flat(o.get("start_remove")),
                lists(o.get("edges_add")), lists(o.get("edges_remove")), lists(o.get("awakening_fix")), union, flat(o.get("branch_skills")));
    }

    private static List<String> strings(JsonElement e) {
        List<String> out = new ArrayList<>();
        if (e instanceof JsonArray a) {
            a.forEach(x -> out.add(x.getAsString()));
        }
        return List.copyOf(out);
    }

    private static Map<String, String> flat(JsonElement e) {
        Map<String, String> out = new LinkedHashMap<>();
        if (e instanceof JsonObject o) {
            o.entrySet().forEach(x -> out.put(x.getKey(), x.getValue().getAsString()));
        }
        return out;
    }

    private static Map<String, List<String>> lists(JsonElement e) {
        Map<String, List<String>> out = new LinkedHashMap<>();
        if (e instanceof JsonObject o) {
            o.entrySet().forEach(x -> out.put(x.getKey(), strings(x.getValue())));
        }
        return out;
    }

    /** A copy without every merge, edge or union whose race {@code exists} says is not registered: an addon that dropped a race costs only that row. */
    public MergeTable onlyExisting(Predicate<String> exists) {
        List<Group> kept = new ArrayList<>();
        for (Group g : groups) {
            Map<String, String> m = new LinkedHashMap<>();
            g.merge().forEach((k, v) -> {
                if (exists.test(k) && exists.test(v)) {
                    m.put(k, v);
                }
            });
            Map<String, String> s = new LinkedHashMap<>();
            g.startRemove().forEach((k, v) -> {
                if (exists.test(k) && exists.test(v)) {
                    s.put(k, v);
                }
            });
            Map<String, List<String>> add = new LinkedHashMap<>();
            g.edgesAdd().forEach((k, v) -> {
                List<String> ok = v.stream().filter(exists).toList();
                if (exists.test(k) && !ok.isEmpty()) {
                    add.put(k, ok);
                }
            });
            Map<String, List<String>> fix = new LinkedHashMap<>();
            g.awakeningFix().forEach((k, v) -> {
                if (exists.test(k) && v.stream().allMatch(exists)) {
                    fix.put(k, v);
                }
            });
            Map<String, Union> u = new LinkedHashMap<>();
            g.union().forEach((k, v) -> {
                if (exists.test(k)) {
                    u.put(k, v);
                }
            });
            kept.add(new Group(g.id(), g.title(), g.mods(), m, s, add, g.edgesRemove(), fix, u, g.branchSkills()));
        }
        return new MergeTable(kept, problems);
    }

    public List<Group> groups() {
        return groups;
    }

    public List<String> problems() {
        return problems;
    }

    public boolean isEmpty() {
        return groups.isEmpty();
    }

    /** The kept stage a merged race is replaced by. */
    public Optional<String> kept(String raceId) {
        return Optional.ofNullable(merge.get(raceId));
    }

    public boolean isMerged(String raceId) {
        return merge.containsKey(raceId);
    }

    public Map<String, String> merged() {
        return Map.copyOf(merge);
    }

    /** Each group that merges races: its merged and kept races together (the races of one merged line). */
    public List<Set<String>> mergeGroups() {
        return groups.stream().filter(g -> !g.merge().isEmpty()).map(g -> {
            Set<String> races = new LinkedHashSet<>(g.merge().keySet());
            races.addAll(g.merge().values());
            return Set.copyOf(races);
        }).toList();
    }

    /** Start races taken out of the pool, each with the first stage a pick of it lands on. */
    public Map<String, String> startRemoved() {
        return Map.copyOf(startRemove);
    }

    public Optional<String> startTarget(String raceId) {
        return Optional.ofNullable(startRemove.get(raceId));
    }

    /** The edges this table adds below one kept race (for tests and the redirect-to-self rule). */
    public List<String> edgesAddedBelow(String raceId) {
        return List.copyOf(edgesAdd.getOrDefault(raceId, List.of()));
    }

    /** {wrong target, right target} when this race's awakening target is a known mistake. */
    public Optional<String> awakeningFix(String raceId, String target) {
        List<String> row = awakeningFix.get(raceId);
        return row != null && row.size() == 2 && row.get(0).equals(target) ? Optional.of(row.get(1)) : Optional.empty();
    }

    public Map<String, List<String>> awakeningFixes() {
        return Map.copyOf(awakeningFix);
    }

    /** The stage a merged race's skill stays on instead of the kept stage (owner 2026-12-10: Restricted stays on the Bound Enlightenment branch), if any. */
    public Optional<String> branchOf(String skillId) {
        return Optional.ofNullable(branchSkills.get(skillId));
    }

    public Union union(String keptId) {
        return union.getOrDefault(keptId, Union.NONE);
    }

    public Set<String> unionStages() {
        return Set.copyOf(union.keySet());
    }

    /** The evolution list of {@code raceId} after the merge: merged ids replaced by their kept stage, itself dropped, the edges of this race added, the removed edges dropped. */
    public List<String> evolutions(String raceId, List<String> original) {
        Set<String> out = new LinkedHashSet<>();
        for (String id : original) {
            String mapped = merge.getOrDefault(id, id);
            if (!mapped.equals(raceId)) {
                out.add(mapped);
            }
        }
        out.addAll(edgesAdd.getOrDefault(raceId, List.of()));
        out.removeAll(edgesRemove.getOrDefault(raceId, List.of()));
        out.remove(raceId);
        return List.copyOf(out);
    }
}
