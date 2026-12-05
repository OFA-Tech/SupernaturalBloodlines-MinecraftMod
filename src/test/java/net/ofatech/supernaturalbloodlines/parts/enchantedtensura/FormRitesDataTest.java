package net.ofatech.supernaturalbloodlines.parts.enchantedtensura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.parts.raceforms.RaceFormsConfig;
import org.junit.jupiter.api.Test;

/** The eight family rite files: both part conditions, the form factory with their own id, the numbers of docs/balance.md, and ingredients a player can get. */
class FormRitesDataTest {
    private static final List<String> RITES = List.of("moon_bound", "feast", "cocoon", "carved_body", "flesh", "shrink", "shed_skin", "second_shape");
    private static final Map<String, Integer> POWER = Map.of("moon_bound", 8000, "feast", 6000, "cocoon", 8000, "carved_body", 6000, "flesh", 10000,
            "shrink", 8000, "shed_skin", 4000, "second_shape", 12000);
    private static final Path ROOT = net.ofatech.supernaturalbloodlines.SourceTree.root().resolve("src/main/resources/data/supernaturalbloodlines/enchanted/circle_magic/rite");

    private static JsonObject rite(String id) throws Exception {
        return JsonParser.parseString(Files.readString(ROOT.resolve("rite_of_" + id + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void everyRiteFileHasBothPartConditions() throws Exception {
        for (String id : RITES) {
            Set<String> parts = new HashSet<>();
            for (JsonElement c : rite(id).getAsJsonArray("neoforge:conditions")) {
                parts.add(c.getAsJsonObject().get("part").getAsString());
            }
            assertEquals(Set.of("enchantedTensura", "raceForms"), parts, id);
        }
    }

    @Test
    void everyRiteUsesTheFormFactoryWithItsId() throws Exception {
        for (String id : RITES) {
            JsonObject factory = rite(id).getAsJsonObject("factory");
            assertEquals("supernaturalbloodlines:form", factory.get("type").getAsString(), id);
            assertEquals(id, factory.get("rite").getAsString(), id);
        }
    }

    @Test
    void powersAreTheBalanceTable() throws Exception {
        String balance = Files.readString(net.ofatech.supernaturalbloodlines.SourceTree.root().resolve("docs/balance.md"), StandardCharsets.UTF_8);
        for (String id : RITES) {
            assertEquals(POWER.get(id), rite(id).get("power").getAsInt(), id);
            assertTrue(balance.contains("`rite_of_" + id + "` " + POWER.get(id)), "docs/balance.md does not list " + id + " at " + POWER.get(id));
        }
    }

    @Test
    void ingredientsAreVanillaOrOurs() throws Exception {
        for (String id : RITES) {
            for (JsonElement item : rite(id).getAsJsonArray("items")) {
                String ns = item.getAsJsonObject().get("id").getAsString().split(":")[0];
                assertTrue(ns.equals("minecraft") || ns.equals("supernaturalbloodlines"), id + " asks for an item of " + ns);
            }
        }
    }

    @Test
    void everyRiteHasAnEpSetting() {
        assertEquals(Set.copyOf(RITES), Set.copyOf(RaceFormsConfig.riteIds()));
        assertEquals(8, RaceFormsConfig.EP_DEFAULTS.size());
    }

    @Test
    void everyRiteHasItsLines() throws Exception {
        JsonObject lang = JsonParser.parseString(Files.readString(net.ofatech.supernaturalbloodlines.SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines/lang/en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        for (String id : RITES) {
            assertTrue(lang.has("rite.supernaturalbloodlines.rite_of_" + id), id);
            assertTrue(lang.has("supernaturalbloodlines.hub.rites.desc.rite_of_" + id + ".1"), id);
        }
        for (String key : List.of("off", "no_form", "wrong_family", "naming", "already_open", "short_ep", "no_log", "no_room")) {
            assertTrue(lang.has("supernaturalbloodlines.raceform.refusal." + key), key);
        }
    }
}
