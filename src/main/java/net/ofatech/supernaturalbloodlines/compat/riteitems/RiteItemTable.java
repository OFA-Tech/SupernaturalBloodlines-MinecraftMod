package net.ofatech.supernaturalbloodlines.compat.riteitems;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;

/**
 * The owner rule (2026-12-07): a rite, spinning wheel or kettle slot that names one exact item accepts any item of that item's shared tag. {@code rite_item_tags/*.json}
 * maps an item id a rite file names to the tag ids whose members may fill the slot. One way: a tag member fills the named item, never the reverse. Pure (ids as text and
 * predicates), so the loader and the tests need no game class; {@link RiteItems} is the side that holds stacks.
 */
public final class RiteItemTable {
    public record Source(String name, String json) {
    }

    private static final RiteItemTable EMPTY = new RiteItemTable(Map.of(), List.of());
    private static volatile RiteItemTable current = EMPTY;

    private final Map<ResourceLocation, List<ResourceLocation>> tags;
    private final List<String> problems;

    private RiteItemTable(Map<ResourceLocation, List<ResourceLocation>> tags, List<String> problems) {
        this.tags = tags;
        this.problems = problems;
    }

    public static RiteItemTable current() {
        return current;
    }

    public static void set(RiteItemTable table) {
        current = table;
    }

    /** Merges the sources in the order given; a bad line is a problem and the rest of its file still loads. */
    public static RiteItemTable parse(List<Source> sources) {
        Map<ResourceLocation, List<ResourceLocation>> tags = new LinkedHashMap<>();
        List<String> problems = new ArrayList<>();
        for (Source source : sources) {
            JsonObject items = itemsOf(source, problems);
            if (items == null) {
                continue;
            }
            for (Map.Entry<String, JsonElement> line : items.entrySet()) {
                ResourceLocation item = ResourceLocation.tryParse(line.getKey());
                List<ResourceLocation> wanted = tagsOf(line.getValue());
                if (item == null || wanted == null) {
                    problems.add(source.name() + ": '" + line.getKey() + "' is not an item id with a tag id (or a list of them, without #)");
                    continue;
                }
                List<ResourceLocation> merged = tags.computeIfAbsent(item, k -> new ArrayList<>());
                wanted.stream().filter(t -> !merged.contains(t)).forEach(merged::add);
            }
        }
        Map<ResourceLocation, List<ResourceLocation>> frozen = new LinkedHashMap<>();
        tags.forEach((k, v) -> frozen.put(k, List.copyOf(v)));
        return new RiteItemTable(Map.copyOf(frozen), List.copyOf(problems));
    }

    private static JsonObject itemsOf(Source source, List<String> problems) {
        try {
            JsonElement root = JsonParser.parseString(source.json());
            if (root.isJsonObject() && root.getAsJsonObject().get("items") instanceof JsonObject items) {
                return items;
            }
            problems.add(source.name() + ": no \"items\" object");
        } catch (RuntimeException e) {
            problems.add(source.name() + ": not valid JSON (" + e.getMessage() + ")");
        }
        return null;
    }

    /** @return the tag ids of a value (one string or a list of strings), or null when any is not a plain tag id. */
    private static List<ResourceLocation> tagsOf(JsonElement value) {
        List<ResourceLocation> out = new ArrayList<>();
        Collection<JsonElement> parts = value.isJsonArray() ? value.getAsJsonArray().asList() : List.of(value);
        if (parts.isEmpty()) {
            return null;
        }
        for (JsonElement part : parts) {
            if (!part.isJsonPrimitive() || !part.getAsJsonPrimitive().isString()) {
                return null;
            }
            ResourceLocation tag = ResourceLocation.tryParse(part.getAsString());
            if (tag == null) {
                return null;
            }
            out.add(tag);
        }
        return out;
    }

    public Set<ResourceLocation> items() {
        return tags.keySet();
    }

    public int size() {
        return tags.size();
    }

    public List<String> problems() {
        return problems;
    }

    public List<ResourceLocation> tagsOf(ResourceLocation item) {
        return tags.getOrDefault(item, List.of());
    }

    /** @return whether an item that is in the tags {@code haveIsIn} says it is fills a slot naming {@code need}; a requirement with components stays exact. */
    public boolean accepts(ResourceLocation need, boolean needHasComponents, Predicate<ResourceLocation> haveIsIn) {
        if (needHasComponents) {
            return false;
        }
        for (ResourceLocation tag : tagsOf(need)) {
            if (haveIsIn.test(tag)) {
                return true;
            }
        }
        return false;
    }

    /** @return the id among {@code needIds} that an item fills (its own id first, then a tag), or its own id when it fills none: the kind a stack counts as. */
    public String kindOf(String haveId, Predicate<ResourceLocation> haveIsIn, Collection<String> needIds) {
        if (needIds.contains(haveId)) {
            return haveId;
        }
        for (String need : needIds) {
            ResourceLocation id = ResourceLocation.tryParse(need);
            if (id != null && accepts(id, false, haveIsIn)) {
                return need;
            }
        }
        return haveId;
    }
}
