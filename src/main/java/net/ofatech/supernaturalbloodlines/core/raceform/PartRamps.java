package net.ofatech.supernaturalbloodlines.core.raceform;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Multi-material textures use a separate four-grey ramp per part (tools/art/part_ramps.py). */
public final class PartRamps {
    private static final Map<String, int[]> RAMPS = new HashMap<>();
    static {
        try (var in = PartRamps.class.getResourceAsStream("/assets/supernaturalbloodlines/race_forms/part_ramps.json")) {
            var data = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            data.entrySet().forEach(e -> {
                int[] colours = lookup(e.getValue().getAsJsonArray().asList().stream().map(r -> r.getAsString()).toList());
                for (String name : e.getKey().split(" ")) {
                    RAMPS.put(name, colours);
                }
            });
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private PartRamps() {
    }

    public static boolean has(String name) {
        return RAMPS.containsKey(name);
    }

    public static int tint(String name, int pixel) {
        return decode(pixel, RAMPS.get(name));
    }

    public static int[] lookup(List<String> ramps) {
        int[] colours = new int[256];
        int part = 0;
        for (String ramp : ramps) {
            int grey = 252 - part++;
            for (String rgb : ramp.split(" ")) {
                colours[grey] = Integer.parseInt(rgb, 16);
                grey -= 48;
            }
        }
        return colours;
    }

    public static int decode(int pixel, int[] lookup) {
        int grey = pixel & 255;
        if (lookup == null || (pixel & 0xffffff) != grey * 0x010101 || pixel >>> 24 == 0) {
            return pixel;
        }
        int rgb = lookup[grey];
        return rgb == 0 ? pixel : pixel & 0xff000000 | rgb;
    }
}
