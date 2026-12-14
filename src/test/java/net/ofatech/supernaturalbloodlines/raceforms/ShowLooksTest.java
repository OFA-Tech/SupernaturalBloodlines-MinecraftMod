package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.appearance.*;
import net.ofatech.supernaturalbloodlines.core.raceform.*;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.GeometryModels;
import org.junit.jupiter.api.Test;

class ShowLooksTest {
    private static final List<String> APEX = List.of("alpha_primeval", "ancestral_witch", "elder_vampire", "eternal_hunter", "moonblood_hybrid", "primordial_hybrid",
            "primordial_vampire", "tribrid_ascendant", "void_siphon");

    /** The apex family keeps the player's body in one form (human: unchanged), so its looks are HUMAN defaults: TRUE ones would never be drawn. */
    @Test
    void everyApexRaceStartsFromItsOwnHumanFormLookWithAShapeBeyondTheFace() {
        java.util.Set<List<String>> seen = new java.util.HashSet<>();
        for (String id : APEX) {
            String race = "supernaturalbloodlines:" + id;
            List<String> set = ShowLooks.defaults(race, Form.HUMAN);
            assertFalse(set.isEmpty(), race);
            assertEquals(List.of(), ShowLooks.defaults(race, Form.TRUE), race);
            assertTrue(ShowLooks.pieces(race).containsAll(set), race + " offers its own defaults");
            assertTrue(set.stream().anyMatch(p -> !PieceNames.FACE.contains(p)), race + " has more than face marks");
            assertTrue(seen.add(set), race + " shares its look with another apex race");
            var line = SlotOffer.treePieces(List.of(race + "|apex"), (r, f) -> List.of(), List.of());
            for (String p : set) {
                Slot slot = SlotCatalog.slotOf(p).orElseThrow();
                assertTrue(SlotOffer.variants(slot, line, List.of()).size() >= 3, race + " offers a choice of three in " + slot);
            }
        }
        assertEquals(0x6b4a2e, ShowLooks.tints("supernaturalbloodlines:alpha_primeval").get("beast_ears"), "the alpha's ears are its own brown");
        assertTrue(ShowLooks.pieces("supernaturalbloodlines:elder_vampire").stream().noneMatch(p -> SlotCatalog.slotOf(p).filter(Slot.WINGS::equals).isPresent()),
                "TVD vampires have no wings");
        ShowData.get().races().forEach((race, r) -> r.tints().keySet().forEach(piece ->
                assertTrue(ShowData.get().show(r.show()).contains(piece), race + " colours " + piece + ", which its show does not offer")));
        assertTrue(ShowLooks.tints("tensura:elf").isEmpty(), "a race that gives no colours has none");
    }

    /** A show may name a slot its own way: the elder vampire's Claws slot holds its rings, so it reads "Hands"; everyone else keeps "Claws". */
    @Test
    void aShowCanNameASlotItsOwnWay() {
        assertEquals("hands", ShowLooks.slotLabel("supernaturalbloodlines:elder_vampire", Slot.CLAWS));
        assertEquals("eyes", ShowLooks.slotLabel("supernaturalbloodlines:elder_vampire", Slot.EYES));
        for (String race : List.of("tensura:harpy", "tensura:arch_daemon", "supernaturalbloodlines:primordial_hybrid", "", "nobody:unknown")) {
            assertEquals("claws", ShowLooks.slotLabel(race, Slot.CLAWS), race);
        }
        String lang;
        try (var in = ShowLooksTest.class.getResourceAsStream("/assets/supernaturalbloodlines/lang/en_us.json")) {
            lang = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        ShowData.get().shows().keySet().forEach(show -> ShowData.get().labels(show).values().forEach(l ->
                assertTrue(lang.contains("\"supernaturalbloodlines.studio.gallery.slot." + l + "\""), show + " names a slot " + l + " that has no lang name")));
        String bad = "{\"dragons\":[],\"drake\":{},\"bodies\":{},\"pieces\":{},\"shows\":{},\"races\":{},\"labels\":{\"nobody\":{\"CLAWS\":\"hands\"}}}";
        assertThrows(IllegalArgumentException.class, () -> ShowData.parse(bad), "labels for a show that does not exist are refused");
    }

    /** The hunter's stake bandolier is starred and first in its slot, never a default; the slot reads "Gear" for the hunter. */
    @Test
    void theHuntersStakeBandolierIsAStarredOptionNotADefault() {
        String hunter = "supernaturalbloodlines:eternal_hunter";
        assertTrue(ShowLooks.starred("stake_bandolier"));
        assertFalse(ShowLooks.defaults(hunter, Form.HUMAN).contains("stake_bandolier"));
        var line = SlotOffer.treePieces(List.of(hunter + "|apex"), (r, f) -> List.of(), List.of());
        var tiles = ShowLooks.starredFirst(SlotLooks.tiles(List.of(), SlotOffer.variants(Slot.AURA, line, List.of())));
        assertEquals(List.of("stake_bandolier", "stake_belt", "stake_holster", ""), tiles.stream().map(SlotLooks.Tile::piece).toList());
        assertEquals("gear", ShowLooks.slotLabel(hunter, Slot.AURA));
        String bad = "{\"dragons\":[],\"drake\":{},\"bodies\":{},\"pieces\":{\"x\":{\"slot\":\"AURA\",\"starred\":true}},\"shows\":{\"s\":[\"x\"]},"
                + "\"races\":{\"r\":{\"show\":\"s\",\"defaults\":{\"HUMAN\":{\"set\":[\"x\"]}}}}}";
        assertThrows(IllegalArgumentException.class, () -> ShowData.parse(bad), "a starred piece is never a default");
    }

    @Test
    void mergedOniShareAllShapesButDefaultToASingleHorn() {
        for (String race : List.of("tensura:wicked_oni", "tensura_kumodesu:wrath_oni")) {
            var line = SlotOffer.treePieces(List.of(race + "|ogre"), (id, family) -> List.of(), List.of());
            assertTrue(line.containsAll(ShowLooks.show("ogre", Slot.HORNS)));
            assertFalse(SlotOffer.open(Slot.WINGS, line, List.of()));
            assertTrue(ShowLooks.defaults(race, race.startsWith("tensura:") ? Form.HUMAN : Form.TRUE).contains("oni_single"));
        }
    }
    @Test
    void onlyResetFormGetsNewChoices() {
        var old = LookChoices.EMPTY.with(Form.TRUE, Slot.HORNS, ShowLooks.choice("horn_single"));
        var next = ShowLooks.reset(old, "tensurahorizons:storm_dragon", Form.HUMAN);
        assertEquals(old.of(Form.TRUE), next.of(Form.TRUE));
        // #1925: Veldora's gold iris is the Natural tile in gold
        assertEquals(List.of(net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.NATURAL), SlotOffer.chosenIn(next.of(Form.HUMAN), Slot.EYES));
        assertEquals(net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice.custom(0xE6B422), next.of(Form.HUMAN).of(Slot.EYES).tint());
        assertEquals(List.of(), SlotOffer.chosenIn(next.of(Form.HUMAN), Slot.MARKS), "owner ruling: Veldora's zigzags are a starred option, not a race default");
        assertTrue(ShowLooks.show("true_dragon").contains("storm_lines"), "still offered");
        assertEquals(List.of("storm_drake"), SlotOffer.chosenIn(ShowLooks.reset(old, "tensura:divine_dragon", Form.TRUE).of(Form.TRUE), Slot.BODY), "the owner counts Divine Dragon as a True Dragon");
    }

    @Test
    void oneOfEachSilhouetteAndTwoWings() {
        Geometry body = GeometryModels.load("models", "storm_drake");
        assertTrue(body.boneNames().size() <= 30);
        for (Slot slot : List.of(Slot.HORNS, Slot.WINGS, Slot.SPINES, Slot.TAIL)) {
            var group = ShowLooks.DRAKE.get(slot);
            assertTrue(group.size() >= 3);
            for (String piece : group) {
                var choices = FormChoices.EMPTY.with(slot, ShowLooks.choice(piece));
                var visible = body.boneNames().stream().filter(b -> ShowLooks.visible(b, choices)).filter(b -> group.stream().anyMatch(b::startsWith)).toList();
                assertEquals(slot == Slot.WINGS ? 2 : piece.equals("drake_tall") ? 3 : 1, visible.size(), piece + " " + visible);
                assertTrue(visible.stream().allMatch(b -> b.startsWith(piece)));
            }
        }
        assertTrue(BoneMotion.of("strike", new BoneMotion.Inputs(0, 0, 0, 0, 0, true), .5f).rx() > .5f);
    }

    /** Owner 2026-12-13: the drake attacks with the claw of the swinging hand; its neck and head hold still (a wolf's neck still lunges, above). */
    @Test
    void theDrakeSlashesWithTheSwingingClawAndItsHeadHoldsStill() {
        var in = new BoneMotion.Inputs(0, 0, 0, 10, -5, true);
        for (String bone : List.of("strike", "head")) {
            assertEquals(BoneMotion.drake(bone, in, 0f, true), BoneMotion.drake(bone, in, .5f, true), bone + " moves on the swing");
        }
        // the main hand (leg_fl holds the main-hand item) swings forward, the other forelimb only walks
        var main = BoneMotion.drake("leg_fl", in, .5f, true);
        assertTrue(main.rx() < -1f && main.ry() != 0f, "the main-hand claw does not slash: " + main);
        assertEquals(BoneMotion.drake("leg_fr", in, 0f, true), BoneMotion.drake("leg_fr", in, .5f, true), "the off hand moves on a main-hand swing");
        // an off-hand swing is the other claw's, mirrored
        var off = BoneMotion.drake("leg_fr", in, .5f, false);
        assertEquals(main.rx(), off.rx(), 1e-6f);
        assertEquals(-main.ry(), off.ry(), 1e-6f);
        assertEquals(BoneMotion.drake("leg_fl", in, 0f, false), BoneMotion.drake("leg_fl", in, .5f, false));
        // the walk and the guard are as before: the hind legs walk, and the drake has no arm_ bones, so a block still braces it as a whole
        assertEquals(BoneMotion.of("leg_bl", new BoneMotion.Inputs(1, 1, 0, 0, 0, true)), BoneMotion.drake("leg_bl", new BoneMotion.Inputs(1, 1, 0, 0, 0, true), .5f, true));
        Geometry body = GeometryModels.load("models", "storm_drake");
        assertTrue(body.boneNames().stream().noneMatch(b -> b.startsWith("arm_")), "the drake would raise an arm instead of bracing on a block");
    }

    /** Owner ruling 2026-12-12: what you see is what you hit. The drake's true-form box is its drawn wingspan, the top of its great wings and the height of its eyes. */
    @Test
    void theDrakesBoxIsWhatIsDrawn() {
        Geometry body = GeometryModels.load("models", "storm_drake");
        var dims = ShowLooks.DRAKE_DIMS;
        float margin = 0.1f;
        FormChoices reference = ShowLooks.reset(LookChoices.EMPTY, "tensura:divine_dragon", Form.TRUE).of(Form.TRUE);
        float[] b = bounds(body, n -> ShowLooks.visible(n, reference), n -> true);
        assertEquals(dims.width(), (b[1] - b[0]) / 16f, margin, "the wingspan");
        assertEquals(dims.height(), (24f - b[2]) / 16f, margin, "the top of the great wings");
        float[] eyes = bounds(body, n -> ShowLooks.visible(n, reference), ShowLooks.EYES_BONE::equals);
        // owner 2026-12-13: the head is held level at about shoulder height (the top of the torso), not hung low beside the chest
        float[] torso = bounds(body, n -> ShowLooks.visible(n, reference), "torso"::equals);
        float[] head = bounds(body, n -> ShowLooks.visible(n, reference), "head"::equals);
        assertTrue((24f - (head[2] + head[3]) / 2f) >= (24f - torso[2]) - 2f, "the head hangs below the shoulders");
        // the torso's top is the tips of the shoulder spike tufts, a quarter block over the shoulders themselves
        assertTrue(dims.eye() >= (24f - torso[2]) / 16f - 0.25f, "the eyes are under the shoulders");
        assertEquals(dims.eye(), (24f - (eyes[2] + eyes[3]) / 2f) / 16f, margin, "the eyes");
        float[] core = bounds(body, n -> ShowLooks.visible(n, reference), n -> n.equals("torso") || n.startsWith("leg_"));
        assertTrue(core[5] - core[4] <= dims.width() * 16f && core[1] - core[0] <= dims.width() * 16f, "the body and legs stand inside the box (the neck, head and tail reach past it)");
        for (String wing : ShowLooks.DRAKE.get(Slot.WINGS)) {
            var choices = reference.with(Slot.WINGS, ShowLooks.choice(wing));
            float[] w = bounds(body, n -> ShowLooks.visible(n, choices), n -> true);
            assertTrue((w[1] - w[0]) / 16f <= dims.width() + margin && (24f - w[2]) / 16f <= dims.height() + margin, wing + " is drawn outside the box");
        }
        assertTrue(dims.height() > 2.5f && dims.height() < 2.7f, "the reference proportions: about 2.6 blocks");
    }

    @Test
    void theArmourHeadSpikesAndVeinsAreTheirOwnChannelsAndTheVeinsGlow() {
        int armour = 0xff202a41, head = 0xff212b43, speck = 0xff6aaad5, spike = 0xffffffff, vein = 0xffc8e9fb;
        // Storm blue: black armour and head, blue speckle, white spikes
        assertEquals(0xff222c44, ShowLooks.paint(armour, 0x3a58b8, 0x9cb2e6, 0x4a6fdc, "ember_full", "veldora_blue"));
        assertEquals(0xff222c44, ShowLooks.paint(head, 0x3a58b8, 0x9cb2e6, 0x4a6fdc, "ember_full", "veldora_blue"));
        assertEquals(spike, ShowLooks.paint(spike, 0x3a58b8, 0x9cb2e6, 0x4a6fdc, "ember_full", "veldora_blue"));
        assertEquals(ShowLooks.paint(0xff67a9d6, -1, -1, 0x4a6fdc), ShowLooks.paint(speck, 0x3a58b8, 0x9cb2e6, 0x4a6fdc, "ember_full", "veldora_blue"));
        // Black steel and teal: the armour and head are scales, so a scale colour recolours them; black steel's spikes are dark
        assertEquals(ShowLooks.paint(0xff293955, 0x2c797f, -1, -1), ShowLooks.paint(armour, 0x2c797f, -1, -1, "ember_full", "teal_true"));
        assertEquals(ShowLooks.paint(0xff293955, 0x123456, -1, -1), ShowLooks.paint(head, 0x123456, -1, -1, "ember_full", "midnight"));
        assertEquals(0xff364665, ShowLooks.paint(spike, -1, -1, -1, "ember_full", "midnight"));
        assertEquals(spike, ShowLooks.paint(spike, -1, -1, -1, "ember_full", "teal_true"));
        // the veins: the membrane's light shade in the base layer, and only they are lit in the glow layer, in the membrane colour
        assertEquals(ShowLooks.paint(0xff67a9d6, -1, -1, 0x33a5b2), ShowLooks.paint(vein, -1, -1, 0x33a5b2, "ember_full", "teal_true"));
        assertEquals(0, ShowLooks.veinGlow(0xff467bb2, 0x4a6fdc), "the membrane itself does not glow");
        assertEquals(0, ShowLooks.veinGlow(0x00c8e9fb, 0x4a6fdc), "a see-through pixel does not glow");
        int glow = ShowLooks.veinGlow(vein, 0x33a5b2);
        assertTrue(glow != 0 && (glow & 0xff) > (glow >> 16 & 0xff), "a teal membrane glows teal: " + Integer.toHexString(glow));
    }

    /** {minX, maxX, minY, maxY, minZ, maxZ} of the drawn cubes of the counted bones in model units (y down, the feet at 24), through every bone's pivot and rotation as ModelPart draws them. */
    private static float[] bounds(Geometry g, java.util.function.Predicate<String> visible, java.util.function.Predicate<String> counted) {
        float[] out = {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};
        for (Geometry.Mount m : g.mounts()) {
            for (Geometry.Bone bone : m.bones()) {
                walk(bone, new float[] {1, 0, 0, 0, 1, 0, 0, 0, 1}, new float[3], visible, counted, out);
            }
        }
        return out;
    }

    private static void walk(Geometry.Bone bone, float[] m, float[] t, java.util.function.Predicate<String> visible, java.util.function.Predicate<String> counted, float[] out) {
        if (!visible.test(bone.name())) {
            return;
        }
        float[] at = apply(m, t, bone.pivot().x(), bone.pivot().y(), bone.pivot().z());
        // ModelPart: rotationZYX(z, y, x), so the matrix is M * Rz * Ry * Rx
        float[] r = times(times(times(m, rot(2, bone.rotation().z())), rot(1, bone.rotation().y())), rot(0, bone.rotation().x()));
        for (Geometry.Cube c : counted.test(bone.name()) ? bone.cubes() : List.<Geometry.Cube>of()) {
            for (int k = 0; k < 8; k++) {
                float[] p = apply(r, at, c.origin().x() + ((k & 1) == 0 ? 0 : c.size().x()), c.origin().y() + ((k & 2) == 0 ? 0 : c.size().y()), c.origin().z() + ((k & 4) == 0 ? 0 : c.size().z()));
                for (int i = 0; i < 3; i++) {
                    out[2 * i] = Math.min(out[2 * i], p[i]);
                    out[2 * i + 1] = Math.max(out[2 * i + 1], p[i]);
                }
            }
        }
        for (Geometry.Bone kid : bone.children()) {
            walk(kid, r, at, visible, counted, out);
        }
    }

    private static float[] apply(float[] m, float[] t, float x, float y, float z) {
        return new float[] {t[0] + m[0] * x + m[1] * y + m[2] * z, t[1] + m[3] * x + m[4] * y + m[5] * z, t[2] + m[6] * x + m[7] * y + m[8] * z};
    }

    private static float[] rot(int axis, float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        return switch (axis) {
            case 0 -> new float[] {1, 0, 0, 0, c, -s, 0, s, c};
            case 1 -> new float[] {c, 0, s, 0, 1, 0, -s, 0, c};
            default -> new float[] {c, -s, 0, s, c, 0, 0, 0, 1};
        };
    }

    private static float[] times(float[] a, float[] b) {
        float[] o = new float[9];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                o[3 * i + j] = a[3 * i] * b[j] + a[3 * i + 1] * b[3 + j] + a[3 * i + 2] * b[6 + j];
            }
        }
        return o;
    }

    /** The tree the server reads for a Lizardman with the race merge on: Dragonoid is merged into the Dragonewt and True Dragonoid is added as its evolution. */
    private static final List<String> MERGED_LIZARDMAN_TREE = List.of("tensura:lizardman|lizardman", "tensura:dragonewt|evolved", "tensura:true_dragonewt|evolved", "mysticism:true_dragonoid|dragonkin");
    private static final List<String> UNMERGED_LIZARDMAN_TREE = List.of("tensura:lizardman|lizardman", "tensura:dragonewt|evolved", "tensura:true_dragonewt|evolved");

    @Test
    void milimsPiecesComeFromTheDragonoidRacesAndReachTheLizardmanLineOnlyThroughTheMerge() {
        for (String race : List.of("mysticism:dragonoid", "mysticism:true_dragonoid")) {
            assertEquals(ShowLooks.show("milim"), ShowLooks.pieces(race), race);
        }
        assertEquals(ShowLooks.show("gabiru"), ShowLooks.pieces("tensura:dragonewt"), "the Dragonewt has Gabiru's pieces, none of Milim's");
        var merged = SlotOffer.treePieces(MERGED_LIZARDMAN_TREE, (id, family) -> List.of(), List.of());
        assertTrue(merged.containsAll(ShowLooks.show("milim")), "the merge puts True Dragonoid in a Lizardman's tree");
        assertTrue(SlotOffer.variants(Slot.HORNS, merged, List.of()).containsAll(List.of("milim_horn_facet", "milim_horn_spire", "milim_horn_blade", "milim_horn_pale", "gabiru_horns", "gabiru_horns_long", "gabiru_horns_curved")));
        assertTrue(SlotOffer.variants(Slot.WINGS, merged, List.of()).containsAll(List.of("milim_wing_violet_bat", "milim_wing_violet_arch", "milim_wing_violet_fold", "milim_wing_dusk", "gabiru_wings", "gabiru_wings_small", "gabiru_wings_swept")));
        assertTrue(SlotOffer.variants(Slot.EYES, merged, List.of()).containsAll(List.of("milim_eyes_slit", "milim_eyes_blue", "milim_eyes_pale")));
        var unmerged = SlotOffer.treePieces(UNMERGED_LIZARDMAN_TREE, (id, family) -> List.of(), List.of());
        assertTrue(unmerged.stream().noneMatch(ShowLooks.show("milim")::contains), "with the race merge off, or Mysticism absent, Gabiru's line is not offered Milim's pieces");
        assertEquals(List.of("milim_horn_facet", "milim_wing_violet_bat", "milim_eyes_slit", "milim_hide"), ShowLooks.defaults("mysticism:true_dragonoid", Form.TRUE));
        assertEquals(List.of("milim_eyes_blue"), ShowLooks.defaults("mysticism:dragonoid", Form.HUMAN), "the concealed form is blue eyes only");
        assertEquals(List.of("dnewt_draconic", "souka_horns", "souka_wings", "souka_eyes"), ShowLooks.defaults("tensura:dragonewt", Form.HUMAN));
        assertEquals(0x553a80, SlotCatalog.palette("dnewt_scales").getFirst());
        assertEquals(0xff3fae4c, FaceMask.paint("souka_eyes", FaceMap.STEVE, false)[12 * 64 + 10]);
        assertEquals(List.of(), ShowLooks.defaults("tensura:lizardman", Form.TRUE), "nobody else's look changes");
    }

    @Test
    void theDrakeIsOfferedToAnyRaceWhoseTreeReachesATrueDragon() {
        assertTrue(ShowLooks.dragonTree("tensurahorizons:storm_dragon", List.of()));
        var lower = SlotOffer.treePieces(List.of("tensurahorizons:elder_dragon|dragon", "tensurahorizons:storm_dragon|dragon"), (id, family) -> List.of(), List.of());
        assertTrue(lower.contains("storm_drake"));
        assertTrue(ShowLooks.dragonTree("tensurahorizons:elder_dragon", lower), "a lesser race with a true dragon ahead of it");
        assertFalse(ShowLooks.dragonTree("tensura:lizardman", SlotOffer.treePieces(UNMERGED_LIZARDMAN_TREE, (id, family) -> List.of(), List.of())));
        assertTrue(ShowLooks.dragonTree("tensura:divine_dragon", List.of()), "the owner ruled Divine Dragon a True Dragon");
        var divineLine = SlotOffer.treePieces(List.of("tensura:dragon|dragon", "tensura:divine_dragon|dragon"), (id, family) -> List.of(), List.of());
        assertTrue(ShowLooks.dragonTree("tensura:dragon", divineLine), "a tree that reaches Divine Dragon is offered the drake");
        var lizardTree = List.of("tensura:lizardman|lizardman", "tensura:divine_dragon|dragon");
        assertTrue(ShowLooks.bodyReached("dragon", "tensura:divine_dragon", lizardTree, "storm_drake"));
        assertFalse(ShowLooks.bodyReached("lizardman", "tensura:lizardman", lizardTree, "storm_drake"), "only the dragon family is drawn as the drake, so only it may save one");
    }

    @Test
    void theDrakeIsDrawnOnlyForTheDragonFamily() {
        assertTrue(ShowLooks.drakeFamily("dragon"));
        for (String other : List.of("ogre", "slime", "lizardman", "dragonkin", "")) {
            assertFalse(ShowLooks.drakeFamily(other), other + " keeps its own look even with a drake choice saved");
        }
    }

    @Test
    void theDragonEyeStylesAreOnlyTheOnesThatLookDifferent() {
        var styles = ShowLooks.DRAKE.get(Slot.EYES);
        assertEquals(List.of("ember_full", "ember_slit", "ember_iris_dark", "ember_white_iris", "ember_white"), styles);
        Geometry body = GeometryModels.load("models", "storm_drake");
        assertTrue(body.boneNames().contains(ShowLooks.EYES_BONE) && body.boneNames().stream().noneMatch(b -> b.startsWith("ember_")), "one eye bone, its style is paint");
        assertTrue(body.boneNames().contains("held"), "the sword is held in the right forelimb's claw");
    }

    @Test
    void veldorasMarksAreTwoThinZigzagsUnderEachEyeAndStayOffTheMouth() {
        int[] lines = FaceMask.paint("storm_lines", FaceMap.STEVE, false);
        int[] short1 = FaceMask.paint("storm_short", FaceMap.STEVE, false);
        int[] wide = FaceMask.paint("storm_wide", FaceMap.STEVE, false);
        java.util.function.Function<int[], java.util.Set<String>> lit = m -> {
            var out = new java.util.TreeSet<String>();
            for (int y = 8; y < 16; y++) {
                for (int x = 8; x < 16; x++) {
                    if (m[y * 64 + x] != 0) {
                        out.add((x - 8) + "," + (y - 8));
                    }
                }
            }
            return out;
        };
        assertEquals(java.util.Set.of("0,5", "2,5", "5,5", "7,5", "1,6", "6,6"), lit.apply(lines), "two lines a pixel apart under each eye, stepping in on the second row, off the mouth's columns");
        assertEquals(java.util.Set.of("2,5", "5,5", "1,6", "6,6"), lit.apply(short1), "one line each, two rows");
        assertEquals(java.util.Set.of("0,5", "2,5", "5,5", "7,5", "1,6", "6,6", "0,7", "7,7"), lit.apply(wide), "the outer line goes on down to the chin, the inner one stops at the mouth row: no checker");
        assertTrue(lit.apply(wide).containsAll(lit.apply(lines)) && lit.apply(wide).size() > lit.apply(lines).size(), "wide runs on down to the chin");
        for (int[] m : List.of(lines, short1, wide)) {
            for (int x = 3; x <= 4; x++) {
                assertEquals(0, m[(8 + 6) * 64 + 8 + x], "the mouth's pixels stay clear");
            }
            for (int x = 0; x < 8; x++) {
                assertEquals(0, m[(8 + 4) * 64 + 8 + x], "nothing on the eyes' own row");
            }
        }
    }

    @Test
    void milimsSlitPupilShowsOnAOnePixelIrisSkinToo() {
        int row = (8 + 4) * 64;
        int[] steve = FaceMask.paint("milim_eyes_slit", FaceMap.STEVE, false);
        assertEquals(0xffa6d4f8, steve[row + 9], "the sclera pixel is pale blue");
        assertEquals(0xff1c2a44, steve[row + 10], "the iris pixel is the dark slit");
        var filled = FaceMap.STEVE.fitted(net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.AUTO.with(net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.IRIS_WIDTH, 2));
        int[] wide = FaceMask.paint("milim_eyes_slit", filled, false);
        assertEquals(0xff1c2a44, wide[row + 10], "an iris that fills the eye keeps the slit in the inner pixel");
        assertEquals(0xffa6d4f8, wide[row + 9]);
    }
    @Test
    void milimsTailIsOptionalAndResetKeepsAnythingChosenInTheOtherForm() {
        var old = LookChoices.EMPTY.with(Form.HUMAN, Slot.HORNS, ShowLooks.choice("horns_small"));
        var next = ShowLooks.reset(old, "mysticism:dragonoid", Form.TRUE);
        assertEquals(old.of(Form.HUMAN), next.of(Form.HUMAN));
        assertEquals(List.of("milim_wing_violet_bat"), SlotOffer.chosenIn(next.of(Form.TRUE), Slot.WINGS));
        assertEquals(java.util.Optional.of(List.of()), next.of(Form.TRUE).of(Slot.TAIL).pieces());
        assertEquals(List.of(), SlotOffer.chosenIn(next.of(Form.TRUE), Slot.SKIN));
        // #1925: Milim's blue eyes are the Natural tile in her blue on a white sclera
        var eyes = ShowLooks.reset(old, "mysticism:dragonoid", Form.HUMAN).of(Form.HUMAN).of(Slot.EYES);
        assertEquals(java.util.Optional.of(List.of(net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.NATURAL)), eyes.pieces());
        assertEquals(net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice.custom(0x3c78d8), eyes.tint());
        assertEquals(net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice.custom(0xf7f4f0), eyes.sclera());
    }

    @Test
    void milimsEyesAndTheOgreEyesFollowTheirConfirmedColours() {
        int row = (8 + 4) * 64;
        int[] blue = FaceMask.paint("milim_eyes_blue", FaceMap.STEVE, false);
        assertEquals(0xff3c78d8, blue[row + 10]);
        assertEquals(0xfff7f4f0, blue[row + 9], "white sclera");
        assertEquals(0xffcfe9ff, FaceMask.paint("milim_eyes_pale", FaceMap.STEVE, false)[row + 10], "pale eyes");
        for (String piece : List.of("violet_eyes", "rose_eyes", "crimson_eyes")) {
            assertEquals(0xfff7f0ed, FaceMask.paint(piece, FaceMap.STEVE, false)[row + 9], piece + " has a white sclera: only the iris is coloured");
        }
        assertEquals(0xffa36bde, FaceMask.paint("violet_eyes", FaceMap.STEVE, false)[row + 10]);
    }

    @Test
    void independentChannelsAndUnpaintedIvory() {
        assertEquals(0xff123456, ShowLooks.paint(0xff19243b, 0x123456, 0, 0));
        assertEquals(0xff987654, ShowLooks.paint(0xff86a8c7, 0, 0x987654, 0));
        assertEquals(0xff000001, ShowLooks.paint(0xff467bb2, 0, 0, 1));
        assertEquals(0xffeaddbd, ShowLooks.paint(0xffeaddbd, 0, 0, 0));
    }

    @Test
    void veldorasReferenceArtSpotsTallSpinesGreatWingsAndAWhiteHotEye() {
        // the eye cubes are markers: the style paints them; white-hot is white at its lit pixel
        assertEquals(0xffff641e, ShowLooks.paint(0xfffe01a1, -1, -1, -1, "ember_full", false));
        assertEquals(0xff364665, ShowLooks.paint(0xfffe01a1, -1, -1, -1, "ember_slit", false), "the slit is the dark inner cube");
        assertEquals(0xffffffff, ShowLooks.paint(0xfffe11b1, -1, -1, -1, "ember_white", false));
        // the spots stay pale, or are painted as the scales (and then take the scale colour)
        assertEquals(0xffdfe7f1, ShowLooks.paint(0xffdfe7f1, 0x2c797f, -1, -1, "ember_full", true));
        assertEquals(0xff293955, ShowLooks.paint(0xffdfe7f1, -1, -1, -1, "ember_full", false));
        assertEquals(ShowLooks.paint(0xff19243b, 0x2c797f, -1, -1), ShowLooks.paint(0xffb4c3d6, 0x2c797f, -1, -1, "ember_full", false));
        // the reference look is the default for a new dragon or a Reset only; an unset choice stays plain scales, the old spines and wings
        for (String race : List.of("tensurahorizons:storm_dragon", "tensura:divine_dragon")) {
            assertTrue(ShowLooks.defaults(race, Form.TRUE).containsAll(List.of("veldora_blue", "drake_tall", "wing_great", "ember_full")), race);
        }
        assertEquals("midnight", ShowLooks.part(FormChoices.EMPTY, Slot.SCALES));
        assertFalse(ShowLooks.spots(FormChoices.EMPTY));
        assertEquals("wing_bat", ShowLooks.part(FormChoices.EMPTY, Slot.WINGS));
        assertEquals("drake_jagged", ShowLooks.part(FormChoices.EMPTY, Slot.SPINES));
        // owner decision: the reference look (Storm blue) is the first swatch of each colour row and the default; the teal true dragon is the second, a preset
        assertEquals(List.of(0x3a58b8, 0x2c797f), SlotCatalog.palette("spot_rows").subList(0, 2));
        assertEquals(List.of(0x9cb2e6, 0xddb39a), SlotCatalog.palette("ice_plate").subList(0, 2));
        assertEquals(List.of(0x4a6fdc, 0x33a5b2), SlotCatalog.palette("blue_sail").subList(0, 2));
        var blue = FormChoices.EMPTY.with(Slot.SCALES, ShowLooks.choice("veldora_blue").cleaned(Slot.SCALES));
        assertEquals(List.of(0x3a58b8, 0x9cb2e6, 0x4a6fdc), List.of(ShowLooks.drakeTint(blue, Slot.SCALES), ShowLooks.drakeTint(blue, Slot.UNDERSIDE), ShowLooks.drakeTint(blue, Slot.MEMBRANE)));
        assertTrue(ShowLooks.spots(blue), "the reference look has the spot rows");
        assertEquals(-1, ShowLooks.drakeTint(FormChoices.EMPTY, Slot.SCALES), "the canon black steel is the unpainted texture");
        var teal = FormChoices.EMPTY.with(Slot.SCALES, ShowLooks.choice("teal_true").cleaned(Slot.SCALES));
        assertEquals(0x2c797f, ShowLooks.drakeTint(teal, Slot.SCALES));
        assertEquals(0xddb39a, ShowLooks.drakeTint(teal, Slot.UNDERSIDE));
        assertEquals(0x33a5b2, ShowLooks.drakeTint(teal, Slot.MEMBRANE));
        assertTrue(ShowLooks.spots(teal));
        assertTrue(SlotCatalog.palette("spot_rows").containsAll(SlotCatalog.PALETTE));
        Geometry body = GeometryModels.load("models", "storm_drake");
        assertTrue(body.boneNames().containsAll(List.of("drake_tall", "drake_tall_neck", "drake_tall_head", "wing_great_l", "wing_great_r")));
    }

    @Test
    void luminousEyesAreCrimsonOnHerRightAndSkyBlueOnHerLeftAndTheTreeOfAVampireIsOfferedThem() {
        int row = (8 + 4) * 64;
        int[] eyes = FaceMask.paint("luminous_eyes", FaceMap.STEVE, false);
        assertEquals(0xffb01230, eyes[row + 10], "the image-left eye (her right) is crimson");
        assertEquals(0xff8ccbf0, eyes[row + 13], "the image-right eye (her left) is sky blue");
        assertEquals(0xfff7f0ed, eyes[row + 9], "white sclera");
        assertEquals(0xff8ccbf0, FaceMask.paint("luminous_eyes_swapped", FaceMap.STEVE, false)[row + 10]);
        assertEquals(0xffb01230, FaceMask.paint("luminous_eyes_crimson", FaceMap.STEVE, false)[row + 13]);
        for (String race : List.of("tensura:vampire", "tensura:vampire_lord", "tensura:vampire_overcomer", "tensura:divine_vampire")) {
            assertEquals(List.of("luminous_eyes", "luminous_eyes_swapped", "luminous_eyes_crimson"), ShowLooks.pieces(race), race);
            assertEquals(List.of("luminous_eyes"), ShowLooks.defaults(race, Form.HUMAN), race);
            assertEquals(List.of(), ShowLooks.defaults(race, Form.TRUE), race);
        }
        assertEquals(List.of(), ShowLooks.pieces("tensura:human"), "nobody else is offered her eyes");
        var tree = SlotOffer.treePieces(List.of("tensura:vampire|vampire", "tensura:vampire_lord|vampire"), (id, family) -> List.of(), List.of());
        assertEquals(List.of("luminous_eyes", "luminous_eyes_swapped", "luminous_eyes_crimson"), SlotOffer.variants(Slot.EYES, tree, List.of()));
        assertTrue(FaceMask.oddEyes("luminous_eyes") != null && FaceMask.oddEyes("crimson_eyes") == null);
    }

    @Test
    void goblinsOrcsAndHarpiesGetOnlyTheirCanonPieces() {
        for (String race : List.of("tensura:goblin", "tensura:hobgoblin", "tensura:enlightened_hobgoblin", "tensura:hobgoblin_saint")) {
            assertEquals(List.of("goblin_ears", "goblin_ears_long", "goblin_ears_short"), ShowLooks.pieces(race), race);
        }
        for (String race : List.of("tensura:orc", "tensura:high_orc", "tensura:orc_lord", "tensura:orc_disaster", "tensura:spirit_boar", "tensura:divine_boar")) {
            assertEquals(List.of("orc_tusks", "orc_tusks_long", "orc_tusks_boar"), ShowLooks.pieces(race), race);
        }
        for (String race : List.of("tensura:harpy", "tensura:harpy_queen")) {
            var pieces = ShowLooks.pieces(race);
            assertTrue(pieces.containsAll(List.of("harpy_wings", "harpy_wings_folded", "harpy_wings_raised", "harpy_talons", "harpy_talons_long", "harpy_talons_hooked", "frey_gem")), race);
            assertTrue(pieces.stream().noneMatch(p -> p.contains("horn")), "no horns: " + race);
        }
        for (String race : List.of("tensura:beastfolk", "tensura:beast_lord", "tensura:divine_beast", "tensura:spirit_beast")) {
            var pieces = ShowLooks.pieces(race);
            assertTrue(pieces.containsAll(List.of("carrion_wings", "carrion_wings_folded", "carrion_wings_raised", "carrion_ruff", "carrion_ruff_small", "carrion_circlet", "carrion_band", "carrion_stripes", "carrion_stripes_thin")), race);
            assertTrue(pieces.stream().noneMatch(p -> p.contains("ear") || p.contains("tail")), "no ears or tail: " + race);
            // Carrion's features are his unique skill, not a race default — offered as starred options only
            assertTrue(ShowLooks.defaults(race, Form.HUMAN).isEmpty(), "Carrion features are not race defaults: " + race);
            for (Slot s : List.of(Slot.WINGS, Slot.AURA, Slot.HEAD, Slot.MARKS)) {
                assertEquals("", ShowLooks.star(race, Form.HUMAN, s), "no race piece: " + race);
            }
        }
        assertTrue(List.of("carrion_wings", "carrion_ruff", "carrion_circlet", "carrion_stripes").stream().allMatch(ShowLooks::starred), "the canon pieces are starred");
        assertFalse(ShowLooks.starred("carrion_wings_folded"), "the alternatives are plain options");
        // a race default is still the star where there is one
        assertEquals("ogre_pair", ShowLooks.star("tensura:ogre", Form.TRUE, Slot.HORNS));
    }

    @Test
    void harpyAndGoblinDefaultsAreNewPlayersOnly() {
        var harpy = ShowLooks.reset(LookChoices.EMPTY, "tensura:harpy", Form.HUMAN);
        assertTrue(harpy.of(Form.HUMAN).of(Slot.WINGS).pieces().orElseThrow().contains("harpy_wings"));
        assertTrue(harpy.of(Form.HUMAN).of(Slot.CLAWS).pieces().orElseThrow().contains("harpy_talons"));
        assertTrue(harpy.of(Form.HUMAN).of(Slot.MARKS).pieces().isEmpty(), "the gem is Frey's own, so it is an option and not the race default");
        var goblin = ShowLooks.reset(LookChoices.EMPTY, "tensura:hobgoblin", Form.HUMAN);
        assertTrue(goblin.of(Form.HUMAN).of(Slot.EARS).pieces().orElseThrow().contains("goblin_ears"));
    }

    @Test
    void theFaceGemFollowsTheEyesLikeEveryFaceMark() {
        var fit = FaceMap.STEVE;
        int[] mask = FaceMask.paint("frey_gem", fit, false);
        long lit = java.util.Arrays.stream(mask).filter(p -> p != 0).count();
        assertEquals(6, lit, "a 2 by 3 gem");
        int[] lower = FaceMask.paint("frey_gem", FaceMap.STEVE.fitted(new FaceFit(1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)), false);
        assertEquals(6, java.util.Arrays.stream(lower).filter(p -> p != 0).count(), "still a whole gem after a nudge");
        int top = java.util.stream.IntStream.range(0, mask.length).filter(i -> mask[i] != 0).min().orElseThrow() / 64;
        int lowerTop = java.util.stream.IntStream.range(0, lower.length).filter(i -> lower[i] != 0).min().orElseThrow() / 64;
        assertEquals(top + 1, lowerTop, "an eye-row nudge of one moves the gem one row");
    }
    @Test
    void aNewHarpyHasNoWolfTailAndTheQueenNoCrown() {
        var harpy = ShowLooks.reset(LookChoices.EMPTY, "tensura:harpy", Form.HUMAN).of(Form.HUMAN);
        assertEquals(java.util.Optional.of(List.of()), harpy.of(Slot.TAIL).pieces(), "a harpy's race look has a wolf tail: not canon, so the default hides it");
        var queen = ShowLooks.reset(LookChoices.EMPTY, "tensura:harpy_queen", Form.HUMAN).of(Form.HUMAN);
        assertEquals(java.util.Optional.of(List.of()), queen.of(Slot.TAIL).pieces());
        assertEquals(java.util.Optional.of(List.of()), queen.of(Slot.HEAD).pieces(), "the crown is not Frey's");
    }

    @Test
    void aBodyIsReachedOnlyByTheFamilyThatListsIt() {
        assertTrue(ShowLooks.bodyReached("slime", "tensura:slime", List.of(), "slime_metal"));
        assertTrue(!ShowLooks.bodyReached("slime", "tensura:slime", List.of(), "wolf_star"), "a slime saved a wolf body");
        assertTrue(!ShowLooks.bodyReached("slime", "tensura:slime", List.of(), "storm_drake"));
    }

    @Test
    void anAppliedLookKeepsOnlyTheBodiesTheServerAllows() {
        var looks = LookChoices.EMPTY.with(Form.TRUE, Slot.BODY, ShowLooks.choice("wolf_star")).with(Form.TRUE, Slot.HORNS, ShowLooks.choice("gabiru_horns"))
                .with(Form.HUMAN, Slot.BODY, ShowLooks.choice("slime_metal"));
        var kept = looks.withBodiesAllowedBy(n -> n.startsWith("slime"));
        assertTrue(SlotOffer.chosenIn(kept.of(Form.TRUE), Slot.BODY).isEmpty(), "the refused body stayed");
        assertEquals(List.of("gabiru_horns"), SlotOffer.chosenIn(kept.of(Form.TRUE), Slot.HORNS), "the rest of the form is kept");
        assertEquals(List.of("slime_metal"), SlotOffer.chosenIn(kept.of(Form.HUMAN), Slot.BODY), "an allowed body is kept");
    }
    @Test
    void aNewOrcStartsWithTheTusksAtTheMouthNotTheOldCheekBars() {
        for (String race : List.of("tensura:orc", "tensura:high_orc", "tensura:orc_lord", "tensura:orc_disaster", "tensura:spirit_boar", "tensura:divine_boar")) {
            var mouth = ShowLooks.reset(LookChoices.EMPTY, race, Form.HUMAN).of(Form.HUMAN).of(Slot.MOUTH).pieces();
            assertEquals(java.util.Optional.of(List.of("orc_tusks")), mouth, race);
        }
    }

    @Test
    void milimsReferencePiecesAreOfferedAndTheHideIsOnlyTheTrueDragonoidsDefault() {
        var milim = ShowLooks.show("milim");
        for (String p : List.of("milim_horn_pale", "milim_wing_dusk", "milim_tail", "milim_claws", "milim_hide", "milim_streak", "milim_gem")) {
            assertTrue(milim.contains(p), p);
        }
        for (Slot slot : List.of(Slot.TAIL, Slot.CLAWS, Slot.MARKS, Slot.AURA)) {
            assertTrue(ShowLooks.show("milim", slot).size() >= 3, slot + ": the canon piece and two alternatives");
        }
        assertFalse(ShowLooks.defaults("mysticism:dragonoid", Form.TRUE).contains("milim_hide"), "the hide is the True Dragonoid's");
        assertFalse(ShowLooks.defaults("mysticism:true_dragonoid", Form.HUMAN).contains("milim_hide"), "never in the concealed form");
        for (String race : List.of("mysticism:dragonoid", "mysticism:true_dragonoid")) {
            // owner ruling: a character's own marks are starred options, never a race default
            assertTrue(ShowLooks.defaults(race, Form.TRUE).stream().noneMatch(n -> n.startsWith("milim_gem") || n.startsWith("milim_streak")), race + ": the gem and the streak are options");
        }
        assertTrue(PieceNames.PAINTED_PIECES.containsAll(List.of("milim_hide", "milim_tail", "milim_horn_pale", "milim_gem")), "several real colours: no swatch row");
        assertFalse(PieceNames.PAINTED_PIECES.contains("milim_claws"), "one colour: the swatch row recolours the claws");
        var reset = ShowLooks.reset(LookChoices.EMPTY, "mysticism:true_dragonoid", Form.TRUE);
        assertEquals(List.of("milim_hide"), SlotOffer.chosenIn(reset.of(Form.TRUE), Slot.SKIN));
    }

    @Test
    void milimsStreakRunsDownFromTheLowerEyelid() {
        int[] both = FaceMask.paint("milim_streak", FaceMap.STEVE, false);
        int[] one = FaceMask.paint("milim_streak_inner", FaceMap.STEVE, false);
        int[] longer = FaceMask.paint("milim_streak_long", FaceMap.STEVE, false);
        int lit = 0;
        for (int i = 0; i < both.length; i++) {
            lit += both[i] != 0 ? 1 : 0;
        }
        assertEquals(4, lit, "two pixels under each eye");
        assertEquals(0xff17151c, both[13 * 64 + 9]);
        assertEquals(0xff17151c, both[14 * 64 + 14]);
        assertEquals(0xff17151c, one[13 * 64 + 10], "under the inner pixel of the eye");
        assertEquals(0xff17151c, longer[15 * 64 + 8], "the long streak steps out on its third row");
    }}
