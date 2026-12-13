package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Owner 2026-12-13: the draconic head showed one red and one yellow eye. The eye cubes sat inside the snout, so from the front only the outer cube's side and the
 * maroon nostrils showed. Every eye cube's front face must be in the open, not inside another cube of the head.
 */
class DraconicEyesTest {
    @Test
    void everyEyeCubeShowsItsFrontFace() throws Exception {
        JsonObject head = find(geo(), "head");
        JsonObject eyes = find(head, "eyes");
        JsonArray pivot = eyes.getAsJsonArray("pivot");
        List<float[]> solid = new ArrayList<>();
        head.getAsJsonArray("cubes").forEach(c -> solid.add(box(c, 0, 0, 0)));
        int eyeCubes = 0;
        for (JsonElement c : eyes.getAsJsonArray("cubes")) {
            float[] e = box(c, pivot.get(0).getAsFloat(), pivot.get(1).getAsFloat(), pivot.get(2).getAsFloat());
            float cx = (e[0] + e[3]) / 2;
            float cy = (e[1] + e[4]) / 2;
            float front = e[2] - 0.01f;
            for (float[] s : solid) {
                boolean inside = cx > s[0] && cx < s[3] && cy > s[1] && cy < s[4] && front > s[2] && front < s[5];
                assertFalse(inside, "an eye's front face is buried in a head cube at x " + cx + " y " + cy);
            }
            eyeCubes++;
        }
        assertEquals(4, eyeCubes, "an inner and an outer cube per eye");
    }

    /** {minX, minY, minZ, maxX, maxY, maxZ} of a cube, moved by the bone's pivot. */
    private static float[] box(JsonElement cube, float px, float py, float pz) {
        JsonObject o = cube.getAsJsonObject();
        JsonArray at = o.getAsJsonArray("origin");
        JsonArray s = o.getAsJsonArray("size");
        float x = at.get(0).getAsFloat() + px;
        float y = at.get(1).getAsFloat() + py;
        float z = at.get(2).getAsFloat() + pz;
        return new float[] {x, y, z, x + s.get(0).getAsFloat(), y + s.get(1).getAsFloat(), z + s.get(2).getAsFloat()};
    }

    private static JsonObject geo() throws Exception {
        try (var in = DraconicEyesTest.class.getResourceAsStream("/assets/supernaturalbloodlines/race_forms/geo/models/dnewt_draconic.json")) {
            return JsonParser.parseString(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static JsonObject find(JsonElement e, String name) {
        if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            if (o.has("name") && name.equals(o.get("name").getAsString())) {
                return o;
            }
            for (var en : o.entrySet()) {
                JsonObject f = find(en.getValue(), name);
                if (f != null) {
                    return f;
                }
            }
        } else if (e.isJsonArray()) {
            for (JsonElement c : e.getAsJsonArray()) {
                JsonObject f = find(c, name);
                if (f != null) {
                    return f;
                }
            }
        }
        return null;
    }
}
