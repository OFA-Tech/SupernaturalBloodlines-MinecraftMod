package net.ofatech.supernaturalbloodlines.core.skillmap;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Loads the shapes in src/test/resources/skillmap (made from the two mods' jars by tools/skillmap-fixtures.ps1). */
final class Fixtures {
    static final List<String> LEVELS = List.of("vampire_level", "hunter_level", "werewolf_level");
    static final List<String> LORDS = List.of("vampire_lord", "hunter_lord", "werewolf_lord");

    private Fixtures() {
    }

    static ShapeNode shape(String name) {
        try (InputStream in = Fixtures.class.getResourceAsStream("/skillmap/" + name + ".json")) {
            return node(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static ShapeNode node(JsonObject o) {
        List<String> skills = new ArrayList<>();
        o.getAsJsonArray("skills").forEach(s -> skills.add(s.getAsString()));
        List<ShapeNode> kids = new ArrayList<>();
        JsonElement c = o.get("children");
        if (c instanceof JsonArray arr) {
            arr.forEach(k -> kids.add(node(k.getAsJsonObject())));
        }
        return new ShapeNode(o.get("id").getAsString(), skills, kids);
    }

    static void skills(ShapeNode n, List<String> into) {
        into.addAll(n.skills());
        n.children().forEach(c -> skills(c, into));
    }
}
