package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Compat wave 2, I6 (R700): Vampirism blood values and the two entity tags for the pack's creatures. Every id must exist in its jar (checked against the
 * committed id list always, and against the jars when the pack folder is there), and every entry must be optional.
 */
class ModdedMobBloodDataTest {
    private static final String PACK_MODS = "C:\\Users\\caiom\\curseforge\\minecraft\\Instances\\OFA - Holy Packs (Client)\\mods";
    private static final Set<String> OLD_NAMESPACES = Set.of("minecraft", "tensura", "enchanted", "mysticism");

    private static Path root() {
        Path base = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(base.resolve("src/main/java"))) {
            base = base.getParent();
        }
        return base;
    }

    private static JsonObject json(String path) throws IOException {
        return JsonParser.parseString(Files.readString(root().resolve(path))).getAsJsonObject();
    }

    private static Map<String, String> snapshot() throws IOException {
        Map<String, String> ids = new HashMap<>();
        for (String line : Files.readAllLines(root().resolve("docs/superpowers/research/compat-wave2/entity-ids.txt"))) {
            if (!line.isBlank() && !line.startsWith("#")) {
                String[] parts = line.split("\\|");
                ids.put(parts[0], parts[1]);
            }
        }
        return ids;
    }

    private static JsonObject blood() throws IOException {
        return json("src/main/resources/resourcepacks/vampirism_blood/data/vampirism/data_maps/entity_type/entity_blood.json").getAsJsonObject("values");
    }

    private static int bloodOf(String id) throws IOException {
        JsonObject entry = blood().getAsJsonObject(id);
        assertTrue(entry != null, id + " has no entry");
        return entry.get("blood").getAsInt();
    }

    @Test
    void everyEntryOfAPackModIsOptionalOnItsOwnMod() throws IOException {
        int checked = 0;
        for (Map.Entry<String, JsonElement> e : blood().entrySet()) {
            String ns = e.getKey().substring(0, e.getKey().indexOf(':'));
            if (OLD_NAMESPACES.contains(ns)) {
                continue;
            }
            checked++;
            boolean guarded = false;
            for (JsonElement c : e.getValue().getAsJsonObject().getAsJsonArray("neoforge:conditions")) {
                JsonObject cond = c.getAsJsonObject();
                guarded |= "neoforge:mod_loaded".equals(cond.get("type").getAsString()) && ns.equals(cond.get("modid").getAsString());
            }
            assertTrue(guarded, e.getKey() + " is not behind mod_loaded " + ns);
        }
        assertTrue(checked >= 300, "the pack creatures are missing: " + checked);
    }

    @Test
    void everyIdIsAnEntityOfItsJar() throws IOException {
        Map<String, String> ids = snapshot();
        List<String> unknown = new ArrayList<>();
        for (String id : blood().keySet()) {
            String ns = id.substring(0, id.indexOf(':'));
            if (!OLD_NAMESPACES.contains(ns) && !ids.containsKey(id)) {
                unknown.add(id);
            }
        }
        for (String tag : List.of("werewolf_prey", "supernatural_mobs")) {
            for (JsonElement v : json("src/main/resources/data/supernaturalbloodlines/tags/entity_type/" + tag + ".json").getAsJsonArray("values")) {
                String id = v.isJsonObject() ? v.getAsJsonObject().get("id").getAsString() : v.getAsString();
                String ns = id.substring(0, id.indexOf(':'));
                if (!Set.of("minecraft", "vampirism", "supernaturalbloodlines", "tensura").contains(ns) && !ids.containsKey(id)) {
                    unknown.add("#" + tag + " " + id);
                }
            }
        }
        assertTrue(unknown.isEmpty(), "not an entity of a pack jar: " + unknown);
    }

    @Test
    void theIdListMatchesTheJarsWhenTheyAreThere() throws IOException {
        Path mods = Path.of(System.getProperty("pack.mods", PACK_MODS));
        Assumptions.assumeTrue(Files.isDirectory(mods), "no pack folder here");
        Map<String, Set<String>> langByJar = new HashMap<>();
        List<String> missing = new ArrayList<>();
        for (Map.Entry<String, String> e : snapshot().entrySet()) {
            String ns = e.getKey().substring(0, e.getKey().indexOf(':'));
            String path = e.getKey().substring(e.getKey().indexOf(':') + 1);
            Path jar = mods.resolve(e.getValue());
            if (!Files.isRegularFile(jar)) {
                jar = jarWithLang(mods, ns); // the pack updated the mod: its file name changed, its entities may not have
            }
            if (jar == null) {
                missing.add(e.getValue() + " (jar)");
                continue;
            }
            Path found = jar;
            Set<String> keys = langByJar.computeIfAbsent(found.getFileName() + "/" + ns, k -> langKeys(found, ns));
            if (!keys.contains("entity." + ns + "." + path)) {
                missing.add(e.getKey() + " in " + e.getValue());
            }
        }
        assertTrue(missing.isEmpty(), "the pack changed: " + missing);
    }

    /** The pack jar that carries {@code ns}'s English lang file, or null. */
    private static Path jarWithLang(Path mods, String ns) throws IOException {
        try (var files = Files.list(mods)) {
            for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".jar"))::iterator) {
                try (ZipFile zip = new ZipFile(p.toFile())) {
                    if (zip.getEntry("assets/" + ns + "/lang/en_us.json") != null) {
                        return p;
                    }
                } catch (IOException ignored) {
                    // not a readable jar
                }
            }
        }
        return null;
    }

    private static Set<String> langKeys(Path jar, String ns) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry lang = zip.getEntry("assets/" + ns + "/lang/en_us.json");
            if (lang == null) {
                return Set.of();
            }
            try (InputStreamReader in = new InputStreamReader(zip.getInputStream(lang), StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(in).getAsJsonObject().keySet();
            }
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    @Test
    void animalsHaveBloodOnVampirismsScale() throws IOException {
        assertEquals(13, bloodOf("alexsmobs:grizzly_bear"));
        assertEquals(20, bloodOf("alexsmobs:elephant"));
        assertEquals(8, bloodOf("twilightforest:boar"));
        assertEquals(10, bloodOf("aether:flying_cow"));
        assertEquals(10, bloodOf("friendsandfoes:moobloom"));
        assertEquals(1, bloodOf("graveyard:magpie"));
        for (Map.Entry<String, JsonElement> e : blood().entrySet()) {
            int v = e.getValue().getAsJsonObject().get("blood").getAsInt();
            assertTrue(v >= 0 && v <= 20, e.getKey() + " is " + v);
        }
    }

    @Test
    void undeadConstructsAndElementalsHaveNone() throws IOException {
        for (String id : List.of("graveyard:ghoul", "graveyard:wraith", "cataclysm:draugr", "golemoverhaul:coal_golem", "twilightforest:lich", "twilightforest:carminite_golem",
                "alexsmobs:spectre", "alexsmobs:cockroach", "aether:slider", "aether:zephyr", "deeperdarker:stalker", "born_in_chaos_v1:restless_spirit", "quark:forgotten")) {
            assertEquals(0, bloodOf(id), id);
        }
    }

    @Test
    void creeperAndEndermanOverhaulCreaturesHaveBloodData() throws IOException {
        List<String> creepers = List.of("jungle", "bamboo", "desert", "badlands", "hills", "savannah", "mushroom", "swamp", "dripstone", "cave", "dark_oak", "spruce", "beach",
                "snowy", "ocean", "birch");
        for (String c : creepers) {
            assertEquals(0, bloodOf("creeperoverhaul:" + c + "_creeper"), c);
        }
        for (String id : List.of("badlands", "cave", "coral", "crimson_forest", "dark_oak", "desert", "end", "end_islands", "flower_fields", "ice_spikes", "mushroom_fields",
                "nether_wastes", "savanna", "snowy", "soulsand_valley", "swamp", "warped_forest", "windswept_hills")) {
            assertEquals(6, bloodOf("endermanoverhaul:" + id + "_enderman"), id);
        }
        for (String id : List.of("pet_enderman", "axolotl_pet_enderman", "hammerhead_pet_enderman")) {
            assertEquals(4, bloodOf("endermanoverhaul:" + id), id);
        }
        assertEquals(1, bloodOf("endermanoverhaul:scarab"));
        assertEquals(0, bloodOf("endermanoverhaul:spirit"));
        Set<String> projectiles = Set.of("ancient_pearl", "bubble_pearl", "corrupted_pearl", "crimson_pearl", "icy_pearl", "soul_pearl", "summoner_pearl", "warped_pearl", "ender_bullet");
        for (String p : projectiles) {
            assertFalse(blood().has("endermanoverhaul:" + p), p + " is not a creature");
        }
    }

    @Test
    void werewolfPreyIsGameWithBloodAndNeverTheDead() throws IOException {
        Set<String> prey = new HashSet<>();
        for (JsonElement v : json("src/main/resources/data/supernaturalbloodlines/tags/entity_type/werewolf_prey.json").getAsJsonArray("values")) {
            if (v.isJsonObject()) {
                assertFalse(v.getAsJsonObject().get("required").getAsBoolean(), v + " must be optional");
                prey.add(v.getAsJsonObject().get("id").getAsString());
            }
        }
        for (String id : List.of("twilightforest:boar", "twilightforest:deer", "twilightforest:bighorn_sheep", "aether:flying_cow", "aether:sheepuff", "alexsmobs:bison",
                "friendsandfoes:moobloom")) {
            assertTrue(prey.contains(id), id + " is not prey");
        }
        for (String id : prey) {
            assertTrue(bloodOf(id) > 0, id + " is prey without blood");
        }
    }

    @Test
    void theSpiritsAndTheDeadThatAshStopsAreOptional() throws IOException {
        Set<String> mobs = new HashSet<>();
        for (JsonElement v : json("src/main/resources/data/supernaturalbloodlines/tags/entity_type/supernatural_mobs.json").getAsJsonArray("values")) {
            assertFalse(v.getAsJsonObject().get("required").getAsBoolean(), v + " must be optional");
            mobs.add(v.getAsJsonObject().get("id").getAsString());
        }
        assertTrue(mobs.containsAll(List.of("graveyard:wraith", "graveyard:reaper", "twilightforest:wraith", "quark:wraith", "born_in_chaos_v1:restless_spirit")), mobs.toString());
    }
}
