package net.ofatech.supernaturalbloodlines.core.raceform;

import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/** Sprite ids relative to textures/, with one optional swappable material per sprite. */
public record ItemRamps(Map<String, int[]> textures, Map<String, Map<String, int[]>> variants) {
    private static final String OUR_PACK_PREFIX = "mod/";

    public static int[] forPack(String sourcePack, int[] lookup) {
        // Decode only when the resource comes from our own mod jar (NeoForge names mod-file packs "mod/<modids>").
        return sourcePack != null && sourcePack.startsWith(OUR_PACK_PREFIX) && sourcePack.contains(SupernaturalBloodlines.MODID) ? lookup : null;
    }

    public static ItemRamps parse(JsonObject json) {
        var textures = new HashMap<String, int[]>();
        var variants = new HashMap<String, Map<String, int[]>>();
        var choices = json.getAsJsonObject("choices");
        json.getAsJsonObject("textures").entrySet().forEach(entry -> {
            var ramps = entry.getValue().getAsJsonArray().asList().stream().map(r -> r.getAsString()).toList();
            int[] base = PartRamps.lookup(ramps);
            for (String id : entry.getKey().split(" ")) {
                textures.put(id, base);
                if (choices == null || !choices.has(id)) continue;
                var choice = choices.getAsJsonObject(id);
                int part = choice.get("part").getAsInt();
                String palette = choice.get("palette").getAsString();
                var tables = new HashMap<String, int[]>();
                json.getAsJsonObject("palettes").getAsJsonObject(palette).entrySet().forEach(colour -> {
                    var swapped = new java.util.ArrayList<>(ramps);
                    // Silver was drawn with different highlights on each icon and the 3D palettes.
                    boolean legacyIcon = id.equals("item/sun_ring") || id.equals("item/moon_ring");
                    if (!(legacyIcon && palette.equals("metal") && colour.getKey().equals("silver"))) {
                        swapped.set(part, colour.getValue().getAsString());
                    }
                    tables.put(colour.getKey(), PartRamps.lookup(swapped));
                });
                variants.put(id, tables);
            }
        });
        return new ItemRamps(textures, variants);
    }
}
