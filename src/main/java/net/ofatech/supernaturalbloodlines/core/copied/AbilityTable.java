package net.ofatech.supernaturalbloodlines.core.copied;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

/**
 * The creature types that give traits and abilities, read from the data files in path order (a later file replaces an entry of an earlier one). An entry
 * is checked here and never trusted: unknown kinds and traits are dropped, at most {@value MobEntry#MAX_ABILITIES} abilities and
 * {@value MobEntry#MAX_TRAITS} traits are kept and numbers are clamped. A bad entry or file costs only itself.
 */
public final class AbilityTable {
    public static final AbilityTable EMPTY = new AbilityTable(Map.of(), List.of());

    private static final int MAX_COST = 1_000_000;
    private static final int MIN_COOLDOWN = 20;
    private static final int MAX_COOLDOWN = 72_000;
    private static final double MAX_POWER = 100.0;

    public record Source(String name, String json) {
    }

    private final Map<ResourceLocation, MobEntry> entries;
    private final List<String> problems;

    private AbilityTable(Map<ResourceLocation, MobEntry> entries, List<String> problems) {
        this.entries = entries;
        this.problems = problems;
    }

    public static AbilityTable parse(List<Source> sources) {
        Map<ResourceLocation, MobEntry> out = new LinkedHashMap<>();
        List<String> problems = new ArrayList<>();
        for (Source source : sources) {
            JsonObject root;
            try {
                JsonElement parsed = JsonParser.parseString(source.json());
                if (!parsed.isJsonObject()) {
                    problems.add(source.name() + ": not an object");
                    continue;
                }
                root = parsed.getAsJsonObject();
            } catch (RuntimeException e) {
                problems.add(source.name() + ": not JSON");
                continue;
            }
            if (!(root.get("entries") instanceof JsonObject entries)) {
                problems.add(source.name() + ": no entries object");
                continue;
            }
            for (Map.Entry<String, JsonElement> row : entries.entrySet()) {
                ResourceLocation type = ResourceLocation.tryParse(row.getKey());
                if (type == null || !(row.getValue() instanceof JsonObject body)) {
                    problems.add(source.name() + ": " + row.getKey() + " is not a creature type with an object");
                    continue;
                }
                out.put(type, entry(source.name() + ": " + row.getKey(), body, problems));
            }
        }
        return new AbilityTable(Map.copyOf(out), List.copyOf(problems));
    }

    private static MobEntry entry(String where, JsonObject body, List<String> problems) {
        List<String> traits = new ArrayList<>();
        if (body.get("traits") instanceof JsonArray list) {
            for (JsonElement t : list) {
                String name = t.isJsonPrimitive() ? t.getAsString() : "";
                if (!Catalogue.TRAITS.contains(name)) {
                    problems.add(where + ": unknown trait '" + name + "'");
                } else if (!traits.contains(name) && traits.size() < MobEntry.MAX_TRAITS) {
                    traits.add(name);
                }
            }
        }
        List<AbilityDef> abilities = new ArrayList<>();
        if (body.get("abilities") instanceof JsonArray list) {
            for (JsonElement a : list) {
                Optional<AbilityDef> def = a instanceof JsonObject o ? ability(where, o, problems) : Optional.empty();
                if (def.isPresent() && abilities.stream().noneMatch(x -> x.kind().equals(def.get().kind())) && abilities.size() < MobEntry.MAX_ABILITIES) {
                    abilities.add(def.get());
                }
            }
        }
        return new MobEntry(traits, abilities);
    }

    private static Optional<AbilityDef> ability(String where, JsonObject o, List<String> problems) {
        String kind = o.get("kind") != null && o.get("kind").isJsonPrimitive() ? o.get("kind").getAsString() : "";
        Optional<AbilityDef> base = Catalogue.defaults(kind);
        if (base.isEmpty()) {
            problems.add(where + ": unknown ability kind '" + kind + "'");
            return Optional.empty();
        }
        try {
            int cost = o.has("cost") ? o.get("cost").getAsInt() : base.get().cost();
            int cooldown = o.has("cooldown") ? o.get("cooldown").getAsInt() : base.get().cooldown();
            double power = o.has("power") ? o.get("power").getAsDouble() : base.get().power();
            return Optional.of(new AbilityDef(kind, Math.max(0, Math.min(MAX_COST, cost)), Math.max(MIN_COOLDOWN, Math.min(MAX_COOLDOWN, cooldown)),
                    Math.max(0.0, Math.min(MAX_POWER, Double.isNaN(power) ? 0.0 : power))));
        } catch (RuntimeException e) {
            problems.add(where + ": the numbers of '" + kind + "' are not numbers");
            return Optional.empty();
        }
    }

    public Optional<MobEntry> entry(ResourceLocation type) {
        return Optional.ofNullable(entries.get(type));
    }

    public int size() {
        return entries.size();
    }

    public List<String> problems() {
        return problems;
    }
}
