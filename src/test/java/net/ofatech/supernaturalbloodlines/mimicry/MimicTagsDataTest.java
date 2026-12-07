package net.ofatech.supernaturalbloodlines.mimicry;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The two entity type tags the Mimicry part reads: they parse, and an entry of another mod is optional. */
class MimicTagsDataTest {
    private static JsonObject read(String name) throws IOException {
        try (var in = MimicTagsDataTest.class.getResourceAsStream("/data/supernaturalbloodlines/tags/entity_type/" + name + ".json")) {
            assertTrue(in != null, name + " is missing");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static Set<String> ids(JsonObject tag) {
        Set<String> out = new HashSet<>();
        for (JsonElement e : tag.getAsJsonArray("values")) {
            out.add(e.isJsonObject() ? e.getAsJsonObject().get("id").getAsString() : e.getAsString());
        }
        return out;
    }

    @Test
    void forbiddenHoldsTheFormsNoOneMayTake() throws IOException {
        JsonObject tag = read("mimic_forbidden");
        assertFalse(tag.get("replace").getAsBoolean());
        assertTrue(ids(tag).containsAll(Set.of("minecraft:player", "minecraft:ender_dragon", "minecraft:wither")));
    }

    @Test
    void forbiddenHoldsOtherModsBosses() throws IOException {
        Set<String> ids = ids(read("mimic_forbidden"));
        assertTrue(ids.containsAll(Set.of("#c:bosses", "#twilightforest:bosses", "#block_factorys_bosses:bf_boss")), "boss tags missing: " + ids);
    }

    @Test
    void allowedIsAnExceptionListOfOptionalEntries() throws IOException {
        JsonObject tag = read("mimic_allowed");
        assertFalse(tag.get("replace").getAsBoolean());
        assertTrue(ids(tag).contains("tensura:ifrit"), "the Ifrit of the Copied Abilities table is a form");
    }

    @Test
    void humanHoldsTheVillagersAndTensurasPeople() throws IOException {
        Set<String> ids = ids(read("mimic_human"));
        assertTrue(ids.containsAll(Set.of("minecraft:villager", "minecraft:witch", "minecraft:wandering_trader")));
        assertFalse(ids.contains("minecraft:zombie_villager"), "a zombie villager is a zombie");
    }

    @Test
    void everyEntryOfAnotherModIsOptional() throws IOException {
        for (String name : new String[] {"mimic_forbidden", "mimic_allowed", "mimic_human"}) {
            for (JsonElement e : read(name).getAsJsonArray("values")) {
                String id = e.isJsonObject() ? e.getAsJsonObject().get("id").getAsString() : e.getAsString();
                if (!id.startsWith("minecraft:")) {
                    assertTrue(e.isJsonObject() && !e.getAsJsonObject().get("required").getAsBoolean(), name + ": " + id + " must be required:false");
                }
            }
        }
    }
}
