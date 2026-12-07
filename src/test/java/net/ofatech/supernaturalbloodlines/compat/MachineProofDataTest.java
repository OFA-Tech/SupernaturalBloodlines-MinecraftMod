package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Compat wave 3, I20 (R724): the one entity tag of what no machine may capture, crush, copy or kill, and the capture tags of the pack's machine mods that
 * list it. Tag names were read from the jars' own tag folders (zip listing only).
 */
class MachineProofDataTest {
    private static final Map<String, String> MACHINE_TAGS = Map.of(
            "supplementaries/tags/entity_type/capture_blacklist.json", "supplementaries",
            "industrialforegoing/tags/entity_type/mob_imprisonment_tool_blacklist.json", "industrialforegoing",
            "industrialforegoing/tags/entity_type/mob_crusher_blacklist.json", "industrialforegoing",
            "industrialforegoing/tags/entity_type/mob_duplicator_blacklist.json", "industrialforegoing",
            "cyclic/tags/entity_type/magicnet_blocked.json", "cyclic");
    private static final Set<String> OURS = Set.of("mikael", "klaus", "elijah", "rebekah", "kol", "finn", "deucalion", "peter_hale", "gevaudan_host", "beast_of_gevaudan",
            "gevaudan_spirit", "hybrid_mob");

    private static Path data() {
        Path base = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(base.resolve("src/main/java"))) {
            base = base.getParent();
        }
        return base.resolve("src/main/resources/data");
    }

    private static JsonObject json(String file) throws IOException {
        return JsonParser.parseString(Files.readString(data().resolve(file))).getAsJsonObject();
    }

    @Test
    void theTagNamesEveryBossAndTheHybridMobAsOptional() throws IOException {
        Set<String> ids = new HashSet<>();
        for (JsonElement v : json("supernaturalbloodlines/tags/entity_type/machine_proof.json").getAsJsonArray("values")) {
            JsonObject o = v.getAsJsonObject();
            assertFalse(o.get("required").getAsBoolean(), o + " must be optional: its part can be off");
            ids.add(o.get("id").getAsString());
        }
        Set<String> expected = new HashSet<>();
        OURS.forEach(n -> expected.add("supernaturalbloodlines:" + n));
        assertEquals(expected, ids);
    }

    @Test
    void everyMachineModListsOurTagAsOptional() throws IOException {
        for (Map.Entry<String, String> e : MACHINE_TAGS.entrySet()) {
            JsonObject tag = json(e.getKey());
            assertFalse(tag.get("replace").getAsBoolean(), e.getKey() + " must add to the mod's list, not replace it");
            boolean listed = false;
            for (JsonElement v : tag.getAsJsonArray("values")) {
                JsonObject o = v.getAsJsonObject();
                if ("#supernaturalbloodlines:machine_proof".equals(o.get("id").getAsString())) {
                    listed = true;
                    assertFalse(o.get("required").getAsBoolean(), e.getKey());
                }
            }
            assertTrue(listed, e.getKey() + " does not list the tag");
        }
    }
}
