package net.ofatech.supernaturalbloodlines.core.raceform;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The race-to-family table, built from one JSON document per source mod (later sources override earlier ones) and an
 * ordered pattern fallback that applies only to a race with no row. A race that is in neither resolves to nothing, so a
 * race this mod has never seen changes nothing. Pure: Gson only.
 */
public final class FamilyTable {
    public static final FamilyTable EMPTY = new FamilyTable(Map.of(), Map.of(), List.of(), List.of());

    public record Source(String name, String json) {
    }

    public record Resolved(RaceFamily family, int tier, Optional<String> creature, Optional<Dims> raceDims, boolean fromFallback) {
    }

    private record Row(String family, int tier, Optional<String> creature, Optional<Dims> dims) {
    }

    private record Guess(Pattern pattern, String family) {
    }

    private final Map<String, RaceFamily> families;
    private final Map<String, Row> races;
    private final List<Guess> guesses;
    private final List<String> problems;

    private FamilyTable(Map<String, RaceFamily> families, Map<String, Row> races, List<Guess> guesses, List<String> problems) {
        this.families = families;
        this.races = races;
        this.guesses = guesses;
        this.problems = problems;
    }

    public static FamilyTable parse(List<Source> sources, String fallbackJson) {
        Map<String, RaceFamily> families = new LinkedHashMap<>();
        Map<String, Row> races = new LinkedHashMap<>();
        Map<String, String> raceSource = new LinkedHashMap<>();
        List<String> problems = new ArrayList<>();
        for (Source s : sources) {
            try {
                JsonObject root = JsonParser.parseString(s.json()).getAsJsonObject();
                readFamilies(s, root, families, problems);
                readRaces(s, root, races, raceSource, problems);
            } catch (RuntimeException e) {
                problems.add(s.name() + ": does not parse (" + e.getMessage() + ")");
            }
        }
        List<Guess> guesses = new ArrayList<>();
        try {
            JsonObject fb = JsonParser.parseString(fallbackJson).getAsJsonObject();
            if (fb.has("patterns")) {
                for (JsonElement e : fb.getAsJsonArray("patterns")) {
                    JsonObject p = e.getAsJsonObject();
                    guesses.add(new Guess(Pattern.compile(p.get("regex").getAsString()), p.get("family").getAsString()));
                }
            }
        } catch (RuntimeException e) {
            problems.add("fallback: does not parse (" + e.getMessage() + ")");
        }
        return new FamilyTable(Map.copyOf(families), Map.copyOf(races), List.copyOf(guesses), List.copyOf(problems));
    }

    private static void readFamilies(Source s, JsonObject root, Map<String, RaceFamily> out, List<String> problems) {
        if (!root.has("families")) {
            return;
        }
        for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("families").entrySet()) {
            try {
                RaceFamily f = family(e.getKey(), e.getValue().getAsJsonObject(), s, problems);
                if (out.put(e.getKey(), f) != null) {
                    problems.add(s.name() + ": family " + e.getKey() + " overrides an earlier one");
                }
            } catch (RuntimeException ex) {
                problems.add(s.name() + ": family " + e.getKey() + " skipped (" + ex.getMessage() + ")");
            }
        }
    }

    private static RaceFamily family(String id, JsonObject o, Source s, List<String> problems) {
        Look look = o.has("look") ? Look.valueOf(o.get("look").getAsString().toUpperCase(Locale.ROOT)) : Look.NONE;
        boolean unchanged = o.has("human") && "unchanged".equals(o.get("human").getAsString());
        FormRoute route = new FormRoute.None();
        if (!unchanged && o.has("route")) {
            try {
                route = FormRoute.parse(o.getAsJsonObject("route"));
            } catch (RuntimeException e) {
                problems.add(s.name() + ": family " + id + " route dropped (" + e.getMessage() + ")");
            }
        }
        Optional<FormRoute.Rite> slow = Optional.empty();
        if (!unchanged && o.has("slow")) {
            try {
                if (FormRoute.parse(withKind(o.getAsJsonObject("slow"))) instanceof FormRoute.Rite r) {
                    slow = Optional.of(r);
                }
            } catch (RuntimeException e) {
                problems.add(s.name() + ": family " + id + " slow rite dropped (" + e.getMessage() + ")");
            }
        }
        Optional<Dims> dims = Optional.empty();
        if (o.has("dims")) {
            JsonObject d = o.getAsJsonObject("dims");
            dims = Optional.of(new Dims(d.get("width").getAsFloat(), d.get("height").getAsFloat(), d.get("eye").getAsFloat()));
        }
        boolean itself = o.has("renders_itself") && o.get("renders_itself").getAsBoolean();
        return new RaceFamily(id, look, route, slow, dims, itself, unchanged);
    }

    private static JsonObject withKind(JsonObject slow) {
        JsonObject copy = slow.deepCopy();
        if (!copy.has("kind")) {
            copy.addProperty("kind", "rite");
        }
        return copy;
    }

    private static void readRaces(Source s, JsonObject root, Map<String, Row> out, Map<String, String> seenIn, List<String> problems) {
        if (!root.has("races")) {
            return;
        }
        for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("races").entrySet()) {
            Row row;
            try {
                JsonElement v = e.getValue();
                if (v.isJsonPrimitive()) {
                    row = new Row(v.getAsString(), 1, Optional.empty(), Optional.empty());
                } else {
                    JsonObject o = v.getAsJsonObject();
                    Optional<Dims> rd = Optional.empty();
                    if (o.has("dims")) {
                        JsonObject d = o.getAsJsonObject("dims");
                        rd = Optional.of(new Dims(d.get("width").getAsFloat(), d.get("height").getAsFloat(), d.get("eye").getAsFloat()));
                    }
                    row = new Row(o.get("family").getAsString(), o.has("tier") ? o.get("tier").getAsInt() : 1,
                            o.has("creature") ? Optional.of(o.get("creature").getAsString()) : Optional.empty(), rd);
                }
            } catch (RuntimeException ex) {
                problems.add(s.name() + ": race " + e.getKey() + " skipped (" + ex.getMessage() + ")");
                continue;
            }
            String earlier = seenIn.put(e.getKey(), s.name());
            if (earlier != null && out.get(e.getKey()) != null && !out.get(e.getKey()).family().equals(row.family())) {
                problems.add(s.name() + ": race " + e.getKey() + " overrides the row from " + earlier);
            }
            out.put(e.getKey(), row);
        }
    }

    public Optional<Resolved> resolve(String raceId) {
        if (raceId == null) {
            return Optional.empty();
        }
        Row row = races.get(raceId);
        if (row != null) {
            RaceFamily f = families.get(row.family());
            return f == null ? Optional.empty() : Optional.of(new Resolved(f, row.tier(), row.creature(), row.dims(), false));
        }
        for (Guess g : guesses) {
            if (g.pattern().matcher(raceId).matches()) {
                RaceFamily f = families.get(g.family());
                return f == null ? Optional.empty() : Optional.of(new Resolved(f, tierOfId(raceId), Optional.empty(), Optional.empty(), true));
            }
        }
        return Optional.empty();
    }

    private static int tierOfId(String raceId) {
        if (raceId.contains("divine") || raceId.contains("deity")) {
            return 3;
        }
        return raceId.contains("saint") ? 2 : 1;
    }

    public List<String> problems() {
        return problems;
    }

    /** The skill ids the loaded families name as a route. */
    public java.util.Set<String> skillIds() {
        java.util.Set<String> out = new java.util.TreeSet<>();
        for (RaceFamily f : families.values()) {
            if (f.route() instanceof FormRoute.Skill s) {
                out.add(s.skillId());
            }
        }
        return out;
    }

    public boolean hasFamily(String id) {
        return families.containsKey(id);
    }

    /** Every race with a row, for the data tests and the inventory check. */
    public Map<String, String> rowFamilies() {
        Map<String, String> out = new LinkedHashMap<>();
        races.forEach((k, v) -> out.put(k, v.family()));
        return out;
    }
}
