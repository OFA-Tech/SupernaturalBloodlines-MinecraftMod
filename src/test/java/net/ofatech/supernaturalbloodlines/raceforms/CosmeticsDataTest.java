package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.core.raceform.Geometry;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.Looks;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.RaceLook;
import org.junit.jupiter.api.Test;

/** The cosmetics of all 454 races against the family files and the assets: nothing is missing, nothing names a creature a race may not rely on. */
class CosmeticsDataTest {
    private static final Path ROOT = SourceTree.root();
    private static final Path DATA = ROOT.resolve("src/main/resources/data/supernaturalbloodlines/race_forms");
    private static final Path ASSETS = ROOT.resolve("src/main/resources/assets/supernaturalbloodlines");
    /** A creature of these is there whenever a race of a Tensura addon is: Minecraft always, Tensura because every addon of it needs it. */
    private static final Set<String> SURE = Set.of("minecraft", "tensura");

    private static Map<String, String> rows() throws Exception {
        Map<String, String> out = new TreeMap<>();
        try (var files = Files.list(DATA)) {
            for (Path f : files.filter(p -> !p.getFileName().toString().equals("fallback.json")).toList()) {
                JsonObject root = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
                for (var e : root.getAsJsonObject("races").entrySet()) {
                    out.put(e.getKey(), e.getValue().isJsonPrimitive() ? e.getValue().getAsString() : e.getValue().getAsJsonObject().get("family").getAsString());
                }
            }
        }
        return out;
    }

    private static FamilyTable table() throws Exception {
        List<FamilyTable.Source> sources = new ArrayList<>();
        String fallback = "{}";
        try (var files = Files.list(DATA)) {
            for (Path f : files.toList()) {
                String json = Files.readString(f, StandardCharsets.UTF_8);
                if (f.getFileName().toString().equals("fallback.json")) {
                    fallback = json;
                } else {
                    sources.add(new FamilyTable.Source(f.getFileName().toString(), json));
                }
            }
        }
        return FamilyTable.parse(sources, fallback);
    }

    private static Looks looks() throws Exception {
        return LookAssets.parse(LooksJsonTest.looks());
    }

    @Test
    void everyOneOfTheRacesResolvesToALookOrIsDrawnByAnotherMod() throws Exception {
        Map<String, String> rows = rows();
        assertEquals(454, rows.size());
        FamilyTable table = table();
        Looks looks = looks();
        int drawn = 0;
        int worn = 0;
        for (String race : rows.keySet()) {
            var family = table.resolve(race).orElseThrow(() -> new AssertionError(race + " has no family")).family();
            if (family.rendersItself()) {
                continue;
            }
            if (family.unchanged()) {
                worn += looks.worn().containsKey(race) ? 1 : 0;
                continue;
            }
            LookAssets.LookSpec spec = looks.families().get(family.id());
            assertTrue(spec != null, race + ": the family " + family.id() + " has no look");
            assertTrue(LooksJsonTest.draws(spec.of(race)), race + " draws nothing");
            drawn++;
        }
        assertTrue(drawn > 300, "only " + drawn + " races are drawn by us");
        assertTrue(worn > 30, "only " + worn + " human-like races wear marks");
    }

    @Test
    void everyRaceEntryBelongsToItsFamilyAndEveryWornRaceToAnUnchangedOne() throws Exception {
        Map<String, String> rows = rows();
        FamilyTable table = table();
        JsonObject root = JsonParser.parseString(LooksJsonTest.looks()).getAsJsonObject();
        for (var e : root.entrySet()) {
            if (e.getKey().equals("worn")) {
                for (String race : e.getValue().getAsJsonObject().keySet()) {
                    assertTrue(rows.containsKey(race), race + " is worn but is no race");
                    assertTrue(table.resolve(race).orElseThrow().family().unchanged(), race + " is worn but its family is drawn");
                }
            } else if (e.getValue().getAsJsonObject().has("races")) {
                for (String race : e.getValue().getAsJsonObject().getAsJsonObject("races").keySet()) {
                    assertEquals(e.getKey(), rows.get(race), race + " has a look entry in the wrong family");
                }
            }
        }
    }

    @Test
    void aCreatureOfAnotherModHasAFallbackThatIsAlwaysThere() throws Exception {
        Map<String, String> rows = rows();
        Looks looks = looks();
        for (var f : looks.families().entrySet()) {
            check(f.getKey(), f.getValue().family(), null);
            for (var r : f.getValue().races().entrySet()) {
                check(r.getKey(), r.getValue(), r.getKey().substring(0, r.getKey().indexOf(':')));
            }
        }
        for (String race : rows.keySet()) {
            assertTrue(race.contains(":"), race);
        }
    }

    private static void check(String where, RaceLook look, String raceMod) {
        List<ResourceLocation> list = look.creatures();
        for (int i = 0; i < list.size(); i++) {
            String ns = list.get(i).getNamespace();
            if (SURE.contains(ns) || ns.equals(raceMod)) {
                continue;
            }
            boolean fallback = list.subList(i + 1, list.size()).stream().anyMatch(c -> SURE.contains(c.getNamespace()));
            assertTrue(fallback, where + " names " + list.get(i) + " with no fallback that is always there");
        }
    }

    @Test
    void everyBodyHasItsGeometryAndTextureAndItsHiddenBonesExist() throws Exception {
        for (String name : PieceNames.MODELS) {
            Path geo = ASSETS.resolve("race_forms/geo/models/" + name + ".json");
            assertTrue(Files.isRegularFile(geo), name + " has no geometry");
            Geometry g = Geometry.parse(Files.readString(geo, StandardCharsets.UTF_8));
            assertEquals(List.of("root"), g.mounts().stream().map(Geometry.Mount::attach).distinct().toList(), name + " is not mounted on the root");
            Path png = ASSETS.resolve("textures/entity/race_forms/models/" + name + ".png");
            assertTrue(Files.isRegularFile(png), name + " has no texture");
            int[] size = PiecesAssetsTest.pngSize(png);
            assertEquals(g.texWidth(), size[0], name + " texture width");
            assertEquals(g.texHeight(), size[1], name + " texture height");
        }
        Looks looks = looks();
        for (var f : looks.families().entrySet()) {
            for (RaceLook look : concat(f.getValue())) {
                if (look.model().isPresent()) {
                    Geometry g = Geometry.parse(Files.readString(ASSETS.resolve("race_forms/geo/models/" + look.model().get() + ".json"), StandardCharsets.UTF_8));
                    for (String bone : look.hide()) {
                        assertTrue(g.boneNames().contains(bone), f.getKey() + " hides " + bone + " which " + look.model().get() + " does not have");
                    }
                }
                assertTrue(look.scale() > 0.3f && look.scale() < 3.0f, f.getKey() + " scale " + look.scale());
            }
        }
    }

    private static List<RaceLook> concat(LookAssets.LookSpec spec) {
        List<RaceLook> out = new ArrayList<>(List.of(spec.family()));
        out.addAll(spec.races().values());
        return out;
    }

    @Test
    void everyLookEntryOfTheFileParses() throws Exception {
        JsonObject root = JsonParser.parseString(LooksJsonTest.looks()).getAsJsonObject();
        Looks looks = looks();
        int entries = 0;
        for (var e : root.entrySet()) {
            if (e.getKey().equals("worn")) {
                assertEquals(e.getValue().getAsJsonObject().size(), looks.worn().size(), "a worn entry was dropped");
            } else {
                entries++;
                JsonElement races = e.getValue().getAsJsonObject().get("races");
                assertEquals(races == null ? 0 : races.getAsJsonObject().size(), looks.families().get(e.getKey()).races().size(), e.getKey() + ": a race entry was dropped");
            }
        }
        assertEquals(entries, looks.families().size());
    }
}
