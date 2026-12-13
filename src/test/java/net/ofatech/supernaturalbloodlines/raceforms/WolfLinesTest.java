package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.core.appearance.LookChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.Geometry;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import org.junit.jupiter.api.Test;

/** The wolf lines of Mysticism: every race that is not Ranga's starts on a body of ours of its own line and stage, the bodies keep Ranga's rig, and Ranga's are untouched. */
class WolfLinesTest {
    private static final Path GEO = SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines/race_forms/geo/models");
    private static final Set<String> RANGA = Set.of("wolf_tempest", "wolf_star");

    /** The wolf races of mysticism.json. */
    private static List<String> wolfRaces() throws Exception {
        var root = com.google.gson.JsonParser.parseString(Files.readString(SourceTree.root().resolve("src/main/resources/data/supernaturalbloodlines/race_forms/mysticism.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        List<String> out = new ArrayList<>();
        root.getAsJsonObject("races").entrySet().forEach(e -> {
            if (e.getValue().isJsonPrimitive() && e.getValue().getAsString().equals("wolf")) {
                out.add(e.getKey());
            }
        });
        return out;
    }

    private static List<String> lineBodies() {
        return PieceNames.BODY_VARIANTS.get("wolf").stream().filter(b -> !RANGA.contains(b)).toList();
    }

    private static Geometry geometry(String body) throws Exception {
        return Geometry.parse(Files.readString(GEO.resolve(body + ".json"), StandardCharsets.UTF_8));
    }

    private static void collect(List<Geometry.Bone> list, List<String> names, int[] cubes) {
        for (Geometry.Bone b : list) {
            names.add(b.name());
            cubes[0] += b.cubes().size();
            collect(b.children(), names, cubes);
        }
    }

    private static String startBody(String race) {
        List<String> set = ShowLooks.defaults(race, Form.TRUE);
        return set.isEmpty() ? "" : set.getFirst();
    }

    @Test
    void everyWolfRaceButTheDirewolfAndRangaStartsOnABodyOfItsOwnLine() throws Exception {
        List<String> races = wolfRaces();
        assertEquals(38, races.size());
        Set<String> seen = new HashSet<>();
        for (String race : races) {
            String body = startBody(race);
            if (race.equals("mysticism:direwolf") || race.equals("mysticism:tempest_star_wolf")) {
                assertEquals(race.equals("mysticism:direwolf") ? "" : "wolf_star", body, race + " is not mine to change");
                continue;
            }
            assertTrue(lineBodies().contains(body), race + " starts on " + body);
            assertTrue(seen.add(body), race + " shares its body " + body + " with another race");
        }
        assertEquals(36, seen.size());
        assertEquals(Set.copyOf(lineBodies()), seen, "every line body is some race's own");
    }

    @Test
    void eachBodyHasRangasRigAndAtMostThirtyBones() throws Exception {
        List<String> need = List.of("body", "strike", "howl", "neck", "head", "howl_jaw", "ear_l", "ear_r", "held", "leg_fl", "leg_fl_low", "leg_br", "leg_br_low", "tail1", "tail2", "tail3");
        for (String body : lineBodies()) {
            List<String> names = new ArrayList<>();
            int[] cubes = {0};
            collect(geometry(body).mounts().get(0).bones(), names, cubes);
            assertTrue(names.size() <= 30, body + " has " + names.size() + " bones");
            assertEquals(names.size(), new HashSet<>(names).size(), body + " has two bones of one name");
            assertTrue(names.containsAll(need), body + " lacks " + need.stream().filter(n -> !names.contains(n)).toList());
        }
    }

    @Test
    void eachLineGrowsMoreStrikingWithItsStages() throws Exception {
        for (String[] line : List.of(new String[] {"red", "volcanic"}, new String[] {"blue", "ocean"}, new String[] {"green", "gale"}, new String[] {"brown", "mountain"}, new String[] {"black", "magic"},
                new String[] {"darkness", "penumbra"}, new String[] {"light", "antumbra"}, new String[] {"purple", "planet"})) {
            assertGrows(List.of("wolf_fang_" + line[0], "wolf_mystic_" + line[0], "wolf_spirit_" + line[1]));
        }
        assertGrows(List.of("wolf_frost", "wolf_frost_nivalis", "wolf_spirit_glacier"));
        assertGrows(List.of("wolf_guitar", "wolf_guitar_amped", "wolf_spirit_string"));
        assertGrows(List.of("wolf_scorch", "wolf_scorch_blazing", "wolf_spirit_molten"));
        assertGrows(List.of("wolf_constellation", "wolf_spirit_storm", "wolf_divine"));
    }

    private static void assertGrows(List<String> stages) throws Exception {
        int last = 0;
        for (String body : stages) {
            int[] cubes = {0};
            collect(geometry(body).mounts().get(0).bones(), new ArrayList<>(), cubes);
            assertTrue(cubes[0] > last * 1.2, body + " (" + cubes[0] + " cubes) is not clearly more than the stage before (" + last + ")");
            last = cubes[0];
        }
    }

    @Test
    void everyTextureIsAGreyRampAndTheLineColourIsTheBodysDefaultTint() throws Exception {
        Map<Long, String> sums = new java.util.HashMap<>();
        Map<Integer, String> tints = new java.util.HashMap<>();
        for (String body : lineBodies()) {
            java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines/textures/entity/race_forms/models/" + body + ".png").toFile());
            long sum = 0;
            for (int y = 0; y < img.getHeight(); y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    int p = img.getRGB(x, y);
                    if (p >>> 24 != 0) {
                        assertEquals(p >> 16 & 255, p >> 8 & 255, body + " is not grey at " + x + "," + y);
                        assertEquals(p >> 16 & 255, p & 255, body + " is not grey at " + x + "," + y);
                        sum += (p & 255) * 31L + x * 7L + y;
                    }
                }
            }
            String other = sums.put(sum, body);
            assertTrue(other == null, body + " is the same texture as " + other);
            int tint = geometry(body).tint();
            assertTrue(tint != 0xffffff, body + " has no default tint, so it would draw grey");
            tints.putIfAbsent(tint, body);
        }
        assertTrue(tints.size() >= 13, "every line has a tint of its own: " + tints);
    }

    @Test
    void noTwoFangBodiesAreTheSameShape() throws Exception {
        Map<String, String> shapes = new java.util.HashMap<>();
        for (String body : lineBodies().stream().filter(b -> b.startsWith("wolf_fang_") || List.of("wolf_frost", "wolf_guitar", "wolf_scorch").contains(b)).toList()) {
            String shape = geometry(body).mounts().get(0).bones().toString();
            String other = shapes.put(shape, body);
            assertTrue(other == null, body + " has the same geometry as " + other);
        }
        assertEquals(11, shapes.size());
    }

    @Test
    void theTopStagesOfALineHaveACrestOfTheirOwn() throws Exception {
        Set<String> crests = new HashSet<>();
        for (String body : List.of("wolf_spirit_volcanic", "wolf_spirit_ocean", "wolf_spirit_magic", "wolf_spirit_antumbra", "wolf_spirit_glacier", "wolf_spirit_molten", "wolf_spirit_storm")) {
            var bodyBone = geometry(body).mounts().get(0).bones().stream().filter(b -> b.name().equals("body")).findFirst().orElseThrow();
            assertTrue(crests.add(bodyBone.cubes().toString()), body + " has the same back as another top stage");
        }
    }

    @Test
    void aBodyPickedInTheGalleryDropsTheRacesTintAndKeepsItsOwn() throws Exception {
        net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.RaceLook tinted = new net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.RaceLook(
                List.of(), java.util.Optional.of("wolf_fang_red"), new net.minecraft.nbt.CompoundTag(), 0xff8800, 1.5f, 0f, List.of(), false, Set.of("x"), java.util.Optional.empty());
        var drawn = tinted.onChosenBody();
        assertEquals(net.ofatech.supernaturalbloodlines.core.raceform.Tint.NONE, drawn.tint());
        assertEquals(tinted.scale(), drawn.scale());
        assertEquals(tinted.hide(), drawn.hide());
        assertEquals(tinted.model(), drawn.model());
        assertEquals(0xff8800, tinted.tint(), "the race's look keeps its tint for the creature copy");
        assertEquals(0xff8800, tinted.tint(), "the race's look keeps its tint for the creature copy");
        assertEquals(net.ofatech.supernaturalbloodlines.core.raceform.Tint.NONE, drawn.onChosenBody().tint(), "and doing it twice changes nothing");
    }

    @Test
    void theAccentLayerIsAGreyTextureOnTheSameLayoutWithItsOwnTint() throws Exception {
        Path accents = SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines/textures/entity/race_forms/accents");
        Path models = SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines/textures/entity/race_forms/models");
        for (String body : lineBodies()) {
            var accent = geometry(body).accent();
            assertTrue(accent.isPresent(), body + " has no accent layer (its eyes are on it)");
            assertTrue(accent.get().glow(), body + "'s accent does not glow");
            assertTrue(accent.get().tint() != 0xffffff && accent.get().tint() != 0, body + " has no default accent tint, so its accent would draw white");
            java.awt.image.BufferedImage acc = javax.imageio.ImageIO.read(accents.resolve(body + ".png").toFile());
            java.awt.image.BufferedImage coat = javax.imageio.ImageIO.read(models.resolve(body + ".png").toFile());
            assertEquals(coat.getWidth(), acc.getWidth(), body);
            assertEquals(coat.getHeight(), acc.getHeight(), body);
            int lit = 0;
            for (int y = 0; y < acc.getHeight(); y++) {
                for (int x = 0; x < acc.getWidth(); x++) {
                    int p = acc.getRGB(x, y);
                    if (p >>> 24 != 0) {
                        lit++;
                        assertEquals(p >> 16 & 255, p >> 8 & 255, body + " accent is not grey at " + x + "," + y);
                        assertEquals(p >> 16 & 255, p & 255, body + " accent is not grey at " + x + "," + y);
                        assertEquals(0, coat.getRGB(x, y) >>> 24, body + " paints " + x + "," + y + " on the coat and on the accent");
                    }
                }
            }
            assertTrue(lit >= 6, body + " has an empty accent layer");
        }
        var plain = Geometry.parse("{\"texture\":[16,16],\"mounts\":[{\"attach\":\"root\",\"bones\":[{\"name\":\"a\",\"pivot\":[0,0,0],\"cubes\":[{\"origin\":[0,0,0],\"size\":[1,1,1],\"uv\":[0,0]}]}]}]}");
        assertTrue(plain.accent().isEmpty(), "a body with no accent keeps drawing once");
        var with = Geometry.parse("{\"texture\":[16,16],\"accent\":{\"tint\":\"#ff8a2a\",\"glow\":true},\"mounts\":[{\"attach\":\"root\",\"bones\":[{\"name\":\"a\",\"pivot\":[0,0,0],\"cubes\":[{\"origin\":[0,0,0],\"size\":[1,1,1],\"uv\":[0,0]}]}]}]}");
        assertEquals(0xff8a2a, with.accent().orElseThrow().tint());
        assertTrue(with.accent().orElseThrow().glow());
        assertTrue(Files.readString(SourceTree.root().resolve("src/main/java/net/ofatech/supernaturalbloodlines/parts/raceforms/client/pieces/ModelBodies.java"), StandardCharsets.UTF_8).contains("RenderType.eyes(at)"), "the draw uses the glow render type for the accent");
    }

    @Test
    void theLinesWhoseIdentityIsASecondColourHaveAnAccentOfAnotherHueThanTheCoat() throws Exception {
        for (String body : List.of("wolf_spirit_volcanic", "wolf_spirit_molten", "wolf_scorch", "wolf_guitar", "wolf_spirit_string", "wolf_spirit_storm", "wolf_constellation", "wolf_divine")) {
            Geometry g = geometry(body);
            int a = g.accent().orElseThrow().tint();
            int c = g.tint();
            assertTrue(a != c, body + " has the same tint for coat and accent");
        }
    }

    @Test
    void theWolfTreeOffersLineBodiesAndRangasStaysAnExtra() {
        // a direwolf's tree reaches every wolf: all the bodies are offered, Ranga's first
        List<String> tree = List.of("mysticism:direwolf|wolf", "mysticism:red_fang|wolf", "mysticism:mystical_red_fang|wolf", "mysticism:volcanic_spirit_wolf|wolf", "mysticism:divine_wolf|wolf");
        List<String> offered = SlotOffer.variants(Slot.BODY, SlotOffer.treePieces(tree, (r, f) -> List.of(), List.of()), List.of());
        assertEquals(List.of("wolf_fang_red", "wolf_mystic_red", "wolf_spirit_volcanic", "wolf_divine"), offered, "a red line's tree reaches its three stages and the divine wolf");
        for (String body : offered) {
            assertTrue(ShowLooks.bodyReached("wolf", "mysticism:direwolf", tree, body), body);
        }
        assertFalse(ShowLooks.bodyReached("wolf", "mysticism:red_fang", List.of("mysticism:red_fang|wolf"), "wolf_fang_blue"), "a body of another line is not offered");
        assertTrue(ShowLooks.bodyReached("wolf", "mysticism:red_fang", List.of("mysticism:red_fang|wolf"), "wolf_mystic_red"), "the line's later stages are its show's, like Ranga's");
        assertFalse(ShowLooks.bodyReached("wolf", "mysticism:red_fang", List.of("mysticism:red_fang|wolf"), "wolf_divine"), "the divine wolf is not in a lone fang's show");
    }

    @Test
    void aResetGivesTheRaceItsStageAndRangasStarWolfKeepsHisBody() {
        LookChoices reset = ShowLooks.reset(LookChoices.EMPTY, "mysticism:mystical_blue_fang", Form.TRUE);
        assertEquals(List.of("wolf_mystic_blue"), SlotOffer.chosenIn(reset.of(Form.TRUE), Slot.BODY));
        assertEquals(List.of("wolf_star"), SlotOffer.chosenIn(ShowLooks.reset(LookChoices.EMPTY, "mysticism:tempest_star_wolf", Form.TRUE).of(Form.TRUE), Slot.BODY));
        assertEquals(List.of(), SlotOffer.chosenIn(ShowLooks.reset(LookChoices.EMPTY, "mysticism:direwolf", Form.TRUE).of(Form.TRUE), Slot.BODY), "a direwolf stays Tensura's");
        assertEquals(LookChoices.EMPTY, ShowLooks.reset(LookChoices.EMPTY, "mysticism:direwolf", Form.HUMAN));
    }
}
