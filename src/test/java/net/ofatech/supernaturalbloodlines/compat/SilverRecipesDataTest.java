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
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Compat wave 3, I21 (R725): the pack's AlmostUnified rewrites a named silver ingredient to the pack's preferred silver (config: Create, then Mekanism), so a crafting
 * recipe of ours that names {@code werewolves:silver_ingot} would ask for another mod's ingot. A recipe takes our silver tag instead. The exceptions are the rites and
 * Enchanted's spinning wheel, whose ingredients are exact item ids (Enchanted's rite codec has no tag form) and that AlmostUnified does not read as recipes. Those
 * name a silver item only as the key of {@code SilverIngredientMixin}, which makes any item of our silver tags satisfy it (the same matcher serves the rites and the wheel).
 */
class SilverRecipesDataTest {
    private static final Set<String> EXACT_ID_FORMATS = Set.of("recipe/spinning/silver_poppet.json");
    private static final Pattern SILVER = Pattern.compile(".*:silver_(ingot|nugget)");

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

    private static Set<String> tagIds(String file) throws IOException {
        Set<String> ids = new HashSet<>();
        for (JsonElement v : JsonParser.parseString(Files.readString(data().resolve("tags/item/" + file))).getAsJsonObject().getAsJsonArray("values")) {
            ids.add(v.getAsJsonObject().get("id").getAsString());
        }
        return ids;
    }

    private static void collectIds(JsonElement e, List<String> out) {
        if (e.isJsonObject()) {
            for (var entry : e.getAsJsonObject().entrySet()) {
                if (entry.getKey().equals("id") && entry.getValue().isJsonPrimitive()) {
                    out.add(entry.getValue().getAsString());
                } else {
                    collectIds(entry.getValue(), out);
                }
            }
        } else if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(x -> collectIds(x, out));
        }
    }

    @Test
    void theNuggetTagTakesEveryCommonSilverNugget() throws IOException {
        assertTrue(tagIds("silver_nuggets.json").containsAll(Set.of("#c:nuggets/silver", "werewolves:silver_nugget")));
    }

    @Test
    void everySilverAnIngredientNamesIsOneOurSilverTagsWiden() throws IOException {
        Set<String> widened = new HashSet<>(tagIds("silver_ingots.json"));
        widened.addAll(tagIds("silver_nuggets.json"));
        List<String> loose = new ArrayList<>();
        List<Path> files = new ArrayList<>();
        try (Stream<Path> all = Files.walk(data().getParent())) {
            all.filter(p -> p.toString().replace('\\', '/').matches(".*/enchanted/circle_magic/rite/[^/]+\\.json")).forEach(files::add);
        }
        files.add(data().resolve("recipe/spinning/silver_poppet.json"));
        assertTrue(files.size() > 5, "found no rite files: " + files);
        for (Path f : files) {
            List<String> ids = new ArrayList<>();
            collectIds(JsonParser.parseString(Files.readString(f)), ids);
            ids.stream().filter(i -> SILVER.matcher(i).matches() && !widened.contains(i)).forEach(i -> loose.add(f.getFileName() + " names " + i));
        }
        assertTrue(loose.isEmpty(), "a rite or the wheel names a silver no tag of ours widens: " + loose);
    }

    @Test
    void theSilverMixinIsListedAndLoaded() throws IOException {
        Path res = data().getParent().getParent();
        assertTrue(Files.readString(res.resolve("supernaturalbloodlines.silver.mixins.json")).contains("SilverIngredientMixin"));
        assertTrue(Files.readString(res.getParent().getParent().resolve("main/templates/META-INF/neoforge.mods.toml")).contains("silver.mixins.json"));
    }

    @Test
    void theMoonRingAndTheMoonstoneTakeTheTag() throws IOException {
        // moon_ring now uses the jewellery recipe type with jewellery_metals (which includes silver_ingots) and black_kyanite
        JsonObject recipe = JsonParser.parseString(Files.readString(data().resolve("recipe/moon_ring.json"))).getAsJsonObject();
        assertEquals("supernaturalbloodlines:jewellery", recipe.get("type").getAsString(), "moon_ring should use the jewellery recipe type");
        List<String> tags = new ArrayList<>();
        collectTags(recipe, tags);
        assertTrue(tags.contains("supernaturalbloodlines:jewellery_metals"), "moon_ring should reference jewellery_metals tag: " + tags);
        assertTrue(tags.contains("supernaturalbloodlines:black_kyanite"), "moon_ring should reference black_kyanite tag: " + tags);
        // moonstone keeps its original format
        JsonObject moonstone = JsonParser.parseString(Files.readString(data().resolve("recipe/moonstone.json"))).getAsJsonObject();
        List<String> msTags = new ArrayList<>();
        collectTags(moonstone, msTags);
        assertEquals(1, msTags.stream().filter("supernaturalbloodlines:silver_ingots"::equals).count(), "moonstone: " + msTags);
        assertEquals(List.of("c:gems/amethyst"), msTags.stream().filter(t -> !t.equals("supernaturalbloodlines:silver_ingots")).toList(), "moonstone");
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
