package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.Looks;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.RaceLook;
import org.junit.jupiter.api.Test;

/** looks.json: every family that is drawn has a look, every piece and body it names exists, and a bad entry is skipped, not thrown for. */
class LooksJsonTest {
    private static final Path ROOT = SourceTree.root();

    static String looks() throws Exception {
        return Files.readString(ROOT.resolve("src/main/resources/assets/supernaturalbloodlines/race_forms/looks.json"), StandardCharsets.UTF_8);
    }

    /** The families the data files define that are drawn: not unchanged and not drawn by another mod. */
    static Set<String> drawnFamilies() throws Exception {
        Set<String> out = new HashSet<>();
        try (var files = Files.list(ROOT.resolve("src/main/resources/data/supernaturalbloodlines/race_forms"))) {
            for (Path f : files.toList()) {
                JsonObject root = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
                if (!root.has("families")) {
                    continue;
                }
                for (var e : root.getAsJsonObject("families").entrySet()) {
                    JsonObject def = e.getValue().getAsJsonObject();
                    boolean unchanged = def.has("human") && "unchanged".equals(def.get("human").getAsString());
                    boolean itself = def.has("renders_itself") && def.get("renders_itself").getAsBoolean();
                    if (!unchanged && !itself) {
                        out.add(e.getKey());
                    }
                }
            }
        }
        return out;
    }

    @Test
    void everyDrawnFamilyHasALook() throws Exception {
        Looks parsed = LookAssets.parse(looks());
        Set<String> missing = new HashSet<>(drawnFamilies());
        missing.removeAll(parsed.families().keySet());
        assertTrue(missing.isEmpty(), "families with no look: " + missing);
        Set<String> extra = new HashSet<>(parsed.families().keySet());
        extra.removeAll(drawnFamilies());
        assertTrue(extra.isEmpty(), "looks of no family: " + extra);
    }

    @Test
    void everyPieceAndBodyNamedExists() throws Exception {
        Looks parsed = LookAssets.parse(looks());
        for (var e : parsed.families().entrySet()) {
            for (RaceLook look : all(e.getValue())) {
                for (LookAssets.PieceRef p : look.pieces()) {
                    assertTrue(PieceNames.ALL.contains(p.name()), e.getKey() + " names the unknown piece " + p.name());
                }
                look.model().ifPresent(m -> assertTrue(PieceNames.MODELS.contains(m), e.getKey() + " names the unknown body " + m));
                assertTrue(draws(look), e.getKey() + " draws nothing");
            }
        }
        for (var e : parsed.worn().entrySet()) {
            assertFalse(e.getValue().isEmpty(), e.getKey() + " is worn with nothing");
            e.getValue().forEach(p -> assertTrue(PieceNames.ALL.contains(p.name()), e.getKey() + " wears the unknown piece " + p.name()));
        }
    }

    /** The player render is cancelled where a body of ours is drawn, so no piece is drawn on it: the family must not list pieces (the gallery would offer them). */
    @Test
    void theHorizonsBodiesListNoPiecesTheyNeverDraw() throws Exception {
        Looks parsed = LookAssets.parse(looks());
        for (String family : List.of("chimera", "phoenix", "treant", "golem", "automaton", "spider")) {
            for (RaceLook look : all(parsed.families().get(family))) {
                assertTrue(look.model().isPresent() && look.pieces().isEmpty(), family + " is a body and lists " + look.pieces());
            }
        }
    }

    @Test
    void onlyTheColossiWearTheCrownOfTheGolemBody() throws Exception {
        LookAssets.LookSpec golem = LookAssets.parse(looks()).families().get("golem");
        assertEquals(Set.of("crown"), golem.of("tensurahorizons:clay_golem").hide());
        for (String colossus : List.of("iron_colossus", "adamant_colossus", "eternal_colossus")) {
            assertTrue(golem.of("tensurahorizons:" + colossus).hide().isEmpty(), colossus);
        }
    }

    @Test
    void theArachneIsAPlayersUpperBodyOnASpiderBodyWithNoCreatureOrBodyOfOurOwnToDrawOverIt() throws Exception {
        RaceLook arachne = LookAssets.parse(looks()).families().get("arachne").of("tensurahorizons:arachne");
        List<String> names = arachne.pieces().stream().map(LookAssets.PieceRef::name).toList();
        assertTrue(names.contains("spider_lower"), names.toString());
        assertTrue(PieceNames.replacesLegs(names), "the player's legs must give way to the spider body");
        assertTrue(arachne.creatures().isEmpty() && arachne.model().isEmpty() && !arachne.plain());
    }

    @Test
    void theGhoulIsThePlayersOwnSkinGreyedWithKakuganAndNoCreature() throws Exception {
        LookAssets.LookSpec undead = LookAssets.parse(looks()).families().get("undead");
        RaceLook ghoul = undead.of("tensura:ghoul");
        assertTrue(ghoul.creatures().isEmpty() && ghoul.model().isEmpty(), "no zombie, no creature copy");
        assertTrue(ghoul.plain(), "the player's own body");
        assertTrue(ghoul.grey() >= 0.5f && ghoul.grey() <= 1f, "greyed: " + ghoul.grey());
        assertTrue(ghoul.tint() != net.ofatech.supernaturalbloodlines.core.raceform.Tint.NONE, "slightly darkened");
        List<String> names = ghoul.pieces().stream().map(LookAssets.PieceRef::name).toList();
        assertTrue(names.contains("kakugan") && names.contains("ghoul_veins"), names.toString());
        assertTrue(ghoul.pieces().stream().noneMatch(p -> PieceNames.CATCH.contains(p.name())), "the kakugan shows in true form only");
        RaceLook wight = undead.of("tensura:wight");
        assertEquals("tensura:skeleton", wight.creatures().get(0).toString());
        assertEquals(0f, wight.grey());
    }

    @Test
    void theGreyOfALookIsReadAndClamped() {
        Looks parsed = LookAssets.parse("{\"f\":{\"plain\":true,\"grey\":0.6,\"races\":{\"x:a\":{\"grey\":9},\"x:b\":{\"grey\":-1},\"x:c\":{}}}}");
        LookAssets.LookSpec f = parsed.families().get("f");
        assertEquals(0.6f, f.family().grey());
        assertEquals(1f, f.of("x:a").grey());
        assertEquals(0f, f.of("x:b").grey());
        assertEquals(0.6f, f.of("x:c").grey(), "a race inherits the family's grey");
    }

    private static List<RaceLook> all(LookAssets.LookSpec spec) {
        List<RaceLook> out = new java.util.ArrayList<>(List.of(spec.family()));
        out.addAll(spec.races().values());
        return out;
    }

    static boolean draws(RaceLook look) {
        return !look.creatures().isEmpty() || look.model().isPresent() || !look.pieces().isEmpty() || look.plain();
    }

    @Test
    void creatureIdsAreResourceLocations() throws Exception {
        JsonObject root = JsonParser.parseString(looks()).getAsJsonObject();
        for (var e : root.entrySet()) {
            if (e.getKey().equals("worn")) {
                continue;
            }
            JsonObject o = e.getValue().getAsJsonObject();
            checkCreature(o, e.getKey());
            if (o.has("races")) {
                o.getAsJsonObject("races").entrySet().forEach(r -> {
                    if (r.getValue().isJsonObject()) {
                        checkCreature(r.getValue().getAsJsonObject(), r.getKey());
                    } else {
                        assertTrue(ResourceLocation.tryParse(r.getValue().getAsString()) != null, r.getKey());
                    }
                });
            }
        }
    }

    private static void checkCreature(JsonObject o, String where) {
        if (!o.has("creature")) {
            return;
        }
        if (o.get("creature").isJsonArray()) {
            o.getAsJsonArray("creature").forEach(c -> assertTrue(ResourceLocation.tryParse(c.getAsString()) != null, where));
        } else {
            assertTrue(ResourceLocation.tryParse(o.get("creature").getAsString()) != null, where);
        }
    }

    @Test
    void aBadEntryIsSkippedNotThrown() {
        Looks parsed = LookAssets.parse("{\"good\":{\"creature\":\"tensura:slime\"},\"bad\":{\"creature\":\"Not A Location!\"},\"worse\":5,"
                + "\"badtint\":{\"creature\":\"tensura:slime\",\"tint\":\"red\"},\"worn\":{\"a:b\":[\"halo\"],\"c:d\":5}}");
        assertEquals(Set.of("good", "badtint"), parsed.families().keySet());
        assertEquals(net.ofatech.supernaturalbloodlines.core.raceform.Tint.NONE, parsed.families().get("badtint").family().tint());
        assertEquals(Set.of("a:b"), parsed.worn().keySet());
        assertTrue(LookAssets.parse("not json").families().isEmpty());
        assertFalse(parsed.families().get("good").family().held().isPresent());
    }

    @Test
    void aRaceOverrideBeatsTheFamilyCreatureAndInheritsTheRest() throws Exception {
        LookAssets.LookSpec orc = LookAssets.parse(looks()).families().get("orc");
        assertEquals("tensura:orc_lord", orc.of("tensura:orc_lord").creatures().get(0).toString());
        assertEquals("tensura:orc", orc.of("tensura:something").creatures().get(0).toString());
        assertTrue(orc.of("tensura:orc_lord").held().isPresent(), "the held spot comes from the family");
        assertTrue(orc.of("tensura:orc_lord").pieces().stream().anyMatch(p -> p.name().equals("tusks")), "so do the pieces");
    }

    @Test
    void anObjectEntryCarriesVariantTintScaleAndAList() {
        Looks parsed = LookAssets.parse("{\"wolf\":{\"creature\":\"tensura:direwolf\",\"pieces\":[\"wolf_eyes\"],\"races\":{\"x:red\":{\"variant\":{\"Variant\":1,\"Flag\":true},"
                + "\"tint\":\"#ff8a50\",\"scale\":1.5},\"x:golem\":{\"creature\":[\"mysticism:clay_golem\",\"minecraft:iron_golem\"]},\"x:model\":{\"model\":\"dragon\",\"hide\":[\"wing_l\"]},"
                + "\"x:plain\":{\"plain\":true,\"pieces\":[\"halo:#fff0a0\"]},\"x:short\":\"tensura:slime\"}}}");
        LookAssets.LookSpec wolf = parsed.families().get("wolf");
        RaceLook red = wolf.of("x:red");
        assertEquals(1, red.variant().getInt("Variant"));
        assertTrue(red.variant().getBoolean("Flag"));
        assertEquals(0xff8a50, red.tint());
        assertEquals(1.5f, red.scale());
        assertEquals("tensura:direwolf", red.creatures().get(0).toString());
        assertEquals(2, wolf.of("x:golem").creatures().size());
        RaceLook model = wolf.of("x:model");
        assertTrue(model.creatures().isEmpty());
        assertEquals("dragon", model.model().orElseThrow());
        assertEquals(Set.of("wing_l"), model.hide());
        RaceLook plain = wolf.of("x:plain");
        assertTrue(plain.plain() && plain.creatures().isEmpty());
        assertEquals("halo", plain.pieces().get(0).name());
        assertEquals(0xfff0a0, plain.pieces().get(0).tint());
        assertEquals("tensura:slime", wolf.of("x:short").creatures().get(0).toString());
        assertEquals(1.0f, wolf.of("x:unknown").scale());
    }

    @Test
    void theFirstCandidateThatExistsIsTheCreature() {
        RaceLook look = LookAssets.parse("{\"f\":{\"creature\":[\"a:one\",\"b:two\",\"minecraft:pig\"]}}").families().get("f").family();
        assertEquals("b:two", look.pick(id -> !id.toString().equals("a:one")).orElseThrow().toString());
        assertTrue(look.pick(id -> false).isEmpty());
    }

    /** The beard is an option only; existing Divine and Runeforged Dwarf looks must not grow one (owner rule: nobody's current look changes). */
    @Test
    void existingDwarfLooksDoNotGrowABeard() throws Exception {
        Looks parsed = LookAssets.parse(looks());
        for (String id : List.of("tensura:divine_dwarf", "tensurahorizons:runeforged_dwarf")) {
            List<String> names = parsed.worn().getOrDefault(ResourceLocation.parse(id), List.of())
                    .stream().map(LookAssets.PieceRef::name).toList();
            assertFalse(names.stream().anyMatch(n -> n.startsWith("dwarf_beard")),
                    id + " wears a beard: " + names);
        }
    }
}
