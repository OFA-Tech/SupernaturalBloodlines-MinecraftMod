package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.core.raceform.HandBones;
import net.ofatech.supernaturalbloodlines.core.raceform.HeldSpots;
import net.ofatech.supernaturalbloodlines.core.raceform.HeldSpots.Anchor;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.HeldSpot;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.Looks;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.RaceLook;
import org.junit.jupiter.api.Test;

/**
 * Where the held item of a race goes (docs/superpowers/specs/2026-12-07-held-item-spots.md): every drawn race has a spot, no item is bigger than 0.6 of the
 * creature, and a spot that sits on a head or a hand names a bone the creature has. The bones are those of the mods' jars
 * (src/test/resources/fixtures/race_creature_bones.json, made by tools/race_forms/held_report.py) and of our own bodies.
 */
class HeldSpotsTest {
    private static final Path ROOT = SourceTree.root();

    private static JsonObject fixture() throws Exception {
        return JsonParser.parseString(Files.readString(ROOT.resolve("src/test/resources/fixtures/race_creature_bones.json"), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static List<String> bones(JsonArray a) {
        List<String> out = new ArrayList<>();
        a.forEach(b -> out.add(b.getAsString()));
        return out;
    }

    /** What a race is drawn as: a creature id (the first candidate that has an entry in the fixture), a body of ours, or the player. */
    private record Drawn(String creature, String model) {
    }

    private static Drawn drawn(RaceLook look, JsonObject fx) {
        if (look.model().isPresent()) {
            return new Drawn(null, look.model().get());
        }
        for (var c : look.creatures()) {
            if (fx.getAsJsonObject("creatures").has(c.toString())) {
                return new Drawn(c.toString(), null);
            }
        }
        return new Drawn(null, null);
    }

    @Test
    void theHeadBoneIsFoundByNameAndArmourOrMiscBonesAreNone() {
        assertEquals("Head", HandBones.head(List.of("All", "Neck", "MiscHead", "Head", "HeadArmor")).orElseThrow());
        assertEquals("head", HandBones.head(List.of("body", "head")).orElseThrow());
        assertEquals("RotatingHead", HandBones.head(List.of("Body", "RotatingHead")).orElseThrow());
        assertEquals("jaw", HandBones.head(List.of("Body", "jaw", "tail")).orElseThrow());
        assertEquals("neck", HandBones.head(List.of("body", "neck", "wing_l")).orElseThrow(), "a body made of a neck and a body has the head on its neck");
        assertTrue(HandBones.head(List.of("hover")).isEmpty());
        assertTrue(HandBones.head(List.of("MiscHead", "headArmor", "head_goat", "LeftHeadFin")).isEmpty());
        assertTrue(HandBones.head(List.of()).isEmpty());
    }

    @Test
    void anItemIsNeverBiggerThanAShareOfTheCreature() {
        assertEquals(0.3f, HeldSpots.itemScale(1.0f, 0.5f), 1e-6f);
        assertEquals(0.2f, HeldSpots.itemScale(0.2f, 2.0f), 1e-6f);
        assertEquals(HeldSpots.MIN_SCALE, HeldSpots.itemScale(1.0f, 0.0f), 1e-6f, "a creature of no height still gets a visible item");
    }

    @Test
    void aSpotIsReadWithItsDefaultsAndABadAnchorIsSkipped() {
        Looks parsed = LookAssets.parse("{\"a\":{\"creature\":\"tensura:slime\",\"held\":{\"anchor\":\"head\",\"x\":0.1,\"y\":0.2,\"z\":0.3,\"yaw\":90,\"rot\":-10,\"scale\":0.4,\"grip\":0.35,\"off\":\"hide\"}},"
                + "\"b\":{\"creature\":\"tensura:slime\",\"held\":{\"z\":0.5}},\"c\":{\"creature\":\"tensura:slime\",\"held\":{\"anchor\":\"nose\"}}}");
        HeldSpot a = parsed.families().get("a").family().held().orElseThrow();
        assertEquals(new HeldSpot(Anchor.HEAD, 0.1f, 0.2f, 0.3f, 90f, -10f, 0.4f, 0.35f, true), a);
        HeldSpot b = parsed.families().get("b").family().held().orElseThrow();
        assertEquals(new HeldSpot(Anchor.BODY, 0f, 0f, 0.5f, 0f, 0f, 1f, 0f, false), b, "anchor body, no turn, a normal item, the off hand mirrored");
        assertFalse(parsed.families().containsKey("c"), "an unknown anchor drops the entry, not the file");
    }

    @Test
    void everyDrawnRaceHasASpotAndEveryDrawnFamilyStatesItsOwn() throws Exception {
        Looks looks = CosmeticsDataTest.looks();
        for (var f : looks.families().entrySet()) {
            assertTrue(f.getValue().family().held().isPresent(), f.getKey() + " has no held spot of its own");
        }
        int checked = 0;
        for (String race : CosmeticsDataTest.rows().keySet()) {
            var family = CosmeticsDataTest.table().resolve(race).orElseThrow().family();
            if (family.rendersItself() || family.unchanged()) {
                continue;
            }
            assertTrue(looks.families().get(family.id()).of(race).held().isPresent(), race + " has no held spot");
            checked++;
        }
        assertTrue(checked > 300, "only " + checked);
    }

    @Test
    void noItemIsBiggerThanSixTenthsOfTheHeightOfItsCreatureOrBodyAndASlimeCarriesASmallOne() throws Exception {
        JsonObject fx = fixture();
        Looks looks = CosmeticsDataTest.looks();
        for (var f : looks.families().entrySet()) {
            List<RaceLook> all = new ArrayList<>(List.of(f.getValue().family()));
            all.addAll(f.getValue().races().values());
            for (RaceLook look : all) {
                HeldSpot spot = look.held().orElseThrow();
                Drawn d = drawn(look, fx);
                if (d.creature == null && d.model == null || d.creature != null && fx.getAsJsonObject("creatures").getAsJsonObject(d.creature).get("kind").getAsString().equals("humanoid")) {
                    continue;
                }
                float height = d.model != null ? Models.height(d.model) : fx.getAsJsonObject("creatures").getAsJsonObject(d.creature).get("height").getAsFloat();
                float share = spot.anchor() == Anchor.BODY ? height * look.scale() : height;
                assertTrue(spot.scale() * HeldSpots.ITEM_BLOCKS <= HeldSpots.MAX_SHARE * share + 1e-4f,
                        f.getKey() + " " + (d.creature != null ? d.creature : d.model) + ": item " + spot.scale() + " in a creature " + share + " high");
                assertTrue(spot.scale() > 0f && spot.scale() <= 1.0f, f.getKey() + " scale " + spot.scale());
            }
        }
        HeldSpot slime = looks.families().get("slime").family().held().orElseThrow();
        assertTrue(slime.scale() <= 0.4f, "a slime holds a small item: " + slime.scale());
    }

    @Test
    void aSpotOnAHeadOrAHandNamesABoneTheCreatureHas() throws Exception {
        JsonObject fx = fixture();
        Looks looks = CosmeticsDataTest.looks();
        int heads = 0;
        int hands = 0;
        for (var f : looks.families().entrySet()) {
            List<Map.Entry<String, RaceLook>> all = new ArrayList<>();
            all.add(Map.entry(f.getKey(), f.getValue().family()));
            all.addAll(f.getValue().races().entrySet());
            for (var e : all) {
                RaceLook look = e.getValue();
                HeldSpot spot = look.held().orElseThrow();
                Drawn d = drawn(look, fx);
                List<String> bones = d.model != null ? Models.bones(d.model) : d.creature == null ? null : creatureBones(fx, d.creature);
                String where = e.getKey() + " (" + (d.model != null ? d.model : d.creature) + ")";
                if (spot.anchor() == Anchor.HEAD && bones != null) {
                    assertTrue(HandBones.head(bones).isPresent(), where + " carries in the mouth but has no head bone: " + bones);
                    heads++;
                }
                if (spot.anchor() == Anchor.HAND && d.creature != null) {
                    boolean humanoid = fx.getAsJsonObject("creatures").getAsJsonObject(d.creature).get("kind").getAsString().equals("humanoid");
                    assertTrue(humanoid || HandBones.pick(bones, false).isPresent() || HandBones.pick(bones, true).isPresent(), where + " holds in the hand but has none");
                    hands++;
                }
            }
        }
        assertTrue(heads > 10 && hands > 5, "heads " + heads + " hands " + hands);
    }

    private static List<String> creatureBones(JsonObject fx, String creature) {
        JsonObject c = fx.getAsJsonObject("creatures").getAsJsonObject(creature);
        return c.has("bones") ? bones(c.getAsJsonArray("bones")) : List.of();
    }

    @Test
    void everyCreatureOfTheFixtureIsStillNamedByALook() throws Exception {
        java.util.Set<String> named = new java.util.HashSet<>();
        for (var f : CosmeticsDataTest.looks().families().values()) {
            List<RaceLook> all = new ArrayList<>(List.of(f.family()));
            all.addAll(f.races().values());
            all.forEach(look -> look.creatures().forEach(c -> named.add(c.toString())));
        }
        java.util.Set<String> orphans = new java.util.TreeSet<>(fixture().getAsJsonObject("creatures").keySet());
        orphans.removeAll(named);
        assertTrue(orphans.isEmpty(), "creatures in the fixture that no look names any more (a body of ours replaced them): " + orphans);
    }

    @Test
    void theOffHandIsHiddenWhereTheItemIsCarriedInAMouthOrAFloatingBlob() throws Exception {
        Looks looks = CosmeticsDataTest.looks();
        for (String family : List.of("slime", "wolf", "spider", "ant", "wasp", "centipede", "dragon", "phoenix", "chimera", "insect_other", "beholder")) {
            assertTrue(looks.families().get(family).family().held().orElseThrow().hideOff(), family + " carries one item and has no second hand");
        }
        for (String family : List.of("goblin", "lizardman", "orc", "daemon", "undead", "golem", "warden")) {
            assertFalse(looks.families().get(family).family().held().orElseThrow().hideOff(), family + " has two hands");
        }
    }

    @Test
    void theClassesOfTheReportAreTheOnesTheRulesGive() throws Exception {
        JsonObject fx = fixture();
        Looks looks = CosmeticsDataTest.looks();
        int a = 0;
        int b = 0;
        int c = 0;
        for (String race : CosmeticsDataTest.rows().keySet()) {
            var family = CosmeticsDataTest.table().resolve(race).orElseThrow().family();
            if (family.rendersItself() || family.unchanged() || !looks.families().containsKey(family.id())) {
                a++;
                continue;
            }
            RaceLook look = looks.families().get(family.id()).of(race);
            Drawn d = drawn(look, fx);
            if (d.model != null) {
                c++;
            } else if (d.creature == null) {
                a++;
            } else {
                JsonObject info = fx.getAsJsonObject("creatures").getAsJsonObject(d.creature);
                String kind = info.get("kind").getAsString();
                if (kind.equals("humanoid")) {
                    a++;
                } else if (kind.equals("geo") && (HandBones.pick(creatureBones(fx, d.creature), false).isPresent() || HandBones.pick(creatureBones(fx, d.creature), true).isPresent())) {
                    b++;
                } else {
                    c++;
                }
            }
        }
        JsonObject counts = fx.getAsJsonObject("counts");
        assertEquals(counts.get("a").getAsInt(), a, "the python report and the java rules disagree on (a)");
        assertEquals(counts.get("b").getAsInt(), b, "(b)");
        assertEquals(counts.get("c").getAsInt(), c, "(c)");
        assertEquals(462, a + b + c);
    }

    /** The bodies of ours: their bone names and height in blocks, from the geometry files. */
    private static final class Models {
        static Optional<net.ofatech.supernaturalbloodlines.core.raceform.Geometry> geo(String name) {
            try {
                return Optional.of(net.ofatech.supernaturalbloodlines.core.raceform.Geometry.parse(Files.readString(
                        ROOT.resolve("src/main/resources/assets/supernaturalbloodlines/race_forms/geo/models/" + name + ".json"), StandardCharsets.UTF_8)));
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }

        static List<String> bones(String name) {
            return geo(name).orElseThrow().boneNames();
        }

        static float height(String name) {
            return geo(name).orElseThrow().heightBlocks();
        }
    }
}
