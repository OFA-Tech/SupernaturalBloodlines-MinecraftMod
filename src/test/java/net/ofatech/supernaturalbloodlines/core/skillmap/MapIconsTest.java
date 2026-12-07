package net.ofatech.supernaturalbloodlines.core.skillmap;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapIconsTest {
    private static Set<String> textures() throws IOException {
        try (InputStream in = MapIconsTest.class.getResourceAsStream("/skillmap/foreign_textures.txt")) {
            return new HashSet<>(List.of(new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")));
        }
    }

    private static JsonObject actions() throws IOException {
        try (InputStream in = MapIconsTest.class.getResourceAsStream("/skillmap/foreign_actions.json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void aVampirismSkillUsesItsSkillPicture() {
        var c = MapIcons.candidates(MapNode.Source.VAMPIRISM, "vampirism:vampire_speed", null);
        assertEquals(List.of(new MapIcons.Ref(false, "vampirism", "textures/skills/vampire_speed.png")), c);
        assertEquals("vampirism:textures/skills/vampire_speed.png", c.get(0).id());
    }

    @Test
    void aVampirismActionSkillUsesItsActionsPictureFirstLikeVampirismsOwnScreen() {
        var c = MapIcons.candidates(MapNode.Source.VAMPIRISM, "vampirism:vampire_regeneration", "vampirism:regen");
        assertEquals("vampirism:textures/actions/regen.png", c.get(0).id());
        assertEquals("vampirism:textures/skills/vampire_regeneration.png", c.get(1).id());
    }

    @Test
    void aWerewolvesSkillUsesItsOwnNamespace() {
        assertEquals("werewolves:textures/skills/thick_fur.png", MapIcons.candidates(MapNode.Source.WEREWOLVES, "werewolves:thick_fur", null).get(0).id());
        assertEquals("werewolves:textures/actions/beast_form.png", MapIcons.candidates(MapNode.Source.WEREWOLVES, "werewolves:beast_form", "werewolves:beast_form").get(0).id());
    }

    @Test
    void aWerewolfLordTreeKeepsVampirismsPictureForTheSharedSkill() {
        assertEquals("vampirism:textures/skills/vampire_minion_collect.png", MapIcons.candidates(MapNode.Source.WEREWOLVES, "vampirism:vampire_minion_collect", null).get(0).id());
    }

    @Test
    void ourSkillsAreOurOwnSkillPictures() {
        var c = MapIcons.candidates(MapNode.Source.SUPERNATURAL, "S-VAM-4", null);
        assertEquals(1, c.size());
        assertTrue(c.get(0).ours());
        assertEquals("ours:S-VAM-4", c.get(0).id());
    }

    @Test
    void nothingThereIsNull() {
        assertNull(MapIcons.resolve(MapNode.Source.VAMPIRISM, "vampirism:nope", null, r -> false));
    }

    @Test
    void everyRealVampirismAndWerewolvesSkillFindsItsPictureInTheShippedFiles() throws IOException {
        Set<String> tex = textures();
        JsonObject acts = actions();
        List<String> skills = new ArrayList<>();
        for (String n : java.util.stream.Stream.concat(Fixtures.LEVELS.stream(), Fixtures.LORDS.stream()).toList()) {
            Fixtures.skills(Fixtures.shape(n), skills);
        }
        Set<String> distinct = new HashSet<>(skills);
        int fallbacks = 0;
        for (String id : distinct) {
            String action = acts.has(id) ? acts.get(id).getAsString() : null;
            var ref = MapIcons.resolve(id.startsWith("werewolves") ? MapNode.Source.WEREWOLVES : MapNode.Source.VAMPIRISM, id, action, r -> tex.contains(r.id()));
            if (ref == null) {
                fallbacks++;
                System.out.println("no picture for " + id);
            }
        }
        assertEquals(0, fallbacks, "skills that would draw the unknown rune");
        assertTrue(distinct.size() > 90, "the fixtures hold the real trees: " + distinct.size());
    }
}
