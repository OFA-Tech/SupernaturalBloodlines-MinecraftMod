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
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * R702: vampires burn only under a sky that has a sun with a day cycle. The dimension types of the pack that have a sky but a fixed time (no day cycle) are on
 * {@code #supernaturalbloodlines:no_sun_damage}, which Vampirism's own sun damage reads through our {@code vampirism/no_sun_damage.json}; the Aether and the Ad Astra
 * planets have a day cycle and are not listed.
 */
class SunDimensionDataTest {
    private static final String PACK_MODS = "C:\\Users\\caiom\\curseforge\\minecraft\\Instances\\OFA - Holy Packs (Client)\\mods";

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

    private static List<String> listed(String tag) throws IOException {
        List<String> ids = new ArrayList<>();
        for (JsonElement v : json("src/main/resources/data/supernaturalbloodlines/tags/dimension_type/" + tag + ".json").getAsJsonArray("values")) {
            assertFalse(v.getAsJsonObject().get("required").getAsBoolean(), v + " must be optional: the mod may be absent");
            ids.add(v.getAsJsonObject().get("id").getAsString());
        }
        return ids;
    }

    /** The dimension type file of {@code id} from the first pack jar that has it. */
    private static Optional<JsonObject> dimensionType(Path mods, String id) throws IOException {
        String entry = "data/" + id.replace(':', '/').replaceFirst("/", "/dimension_type/") + ".json";
        try (Stream<Path> jars = Files.list(mods)) {
            for (Path jar : jars.filter(p -> p.toString().endsWith(".jar")).toList()) {
                try (ZipFile zip = new ZipFile(jar.toFile())) {
                    ZipEntry e = zip.getEntry(entry);
                    if (e != null) {
                        try (InputStreamReader in = new InputStreamReader(zip.getInputStream(e), StandardCharsets.UTF_8)) {
                            return Optional.of(JsonParser.parseReader(in).getAsJsonObject());
                        }
                    }
                } catch (IOException ignored) {
                    // a jar that is not a zip is not ours to read
                }
            }
        }
        return Optional.empty();
    }

    @Test
    void vampirismsOwnSunFileReadsOurTag() throws IOException {
        JsonObject file = json("src/main/resources/data/supernaturalbloodlines/vampirism/no_sun_damage.json");
        assertEquals("#supernaturalbloodlines:no_sun_damage", file.getAsJsonArray("dimensions").get(0).getAsString());
        assertEquals(1, file.getAsJsonArray("dimensions").size());
        assertFalse(file.has("biomes") || file.has("levels"), "this file only names dimension types");
    }

    @Test
    void theNoSunListHoldsTheFixedTimeDimensionsOfThePack() throws IOException {
        List<String> ids = listed("no_sun_damage");
        assertTrue(ids.containsAll(List.of("twilightforest:twilight_forest_type", "tensura:labyrinth", "tensura:hell", "tensura:boss_area", "mysticism:elemental_realm")), ids.toString());
        assertFalse(ids.contains("aether:the_aether"), "the Aether has its own day cycle (AetherTimeAttachment) and burns as the overworld does");
        assertTrue(ids.stream().noneMatch(i -> i.startsWith("ad_astra:")), "an Ad Astra planet has a sky and a day cycle: the sun burns there");
        assertTrue(listed("sun_always").isEmpty(), "sun_always is the exception list and ships empty");
    }

    @Test
    void everyListedTypeHasASkyAndAFixedTimeInItsJar() throws IOException {
        Path mods = Path.of(System.getProperty("pack.mods", PACK_MODS));
        Assumptions.assumeTrue(Files.isDirectory(mods), "no pack folder here");
        for (String id : listed("no_sun_damage")) {
            JsonObject type = dimensionType(mods, id).orElseThrow(() -> new AssertionError(id + " is not a dimension type of any pack jar"));
            assertTrue(type.get("has_skylight").getAsBoolean(), id + " has no sky: it needs no entry");
            assertTrue(type.has("fixed_time"), id + " has a day cycle: it must not be on the list");
        }
    }

    @Test
    void theAetherAndTheAdAstraPlanetsHaveADayCycleInTheirJars() throws IOException {
        Path mods = Path.of(System.getProperty("pack.mods", PACK_MODS));
        Assumptions.assumeTrue(Files.isDirectory(mods), "no pack folder here");
        for (String id : List.of("aether:the_aether", "ad_astra:mars", "ad_astra:moon", "ad_astra:venus", "ad_astra:mercury", "ad_astra:glacio", "ad_astra:earth_orbit")) {
            JsonObject type = dimensionType(mods, id).orElseThrow(() -> new AssertionError(id + " is not a dimension type of any pack jar"));
            assertTrue(type.get("has_skylight").getAsBoolean(), id);
            assertFalse(type.has("fixed_time"), id + " has a fixed time now: decide again (R702)");
        }
    }
}
