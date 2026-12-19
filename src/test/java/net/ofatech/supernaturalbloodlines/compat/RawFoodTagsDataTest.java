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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Owner 2026-12-17: the raw foods of the pack that werewolf-likes eat as raw ({@code c:rawmeats}, {@code werewolves:raw_fish}) and hybrid types drink blood from
 * ({@code supernaturalbloodlines:livers}, {@code supernaturalbloodlines:raw_meats}). Every entry is optional, nothing cooked is listed, and every id exists in its
 * pack jar (checked when the pack folder is there).
 */
class RawFoodTagsDataTest {
    private static final String PACK_MODS = "C:\\Users\\caiom\\curseforge\\minecraft\\Instances\\OFA - Holy Packs (Client)\\mods";
    private static final List<String> FILES = List.of("c/tags/item/rawmeats.json", "werewolves/tags/item/raw_fish.json",
            "supernaturalbloodlines/tags/item/livers.json", "supernaturalbloodlines/tags/item/raw_meats.json");
    private static final List<String> ORGANS = List.of("brain", "guts", "liver", "lungs", "stomach", "animal_brain", "animal_guts", "animal_liver", "animal_lungs", "animal_stomach");

    private static Path data() {
        Path base = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(base.resolve("src/main/java"))) {
            base = base.getParent();
        }
        return base.resolve("src/main/resources/data");
    }

    private static Set<String> values(String file) throws IOException {
        Set<String> out = new LinkedHashSet<>();
        for (JsonElement v : JsonParser.parseString(Files.readString(data().resolve(file))).getAsJsonObject().getAsJsonArray("values")) {
            JsonObject o = v.getAsJsonObject();
            assertFalse(o.get("required").getAsBoolean(), file + " has a required entry: " + o);
            out.add(o.get("id").getAsString());
        }
        return out;
    }

    @Test
    void theTagsHoldExactlyTheApprovedItems() throws IOException {
        Set<String> rawmeats = new LinkedHashSet<>(List.of("tensura:raw_armorsaurus_meat", "tensura:raw_blade_tiger_meat", "tensura:cattledeer_beef",
                "tensura:raw_giant_bat_meat", "tensura:raw_serpent_meat", "tensura:giant_ant_leg", "tensura:knight_spider_leg", "alexscaves:vesper_wing",
                "deep_aether:raw_quail", "born_in_chaos_v1:monster_flesh", "cataclysm:amethyst_crab_meat"));
        ORGANS.forEach(o -> rawmeats.add("create_vampirism:" + o));
        assertEquals(rawmeats, values("c/tags/item/rawmeats.json"));
        // pack food audit 2026-12-19: Sea Dwellers' mussel and salmon roe and Cataclysm's lionfish are raw fish none of the shared tags hold
        assertEquals(Set.of("#c:foods/raw_fish", "#c:raw_fish", "seadwellers:mussel", "seadwellers:salmon_roe", "cataclysm:lionfish"),
                values("werewolves/tags/item/raw_fish.json"));
        assertEquals(Set.of("werewolves:liver", "create_vampirism:liver", "create_vampirism:animal_liver"), values("supernaturalbloodlines/tags/item/livers.json"));
        Set<String> oneDrop = new LinkedHashSet<>();
        ORGANS.stream().filter(o -> !o.endsWith("liver")).forEach(o -> oneDrop.add("create_vampirism:" + o));
        oneDrop.addAll(List.of("quark:crab_leg", "born_in_chaos_v1:monster_flesh", "cataclysm:amethyst_crab_meat"));
        assertEquals(oneDrop, values("supernaturalbloodlines/tags/item/raw_meats.json"));
    }

    @Test
    void nothingCookedNorInfiniteNorAHeartIsListed() throws IOException {
        for (String file : FILES) {
            for (String id : values(file)) {
                assertFalse(id.contains("cooked") || id.contains("smoked") || id.contains("steak") || id.contains("blessed"), file + " lists " + id);
                assertFalse(id.equals("artifacts:everlasting_beef"), file + " lists the infinite beef");
                assertFalse(id.contains("heart"), file + " lists a heart; hearts have their own mapping (RawMeatBlood.HEARTS)");
            }
        }
    }

    @Test
    void everyIdExistsInItsPackJar() throws IOException {
        Path mods = Path.of(System.getProperty("pack.mods", PACK_MODS));
        Assumptions.assumeTrue(Files.isDirectory(mods), "no pack folder here");
        Map<String, List<String>> items = new HashMap<>();
        for (String file : FILES) {
            for (String id : values(file)) {
                if (!id.startsWith("#")) {
                    items.computeIfAbsent(id.substring(0, id.indexOf(':')), k -> new ArrayList<>()).add(id.substring(id.indexOf(':') + 1));
                }
            }
        }
        items.computeIfAbsent("vampirism", k -> new ArrayList<>()).addAll(List.of("human_heart", "weak_human_heart"));
        Set<String> found = new LinkedHashSet<>();
        List<Path> jars;
        try (Stream<Path> files = Files.list(mods)) {
            jars = files.filter(f -> f.getFileName().toString().endsWith(".jar")).toList();
        }
        for (Path jar : jars) {
            try (ZipFile zip = new ZipFile(jar.toFile())) {
                items.forEach((ns, paths) -> paths.forEach(p -> {
                    if (zip.getEntry("assets/" + ns + "/models/item/" + p + ".json") != null) {
                        found.add(ns + ":" + p);
                    }
                }));
            }
        }
        List<String> missing = new ArrayList<>();
        items.forEach((ns, paths) -> paths.forEach(p -> {
            if (!found.contains(ns + ":" + p)) {
                missing.add(ns + ":" + p);
            }
        }));
        assertTrue(missing.isEmpty(), "not in any pack jar: " + missing);
    }
}
