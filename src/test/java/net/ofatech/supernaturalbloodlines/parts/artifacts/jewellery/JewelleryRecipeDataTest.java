package net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Task 5's data (plan): every piece has a {@code supernaturalbloodlines:jewellery} recipe with its metal slots on {@code #jewellery_metals}, the moon ones only with
 * Werewolves, the Sun Ring on lapis; and every one of our tags a jewellery recipe names exists (a missing tag is an empty slot, so the recipe can never be made and
 * JEI hides it).
 */
class JewelleryRecipeDataTest {
    private static final List<String> PIECES = List.of("sun_ring", "moon_ring", "vervain_ring", "sun_necklace", "moon_necklace", "vervain_necklace", "sun_bracelet",
            "moon_bracelet", "vervain_bracelet");

    private static Path data() {
        Path base = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(base.resolve("src/main/java"))) {
            base = base.getParent();
        }
        return base.resolve("src/main/resources/data");
    }

    private static JsonObject recipe(String name) throws IOException {
        return JsonParser.parseString(Files.readString(data().resolve("supernaturalbloodlines/recipe/" + name + ".json"))).getAsJsonObject();
    }

    private static boolean werewolvesOnly(JsonObject r) {
        if (!r.has("neoforge:conditions")) {
            return false;
        }
        for (JsonElement c : r.getAsJsonArray("neoforge:conditions")) {
            JsonObject o = c.getAsJsonObject();
            if (o.get("type").getAsString().equals("neoforge:mod_loaded") && o.get("modid").getAsString().equals("werewolves")) {
                return true;
            }
        }
        return false;
    }

    @Test
    void everyPieceHasAJewelleryRecipe() throws IOException {
        for (String piece : PIECES) {
            JsonObject r = recipe(piece);
            assertEquals("supernaturalbloodlines:jewellery", r.get("type").getAsString(), piece);
            assertEquals("supernaturalbloodlines:" + piece, r.getAsJsonObject("result").get("id").getAsString(), piece);
            assertEquals("supernaturalbloodlines:jewellery_metals", r.getAsJsonObject("key").getAsJsonObject("M").get("tag").getAsString(), piece + " metal slot");
            assertEquals(piece.startsWith("moon_"), werewolvesOnly(r), piece + ": only the moon pieces need Werewolves");
        }
        assertEquals("c:gems/lapis", recipe("sun_ring").getAsJsonObject("key").getAsJsonObject("S").get("tag").getAsString());
    }

    @Test
    void everyTagOfOursThatARecipeNamesExists() throws IOException {
        List<String> names = new java.util.ArrayList<>(PIECES);
        names.add("black_kyanite");
        for (String name : names) {
            for (var slot : recipe(name).getAsJsonObject("key").entrySet()) {
                JsonObject key = slot.getValue().getAsJsonObject();
                if (!key.has("tag")) {
                    continue;
                }
                String tag = key.get("tag").getAsString();
                String ns = tag.substring(0, tag.indexOf(':'));
                if (ns.equals("supernaturalbloodlines")) {
                    assertTrue(Files.isRegularFile(data().resolve(ns + "/tags/item/" + tag.substring(ns.length() + 1) + ".json")), name + " names #" + tag + ", which has no tag file");
                }
            }
        }
    }

    @Test
    void blackKyaniteIsFourAmethystFourObsidianAndALapis() throws IOException {
        // NeoForge 21.1 has c:obsidians (and c:obsidians/normal), not c:obsidian: a slot on the wrong name is empty
        assertEquals("c:obsidians/normal", recipe("black_kyanite").getAsJsonObject("key").getAsJsonObject("O").get("tag").getAsString());
        // spec Q3: 4 amethyst shards, 4 obsidian, 1 lapis
        String grid = String.join("", recipe("black_kyanite").getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
        assertEquals(4, grid.chars().filter(c -> c == 'A').count(), "amethyst in " + grid);
        assertEquals(4, grid.chars().filter(c -> c == 'O').count(), "obsidian in " + grid);
        assertEquals(1, grid.chars().filter(c -> c == 'L').count(), "lapis in " + grid);
    }
}
