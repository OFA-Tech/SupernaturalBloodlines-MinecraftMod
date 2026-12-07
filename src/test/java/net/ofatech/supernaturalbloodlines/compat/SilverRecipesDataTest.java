package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Compat wave 3, I21 (R725): the pack's AlmostUnified rewrites a named silver ingredient to the pack's preferred silver (config: Create, then Mekanism), so a crafting
 * recipe of ours that names {@code werewolves:silver_ingot} would ask for another mod's ingot. A recipe takes our silver tag instead. The exceptions are the rites and
 * Enchanted's spinning wheel, whose ingredients are exact item ids (Enchanted's rite codec has no tag form) and that AlmostUnified does not read as recipes.
 */
class SilverRecipesDataTest {
    private static final Set<String> EXACT_ID_FORMATS = Set.of("recipe/spinning/silver_poppet.json");

    private static Path data() {
        Path base = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(base.resolve("src/main/java"))) {
            base = base.getParent();
        }
        return base.resolve("src/main/resources/data/supernaturalbloodlines");
    }

    private static void collect(JsonElement e, List<String> out) {
        if (e.isJsonObject()) {
            for (var entry : e.getAsJsonObject().entrySet()) {
                if (entry.getKey().equals("item") && entry.getValue().isJsonPrimitive()) {
                    out.add(entry.getValue().getAsString());
                } else {
                    collect(entry.getValue(), out);
                }
            }
        } else if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(x -> collect(x, out));
        }
    }

    @Test
    void noCraftingRecipeNamesAnotherModsSilver() throws IOException {
        List<String> named = new ArrayList<>();
        try (Stream<Path> files = Files.walk(data().resolve("recipe"))) {
            for (Path f : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                String rel = data().relativize(f).toString().replace('\\', '/');
                if (EXACT_ID_FORMATS.contains(rel)) {
                    continue;
                }
                List<String> items = new ArrayList<>();
                collect(JsonParser.parseString(Files.readString(f)), items);
                items.stream().filter(i -> i.matches(".*:silver_(ingot|nugget)")).forEach(i -> named.add(rel + " names " + i));
            }
        }
        assertTrue(named.isEmpty(), "use #supernaturalbloodlines:silver_ingots: " + named);
    }

    @Test
    void theSilverTagStillTakesEverySilverIngot() throws IOException {
        Set<String> ids = new HashSet<>();
        for (JsonElement v : JsonParser.parseString(Files.readString(data().resolve("tags/item/silver_ingots.json"))).getAsJsonObject().getAsJsonArray("values")) {
            ids.add(v.getAsJsonObject().get("id").getAsString());
        }
        assertTrue(ids.containsAll(Set.of("#c:ingots/silver", "werewolves:silver_ingot", "tensura:silver_ingot")), ids.toString());
    }

    @Test
    void theMoonRingAndTheMoonstoneTakeTheTag() throws IOException {
        for (String name : List.of("moon_ring", "moonstone")) {
            JsonObject recipe = JsonParser.parseString(Files.readString(data().resolve("recipe/" + name + ".json"))).getAsJsonObject();
            List<String> tags = new ArrayList<>();
            collectTags(recipe, tags);
            assertEquals(List.of("supernaturalbloodlines:silver_ingots"), tags, name);
        }
    }

    private static void collectTags(JsonElement e, List<String> out) {
        if (e.isJsonObject()) {
            for (var entry : e.getAsJsonObject().entrySet()) {
                if (entry.getKey().equals("tag") && entry.getValue().isJsonPrimitive()) {
                    out.add(entry.getValue().getAsString());
                } else {
                    collectTags(entry.getValue(), out);
                }
            }
        } else if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(x -> collectTags(x, out));
        }
    }
}
