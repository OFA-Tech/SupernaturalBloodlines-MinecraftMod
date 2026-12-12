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
    void noTwoStagesAreTheSameTextureAndEveryLineHasItsOwnPalette() throws Exception {
        Map<Integer, String> mean = new java.util.HashMap<>();
        for (String body : lineBodies()) {
            java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines/textures/entity/race_forms/models/" + body + ".png").toFile());
            long r = 0;
            long g = 0;
            long b = 0;
            long n = 0;
            for (int y = 0; y < img.getHeight(); y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    int p = img.getRGB(x, y);
                    if (p >>> 24 == 255) {
                        r += p >> 16 & 255;
                        g += p >> 8 & 255;
                        b += p & 255;
                        n++;
                    }
                }
            }
            int key = (int) ((r / n) << 16 | (g / n) << 8 | (b / n));
            String other = mean.put(key, body);
            assertTrue(other == null, body + " has the same average colour as " + other);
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
