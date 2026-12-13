package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import net.ofatech.supernaturalbloodlines.core.raceform.PartRamps;
import org.junit.jupiter.api.Test;

/**
 * Owner 2026-12-13: the True Dragonewt's draconic head showed "one red eye and one yellow eye". The red one was a nostril on the snout's front, painted in the mouth's dark
 * red just under the brow, which reads as an eye. Nothing on the front of the head but the eyes may be red.
 */
class DraconicHeadTest {
    private static final String ASSETS = "/assets/supernaturalbloodlines/";

    @Test
    void nothingOnTheSnoutsFrontReadsAsARedEye() throws Exception {
        JsonObject geo;
        try (var in = DraconicHeadTest.class.getResourceAsStream(ASSETS + "race_forms/geo/models/dnewt_draconic.json")) {
            geo = JsonParser.parseString(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        }
        BufferedImage png;
        try (var in = DraconicHeadTest.class.getResourceAsStream(ASSETS + "textures/entity/race_forms/models/dnewt_draconic.png")) {
            png = ImageIO.read(in);
        }
        List<String> red = new ArrayList<>();
        for (JsonObject head : bones(geo, "head")) {
            for (JsonElement e : head.getAsJsonArray("cubes")) {
                JsonObject c = e.getAsJsonObject();
                JsonArray size = c.getAsJsonArray("size");
                // the small cubes on the snout's front (nostrils, teeth): their texels as drawn
                if (size.get(0).getAsDouble() > 1.2 || c.getAsJsonArray("origin").get(2).getAsDouble() > -13) {
                    continue;
                }
                int u = c.getAsJsonArray("uv").get(0).getAsInt();
                int v = c.getAsJsonArray("uv").get(1).getAsInt();
                for (int y = 0; y < 2; y++) {
                    for (int x = 0; x < 4; x++) {
                        int p = png.getRGB(u + x, v + y);
                        if (p >>> 24 == 0) {
                            continue;
                        }
                        int rgb = PartRamps.tint("dnewt_draconic", p) & 0xFFFFFF;
                        float[] hsb = java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
                        boolean reddish = (hsb[0] < 0.05f || hsb[0] > 0.93f) && hsb[1] > 0.3f;
                        if (reddish) {
                            red.add(c.get("origin") + " " + Integer.toHexString(rgb));
                        }
                    }
                }
            }
        }
        assertTrue(red.isEmpty(), "red texels on the snout's front read as a red eye: " + red);
    }

    private static List<JsonObject> bones(JsonElement e, String name) {
        List<JsonObject> out = new ArrayList<>();
        if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            if (o.has("name") && name.equals(o.get("name").getAsString()) && o.has("cubes")) {
                out.add(o);
            }
            o.entrySet().forEach(en -> out.addAll(bones(en.getValue(), name)));
        } else if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(x -> out.addAll(bones(x, name)));
        }
        return out;
    }
}
