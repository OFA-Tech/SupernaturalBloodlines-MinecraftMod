package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import org.junit.jupiter.api.Test;

/** looks.json: every family that is drawn has a look, every piece it names exists, every creature is a resource location, and a bad entry is skipped. */
class LooksJsonTest {
    private static final Path ROOT = SourceTree.root();

    private static String looks() throws Exception {
        return Files.readString(ROOT.resolve("src/main/resources/assets/supernaturalbloodlines/race_forms/looks.json"), StandardCharsets.UTF_8);
    }

    /** The families the data files define that are drawn: not unchanged and not drawn by another mod. */
    private static Set<String> drawnFamilies() throws Exception {
        Set<String> out = new HashSet<>();
        try (var files = Files.list(ROOT.resolve("src/main/resources/data/supernaturalbloodlines/race_forms"))) {
            for (Path f : files.toList()) {
                JsonObject root = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
                if (!root.has("families")) {
                    continue;
                }
                for (var e : root.getAsJsonObject("families").entrySet()) {
                    JsonObject def = e.getValue().getAsJsonObject();
                    boolean unchanged = def.has("human") && "unchanged".equals(def.get("human").getAsString());
                    boolean itself = def.has("renders_itself") && def.get("renders_itself").getAsBoolean();
                    if (!unchanged && !itself) {
                        out.add(e.getKey());
                    }
                }
            }
        }
        return out;
    }

    @Test
    void everyDrawnFamilyHasALook() throws Exception {
        Map<String, LookAssets.LookSpec> parsed = LookAssets.parse(looks());
        Set<String> missing = new HashSet<>(drawnFamilies());
        missing.removeAll(parsed.keySet());
        assertTrue(missing.isEmpty(), "families with no look: " + missing);
        Set<String> extra = new HashSet<>(parsed.keySet());
        extra.removeAll(drawnFamilies());
        assertTrue(extra.isEmpty(), "looks of no family: " + extra);
    }

    @Test
    void everyPieceNameExists() throws Exception {
        for (var e : LookAssets.parse(looks()).entrySet()) {
            for (String piece : e.getValue().pieces()) {
                assertTrue(PieceNames.ALL.contains(piece), e.getKey() + " names the unknown piece " + piece);
            }
            assertTrue(e.getValue().creature().isPresent() || !e.getValue().pieces().isEmpty(), e.getKey() + " draws nothing");
        }
    }

    @Test
    void creatureIdsAreResourceLocations() throws Exception {
        JsonObject root = JsonParser.parseString(looks()).getAsJsonObject();
        for (var e : root.entrySet()) {
            JsonObject o = e.getValue().getAsJsonObject();
            if (o.has("creature")) {
                assertTrue(ResourceLocation.tryParse(o.get("creature").getAsString()) != null, e.getKey());
            }
            if (o.has("races")) {
                o.getAsJsonObject("races").entrySet().forEach(r -> assertTrue(ResourceLocation.tryParse(r.getValue().getAsString()) != null, r.getKey()));
            }
        }
    }

    @Test
    void parseOfABadEntryIsSkippedNotThrown() {
        Map<String, LookAssets.LookSpec> parsed = LookAssets.parse("{\"good\":{\"creature\":\"tensura:slime\"},\"bad\":{\"creature\":\"Not A Location!\"},\"worse\":5}");
        assertEquals(Set.of("good"), parsed.keySet());
        assertTrue(LookAssets.parse("not json").isEmpty());
        assertFalse(parsed.get("good").held().isPresent());
    }

    @Test
    void aRaceOverrideBeatsTheFamilyCreature() throws Exception {
        LookAssets.LookSpec dragon = LookAssets.parse(looks()).get("dragon");
        assertEquals("tensura:salamander", dragon.creatureFor("mysticism:scorchtail_salamander").orElseThrow().toString());
        assertTrue(dragon.creatureFor("tensura:something").isEmpty());
        LookAssets.LookSpec orc = LookAssets.parse(looks()).get("orc");
        assertEquals("tensura:orc", orc.creatureFor("tensura:orc_lord").orElseThrow().toString());
    }
}
