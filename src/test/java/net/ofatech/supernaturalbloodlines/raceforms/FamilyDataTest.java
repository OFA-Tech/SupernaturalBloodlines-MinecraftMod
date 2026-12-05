package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable.Source;
import org.junit.jupiter.api.Test;

/** The shipped family files: they parse, name only their own mod's races, define every family they use and carry their conditions. */
class FamilyDataTest {
    private static final Map<String, String> MOD_OF_FILE = Map.of("tensura", "tensura", "tensura_kumodesu", "tensura_kumodesu", "mysticism", "mysticism",
            "ascension", "ascension", "tensurahorizons", "tensurahorizons", "stextras", "stextras");
    private static final Set<String> UNCHANGED = Set.of("human_like", "vampire", "apex", "beastfolk", "harpy", "tengu", "evolved");

    private static Map<String, String> files() throws IOException, URISyntaxException {
        Path dir = Path.of(FamilyDataTest.class.getResource("/data/supernaturalbloodlines/race_forms").toURI());
        Map<String, String> out = new TreeMap<>();
        try (var s = Files.list(dir)) {
            for (Path p : s.filter(f -> f.toString().endsWith(".json")).toList()) {
                String name = p.getFileName().toString();
                out.put(name.substring(0, name.length() - 5), Files.readString(p, StandardCharsets.UTF_8));
            }
        }
        return out;
    }

    private static FamilyTable table(Map<String, String> files) {
        List<Source> sources = new ArrayList<>();
        files.forEach((n, j) -> {
            if (!n.equals("fallback")) {
                sources.add(new Source(n, j));
            }
        });
        return FamilyTable.parse(sources, files.get("fallback"));
    }

    @Test
    void everyFileParses() throws Exception {
        Map<String, String> files = files();
        assertEquals(Set.of("tensura", "tensura_kumodesu", "mysticism", "ascension", "tensurahorizons", "stextras", "ours", "fallback"), files.keySet());
        assertTrue(table(files).problems().isEmpty(), table(files).problems().toString());
    }

    @Test
    void everyRaceNamespaceMatchesItsFile() throws Exception {
        for (var e : files().entrySet()) {
            JsonObject races = JsonParser.parseString(e.getValue()).getAsJsonObject().getAsJsonObject("races");
            if (races == null) {
                continue;
            }
            String expected = e.getKey().equals("ours") ? "supernaturalbloodlines" : MOD_OF_FILE.get(e.getKey());
            for (String id : races.keySet()) {
                assertEquals(expected, id.substring(0, id.indexOf(':')), id + " is in " + e.getKey() + ".json");
            }
        }
    }

    @Test
    void noRaceInTwoFiles() throws Exception {
        Set<String> seen = new HashSet<>();
        for (var e : files().entrySet()) {
            JsonObject races = JsonParser.parseString(e.getValue()).getAsJsonObject().getAsJsonObject("races");
            if (races != null) {
                for (String id : races.keySet()) {
                    assertTrue(seen.add(id), id + " is in two files");
                }
            }
        }
        assertEquals(454, seen.size(), "the 454 races of Tensura and its addons, and ours");
    }

    @Test
    void everyFamilyReferencedIsDefined() throws Exception {
        Map<String, String> files = files();
        FamilyTable t = table(files);
        for (var e : files.entrySet()) {
            JsonObject root = JsonParser.parseString(e.getValue()).getAsJsonObject();
            if (root.has("races")) {
                for (var r : root.getAsJsonObject("races").entrySet()) {
                    assertTrue(t.resolve(r.getKey()).isPresent(), r.getKey() + " names a family that no file defines");
                }
            }
            if (root.has("patterns")) {
                for (JsonElement p : root.getAsJsonArray("patterns")) {
                    String fam = p.getAsJsonObject().get("family").getAsString();
                    assertTrue(t.hasFamily(fam), "fallback names an undefined family " + fam);
                }
            }
        }
    }

    @Test
    void unchangedFamiliesAreTheSevenListed() throws Exception {
        Map<String, String> files = files();
        FamilyTable t = table(files);
        Set<String> unchanged = new HashSet<>();
        for (var r : t.rowFamilies().entrySet()) {
            var f = t.resolve(r.getKey()).orElseThrow().family();
            if (f.unchanged()) {
                unchanged.add(f.id());
            }
        }
        assertEquals(UNCHANGED, unchanged);
    }

    @Test
    void everyFileHasItsCondition() throws Exception {
        for (var e : files().entrySet()) {
            JsonArray conditions = JsonParser.parseString(e.getValue()).getAsJsonObject().getAsJsonArray("neoforge:conditions");
            assertTrue(conditions != null && conditions.size() > 0, e.getKey() + ".json has no conditions");
            List<String> types = new ArrayList<>();
            for (JsonElement c : conditions) {
                JsonObject o = c.getAsJsonObject();
                types.add(o.get("type").getAsString() + ":" + (o.has("modid") ? o.get("modid").getAsString() : o.get("part").getAsString()));
            }
            String file = e.getKey();
            if (MOD_OF_FILE.containsKey(file)) {
                assertTrue(types.contains("neoforge:mod_loaded:" + MOD_OF_FILE.get(file)), file + " lacks mod_loaded " + MOD_OF_FILE.get(file));
            }
            if (file.equals("tensura") || file.equals("ours") || file.equals("fallback")) {
                assertTrue(types.contains("supernaturalbloodlines:part_enabled:raceForms"), file + " lacks part_enabled raceForms");
            }
        }
    }

    @Test
    void fallbackPatternsCompile() throws Exception {
        JsonArray patterns = JsonParser.parseString(files().get("fallback")).getAsJsonObject().getAsJsonArray("patterns");
        assertFalse(patterns.isEmpty());
        for (JsonElement p : patterns) {
            Pattern.compile(p.getAsJsonObject().get("regex").getAsString());
        }
    }

    @Test
    void kumodesuTaratectsRenderThemselves() throws Exception {
        FamilyTable t = table(files());
        for (String id : List.of("tensura_kumodesu:arachne", "tensura_kumodesu:queen_taratect", "tensura_kumodesu:small_lesser_taratect")) {
            assertTrue(t.resolve(id).orElseThrow().family().rendersItself(), id);
        }
        assertEquals(17, t.rowFamilies().values().stream().filter("taratect"::equals).count());
    }

    @Test
    void theHumanLikeLinesAndTheApexRacesChangeNothing() throws Exception {
        FamilyTable t = table(files());
        for (String id : List.of("tensura:human", "tensura:elf", "tensura:vampire", "ascension:blood_noble", "tensura:harpy", "mysticism:tengu", "tensura:beastfolk",
                "supernaturalbloodlines:primordial_vampire", "supernaturalbloodlines:alpha_primeval")) {
            assertTrue(t.resolve(id).orElseThrow().family().unchanged(), id);
        }
        assertEquals("moon_bound", ((net.ofatech.supernaturalbloodlines.core.raceform.FormRoute.Rite) t.resolve("mysticism:direwolf").orElseThrow().family().route()).riteId());
    }
}
