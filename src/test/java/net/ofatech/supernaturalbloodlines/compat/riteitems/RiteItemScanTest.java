package net.ofatech.supernaturalbloodlines.compat.riteitems;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/**
 * The owner rule (2026-12-07): every rite, recipe and rule input that is not one of our unique items accepts its shared tag. Rite, spinning wheel and kettle slots are
 * exact item ids (Enchanted's codec has no tag form), so each must go through the {@code rite_item_tags} table; a crafting recipe takes a tag in its JSON. An item that
 * has no sensible tag stays exact and is named, with its reason, in {@code src/test/resources/rite_item_tags/exact-allow.txt}.
 */
class RiteItemScanTest {
    /** Crafting inputs that have a common tag but no rite entry: a recipe must name the tag for them too. */
    private static final Set<String> COMMON_TAGGED = Set.of("minecraft:leather", "minecraft:stick", "minecraft:redstone");
    /** Crafting recipes that name a tagged item on purpose: {@code <recipe file> names <item id>} and why. */
    private static final Map<String, String> CRAFT_EXACT = Map.of(
            "recipe/wolfsbane_from_werewolves.json names werewolves:wolfsbane", "the conversion of Werewolves' own wolfsbane into ours; the Enchanted flower has its own recipe");
    private static final Set<String> UNIQUE_NAMESPACES = Set.of("supernaturalbloodlines", "enchanted");

    private static Path root() {
        Path base = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(base.resolve("src/main/java"))) {
            base = base.getParent();
        }
        return base;
    }

    private static Path data() {
        return root().resolve("src/main/resources/data");
    }

    private static RiteItemTable table() throws IOException {
        List<RiteItemTable.Source> sources = new ArrayList<>();
        try (Stream<Path> all = Files.walk(data())) {
            for (Path f : all.filter(p -> p.toString().replace('\\', '/').matches(".*/data/[^/]+/rite_item_tags/[^/]+\\.json")).sorted().toList()) {
                sources.add(new RiteItemTable.Source(f.toString(), Files.readString(f)));
            }
        }
        assertTrue(!sources.isEmpty(), "no rite_item_tags files");
        RiteItemTable table = RiteItemTable.parse(sources);
        assertTrue(table.problems().isEmpty(), "the table has problems: " + table.problems());
        return table;
    }

    private static Map<String, String> allowed() throws IOException {
        Map<String, String> out = new LinkedHashMap<>();
        for (String line : Files.readAllLines(root().resolve("src/test/resources/rite_item_tags/exact-allow.txt"))) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\\|", 2);
            assertEquals(2, parts.length, "an allow line is '<item id> | <reason>': " + line);
            assertTrue(!parts[1].isBlank(), "an allow line needs a reason: " + line);
            out.put(parts[0].trim(), parts[1].trim());
        }
        return out;
    }

    private static void ids(JsonElement e, String key, List<String> out) {
        if (e.isJsonObject()) {
            for (var entry : e.getAsJsonObject().entrySet()) {
                if (entry.getKey().equals(key) && entry.getValue().isJsonPrimitive()) {
                    out.add(entry.getValue().getAsString());
                } else {
                    ids(entry.getValue(), key, out);
                }
            }
        } else if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(x -> ids(x, key, out));
        }
    }

    /** Item ids an exact-id format names as inputs: a rite's {@code items}, a wheel's or kettle's {@code ingredients} (never the {@code result}). */
    private static Map<String, List<String>> exactFormatInputs() throws IOException {
        Map<String, List<String>> named = new LinkedHashMap<>();
        try (Stream<Path> all = Files.walk(data())) {
            for (Path f : all.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                String rel = data().relativize(f).toString().replace('\\', '/');
                boolean rite = rel.matches("[^/]+/enchanted/circle_magic/rite/[^/]+\\.json");
                boolean exact = rel.matches("supernaturalbloodlines/recipe/(spinning|kettle)/[^/]+\\.json");
                if (!rite && !exact) {
                    continue;
                }
                JsonObject json = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
                JsonArray inputs = (rite ? json.get("items") : json.get("ingredients")).getAsJsonArray();
                List<String> out = new ArrayList<>();
                ids(inputs, "id", out);
                named.put(rel, out);
            }
        }
        assertTrue(named.size() > 50, "found only " + named.size() + " rite and exact-format files");
        return named;
    }

    @Test
    void everyRiteWheelAndKettleInputIsOursInTheTableOrExactOnPurpose() throws IOException {
        RiteItemTable table = table();
        Map<String, String> allow = allowed();
        List<String> loose = new ArrayList<>();
        Set<String> used = new TreeSet<>();
        for (var file : exactFormatInputs().entrySet()) {
            for (String id : file.getValue()) {
                ResourceLocation rl = ResourceLocation.parse(id);
                if (UNIQUE_NAMESPACES.contains(rl.getNamespace()) || !table.tagsOf(rl).isEmpty()) {
                    continue;
                }
                used.add(id);
                if (!allow.containsKey(id)) {
                    loose.add(file.getKey() + " names " + id);
                }
            }
        }
        assertTrue(loose.isEmpty(), "add a rite_item_tags entry, or an exact-allow.txt line with a reason: " + loose);
        Set<String> stale = new TreeSet<>(allow.keySet());
        stale.removeAll(used);
        assertTrue(stale.isEmpty(), "exact-allow.txt names items no rite needs exact any more (delete the line): " + stale);
    }

    @Test
    void noCraftingRecipeNamesAnItemThatHasATagOrATableEntry() throws IOException {
        RiteItemTable table = table();
        List<String> exact = new ArrayList<>();
        try (Stream<Path> all = Files.walk(data().resolve("supernaturalbloodlines/recipe"))) {
            for (Path f : all.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                String rel = data().relativize(f).toString().replace('\\', '/');
                if (rel.contains("/spinning/") || rel.contains("/kettle/")) {
                    continue;
                }
                List<String> items = new ArrayList<>();
                ids(JsonParser.parseString(Files.readString(f)), "item", items);
                for (String id : items) {
                    String line = rel.substring(rel.indexOf('/') + 1) + " names " + id;
                    if ((COMMON_TAGGED.contains(id) || !table.tagsOf(ResourceLocation.parse(id)).isEmpty()) && !CRAFT_EXACT.containsKey(line)) {
                        exact.add(line);
                    }
                }
            }
        }
        assertTrue(exact.isEmpty(), "name the tag in the recipe instead: " + exact);
    }
}
