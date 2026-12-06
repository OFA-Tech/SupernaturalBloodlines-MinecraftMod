package net.ofatech.supernaturalbloodlines.parts.artifacts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The mountain ash line's blockstate: every model it names exists with all of its textures (no purple), and every state the
 * block can be in, an old line (no properties) included, shows something.
 */
class MountainAshModelsTest {
    private static final String ASSETS = "/assets/supernaturalbloodlines/";
    private static final String[] SIDES = {"north", "east", "south", "west"};
    private static final String[] CONNECTIONS = {"none", "side", "up"};

    private static JsonObject json(String path) throws Exception {
        var in = MountainAshModelsTest.class.getResourceAsStream(ASSETS + path);
        assertNotNull(in, "missing " + path);
        try (var r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        }
    }

    private static String path(String id) {
        return id.substring(id.indexOf(':') + 1);
    }

    private static JsonArray multipart() throws Exception {
        return json("blockstates/mountain_ash_line.json").getAsJsonArray("multipart");
    }

    private static boolean matches(JsonObject when, Map<String, String> state) {
        for (var entry : when.entrySet()) {
            boolean ok;
            if (entry.getKey().equals("OR")) {
                ok = false;
                for (JsonElement e : entry.getValue().getAsJsonArray()) {
                    ok |= matches(e.getAsJsonObject(), state);
                }
            } else if (entry.getKey().equals("AND")) {
                ok = true;
                for (JsonElement e : entry.getValue().getAsJsonArray()) {
                    ok &= matches(e.getAsJsonObject(), state);
                }
            } else {
                assertTrue(state.containsKey(entry.getKey()), "the blockstate names a property the block lacks: " + entry.getKey());
                ok = List.of(entry.getValue().getAsString().split("\\|")).contains(state.get(entry.getKey()));
            }
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    private static List<String> modelsFor(Map<String, String> state) throws Exception {
        List<String> models = new ArrayList<>();
        for (JsonElement part : multipart()) {
            JsonObject p = part.getAsJsonObject();
            if (!p.has("when") || matches(p.getAsJsonObject("when"), state)) {
                models.add(p.getAsJsonObject("apply").get("model").getAsString());
            }
        }
        return models;
    }

    private static Map<String, String> state(boolean floor, boolean ceiling, int walls, int connections) {
        Map<String, String> state = new LinkedHashMap<>();
        state.put("floor", String.valueOf(floor));
        state.put("ceiling", String.valueOf(ceiling));
        for (int i = 0; i < 4; i++) {
            state.put("wall_" + SIDES[i], String.valueOf((walls >> i & 1) != 0));
            state.put(SIDES[i], CONNECTIONS[connections / (int) Math.pow(3, i) % 3]);
        }
        return state;
    }

    @Test
    void everyModelAndTextureTheBlockstateNamesExists() throws Exception {
        for (JsonElement part : multipart()) {
            String model = part.getAsJsonObject().getAsJsonObject("apply").get("model").getAsString();
            JsonObject m = json("models/" + path(model) + ".json");
            assertTrue(m.has("textures"), model + " has no textures");
            for (var tex : m.getAsJsonObject("textures").entrySet()) {
                String id = tex.getValue().getAsString();
                if (!id.startsWith("#")) {
                    assertNotNull(MountainAshModelsTest.class.getResourceAsStream(ASSETS + "textures/" + path(id) + ".png"), model + " names the missing texture " + id);
                }
            }
            assertTrue(m.getAsJsonObject("textures").has("particle"), model + " has no particle texture");
        }
    }

    @Test
    void everyStateShowsSomething() throws Exception {
        int states = 0;
        for (int floor = 0; floor < 2; floor++) {
            for (int ceiling = 0; ceiling < 2; ceiling++) {
                for (int walls = 0; walls < 16; walls++) {
                    for (int connections = 0; connections < 81; connections++) {
                        if (floor + ceiling + walls == 0) {
                            continue; // a line with no face cannot exist
                        }
                        assertTrue(!modelsFor(state(floor == 1, ceiling == 1, walls, connections)).isEmpty(),
                                "invisible state: floor " + floor + " ceiling " + ceiling + " walls " + walls + " connections " + connections);
                        states++;
                    }
                }
            }
        }
        assertEquals(2 * 2 * 16 * 81 - 81, states);
    }

    @Test
    void aLineFromBeforeTheUpdateIsADotOnTheFloor() throws Exception {
        List<String> models = modelsFor(state(true, false, 0, 0));
        assertEquals(List.of("supernaturalbloodlines:block/mountain_ash_dot"), models);
    }

    @Test
    void aConnectedSideShowsASegmentAndAClimbShowsTheWallToo() throws Exception {
        Map<String, String> side = state(true, false, 0, 0);
        side.put("north", "side");
        side.put("south", "side");
        List<String> models = modelsFor(side);
        assertEquals(2, models.stream().filter(m -> m.endsWith("mountain_ash_side")).count(), "a straight line is two segments: " + models);
        assertTrue(models.stream().noneMatch(m -> m.endsWith("mountain_ash_dot")), "a straight line has no dot: " + models);

        Map<String, String> up = new LinkedHashMap<>(side);
        up.put("north", "up");
        assertTrue(modelsFor(up).stream().anyMatch(m -> m.endsWith("mountain_ash_up")), "a climb draws the wall");
    }

    @Test
    void wallAndCeilingPiecesShowTheirOwnModel() throws Exception {
        assertTrue(modelsFor(state(false, false, 1, 0)).stream().anyMatch(m -> m.endsWith("mountain_ash_wall")));
        assertTrue(modelsFor(state(false, true, 0, 0)).stream().anyMatch(m -> m.endsWith("mountain_ash_ceiling")));
        assertTrue(modelsFor(state(false, true, 0, 0)).stream().noneMatch(m -> m.endsWith("mountain_ash_dot")), "no floor, no dot");
    }
}
