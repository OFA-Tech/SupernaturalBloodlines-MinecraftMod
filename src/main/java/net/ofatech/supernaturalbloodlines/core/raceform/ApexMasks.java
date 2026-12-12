package net.ofatech.supernaturalbloodlines.core.raceform;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The face marks of the apex races, as data ({@code assets/supernaturalbloodlines/race_forms/apex_masks.json}): each is an 8 by 8 grid of the four grey shades (light to dark,
 * {@code .} nothing) drawn at Steve's fit. The grid is moved to a skin's own face the way the hand-made masks are: its rows above the eyes follow the eyes' row, the eye row
 * repeats for as tall as the eyes are, the rows under them follow the eyes, the last two follow the mouth, and each half follows its own eye's column. The grey is drawn through
 * the piece's tint, so one mask serves every colour (style guide rule 2). Pure.
 */
public final class ApexMasks {
    public static final String RESOURCE = "/assets/supernaturalbloodlines/race_forms/apex_masks.json";

    private static volatile Map<String, String[]> loaded;
    private static volatile int[] ramp;

    private ApexMasks() {
    }

    private static void load() {
        if (loaded != null) {
            return;
        }
        try (InputStream in = ApexMasks.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("missing " + RESOURCE);
            }
            JsonObject root = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray colours = root.getAsJsonArray("ramp");
            int[] r = new int[colours.size()];
            for (int i = 0; i < r.length; i++) {
                r[i] = 0xFF000000 | Integer.parseInt(colours.get(i).getAsString(), 16);
            }
            Map<String, String[]> out = new LinkedHashMap<>();
            root.getAsJsonObject("masks").entrySet().forEach(e -> {
                JsonArray rows = e.getValue().getAsJsonArray();
                String[] grid = new String[rows.size()];
                for (int i = 0; i < grid.length; i++) {
                    grid[i] = rows.get(i).getAsString();
                }
                out.put(e.getKey(), grid);
            });
            ramp = r;
            loaded = Map.copyOf(out);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Whether the piece is one of these masks. */
    public static boolean has(String piece) {
        load();
        return loaded.containsKey(piece);
    }

    /** Every mask name, for tests. */
    public static java.util.Set<String> names() {
        load();
        return loaded.keySet();
    }

    /** The grid of a mask, 8 rows of 8 characters. */
    public static String[] grid(String piece) {
        load();
        return loaded.get(piece);
    }

    /** The grey of a shade digit, 0xAARRGGBB. */
    public static int grey(int shade) {
        load();
        return ramp[Math.max(0, Math.min(ramp.length - 1, shade))];
    }

    /**
     * Where one cell of the grid lands on a skin's face, or null when it falls off the face or on the hair: {@code {x, y}} in face pixels. Pure, so a test can check a mask
     * follows a skin whose eyes are lower or whose mouth is further left.
     */
    public static int[] place(FaceMap map, int gx, int gy) {
        FaceMap.Eyes e = map.eyes();
        FaceMap.Mouth m = map.mouth();
        int x = gx < 4 ? gx + (e.leftX() - 1) : gx + (e.rightX() - 5);
        int y;
        if (gy < 4) {
            y = e.row() - (4 - gy);
            if (y <= map.hairLine()) {
                return null;
            }
        } else if (gy == 4) {
            y = e.row();
        } else if (gy == 5) {
            y = e.row() + e.height();
        } else {
            y = m.row() + (gy - 6);
        }
        return x < 0 || x > 7 || y < 0 || y > 7 ? null : new int[] {x, y};
    }

    /** Paints the mask into {@code out} (the 64 by 64 skin layout) with the face's x origin {@code dx}; returns whether the piece is one of these masks. */
    public static boolean paint(int[] out, int dx, FaceMap map, String piece) {
        if (!has(piece)) {
            return false;
        }
        String[] grid = loaded.get(piece);
        int height = map.eyes().height();
        for (int gy = 0; gy < grid.length; gy++) {
            for (int gx = 0; gx < grid[gy].length(); gx++) {
                char c = grid[gy].charAt(gx);
                if (c == '.') {
                    continue;
                }
                int shade = c == 'f' ? 2 : c - '0';
                int argb = grey(shade);
                if (c == 'f') {
                    argb = (argb & 0x00FFFFFF) | 0x80000000;
                }
                int[] at = place(map, gx, gy);
                if (at == null) {
                    continue;
                }
                // the eye row repeats for as tall as the eyes are
                int rows = gy == 4 ? Math.max(1, height) : 1;
                for (int i = 0; i < rows; i++) {
                    int y = at[1] + i;
                    if (y <= 7) {
                        out[(8 + y) * 64 + dx + at[0]] = argb;
                    }
                }
            }
        }
        return true;
    }
}
